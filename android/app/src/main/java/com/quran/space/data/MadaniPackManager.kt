package com.quran.space.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import com.caverock.androidsvg.SVG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

/**
 * Downloads and stores all 604 King Fahd Complex 1441H SVG pages offline
 * inside context.noBackupFilesDir/madani_1441h/, plus JSON bounds for shared pages
 * so clubbed surahs are cropped cleanly with exact vector coordinates.
 */
class MadaniPackManager(context: Context) {

    private val dir = File(context.applicationContext.noBackupFilesDir, PACK_DIR)
    private val packMutex = Mutex()

    // Dynamic in-memory LRU cache (1/8 of heap, clamped 16–64 MB) so swiping stays instant across all devices
    private val bitmapCache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 8L).toInt().coerceIn(16 * 1024 * 1024, 64 * 1024 * 1024),
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun getCachedBitmap(
        page: Int,
        surahNumber: Int,
        isSharedPage: Boolean,
        targetWidthPx: Int,
    ): Bitmap? = bitmapCache.get("$page:$surahNumber:$isSharedPage:$targetWidthPx")

    private fun pageFile(page: Int): File = File(dir, "%03d.svg.gz".format(page))
    private fun legacyPageFile(page: Int): File = File(dir, "%03d.svg".format(page))
    private fun jsonFile(page: Int): File = File(dir, "%03d.json".format(page))

    fun countDownloaded(): Int {
        if (!dir.exists()) return 0
        return (1..TOTAL_PAGES).count { p ->
            pageFile(p).let { it.exists() && it.length() > 512 } ||
                legacyPageFile(p).let { it.exists() && it.length() > 1024 }
        }
    }

    fun isComplete(): Boolean = countDownloaded() == TOTAL_PAGES

    private fun downloadZip(
        urlStr: String,
        dest: File,
        onBytes: (downloaded: Long, total: Long) -> Unit,
    ): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "AlQuranAndroid/1.0")
            }
            val total = conn.contentLengthLong
            var readTotal = 0L
            val buf = ByteArray(32 * 1024)
            conn.inputStream.use { input ->
                dest.outputStream().use { output ->
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        readTotal += n
                        onBytes(readTotal, total)
                    }
                }
            }
            dest.length() > 1_000_000L
        } catch (_: Throwable) {
            dest.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadAll(
        sharedPages: Set<Int> = emptySet(),
        onPhaseProgress: (phase: String, done: Int, total: Int) -> Unit = { _, _, _ -> },
        onProgress: (done: Int, total: Int) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        packMutex.withLock {
            dir.mkdirs()
            if (isComplete()) {
                onProgress(TOTAL_PAGES, TOTAL_PAGES)
                return@withLock true
            }
            onProgress(countDownloaded(), TOTAL_PAGES)
            val tmpZip = File(dir, "madani_1441h.zip.tmp")
            try {
                val ok = downloadZip(PACK_ZIP_URL, tmpZip) { got, total ->
                    if (total > 0L) {
                        val scaled = ((got * TOTAL_PAGES) / total).toInt().coerceIn(0, TOTAL_PAGES)
                        onProgress(scaled, TOTAL_PAGES)
                    }
                }
                if (!ok) return@withLock false

                // Verify SHA-256 against data-v1 manifest before unzipping
                val actualHex = java.security.MessageDigest.getInstance("SHA-256").let { md ->
                    tmpZip.inputStream().buffered().use { input ->
                        val buf = ByteArray(65_536)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            md.update(buf, 0, n)
                        }
                    }
                    md.digest().joinToString("") { "%02x".format(it) }
                }
                if (!actualHex.equals(ZIP_SHA256, ignoreCase = true)) {
                    return@withLock false
                }

                onProgress(TOTAL_PAGES, TOTAL_PAGES)
                onPhaseProgress("arranging", 0, TOTAL_PAGES)
                var unpackedPages = 0
                ZipInputStream(tmpZip.inputStream().buffered()).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        val name = entry.name
                        if (!entry.isDirectory && !name.contains("..") && !name.contains('/') && !name.contains('\\')) {
                            val outFile = File(dir, name)
                            val outTmp = File(dir, "$name.tmp")
                            try {
                                outTmp.outputStream().use { out -> zis.copyTo(out) }
                                if (!outTmp.renameTo(outFile)) outTmp.delete()
                            } catch (t: Throwable) {
                                outTmp.delete()
                                throw t
                            }
                            if (name.endsWith(".svg.gz")) {
                                unpackedPages++
                                onPhaseProgress("arranging", unpackedPages.coerceAtMost(TOTAL_PAGES), TOTAL_PAGES)
                            }
                        }
                        zis.closeEntry()
                    }
                }
                isComplete()
            } catch (_: Throwable) {
                false
            } finally {
                tmpZip.delete()
            }
        }
    }

    suspend fun deletePack() = withContext(Dispatchers.IO) {
        packMutex.withLock {
            bitmapCache.evictAll()
            if (dir.exists()) dir.deleteRecursively()
        }
    }

    /**
     * Computes exact [yStart, yEnd] crop range for [surahNumber] on a shared page
     * using polygon Y coordinates from kfqc-1441/json/{page}.json.
     * Keeps each surah's ornate header + Bismillah right above its first ayah.
     */
    private fun computeSurahCrop(page: Int, surahNumber: Int, docHeight: Float): Pair<Float, Float>? {
        val jf = jsonFile(page)
        if (!jf.exists()) return null
        return runCatching {
            val arr = JSONArray(jf.readText(Charsets.UTF_8))
            val bounds = linkedMapOf<Int, Pair<Float, Float>>() // surah -> (minY, maxY)
            val numRegex = Regex("""[ML]\s*[-0-9.]+\s+([-0-9.]+)""")

            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val s = obj.getInt("surahNumber")
                val poly = obj.optString("polygon", "")
                val ys = numRegex.findAll(poly).mapNotNull { it.groupValues[1].toFloatOrNull() }.toList()
                if (ys.isEmpty()) continue
                val minY = ys.minOrNull() ?: continue
                val maxY = ys.maxOrNull() ?: continue
                val prev = bounds[s]
                bounds[s] = if (prev == null) minY to maxY else minOf(prev.first, minY) to maxOf(prev.second, maxY)
            }

            if (bounds.size <= 1 || !bounds.containsKey(surahNumber)) return null
            val keys = bounds.keys.toList().sorted()
            val idx = keys.indexOf(surahNumber)
            val curMax = bounds[surahNumber]!!.second

            val yStart = if (idx == 0) 0f else (bounds[keys[idx - 1]]!!.second + 4f).coerceAtLeast(0f)
            val yEnd = if (idx == keys.lastIndex) docHeight else (curMax + 8f).coerceAtMost(docHeight)
            if (yEnd - yStart < 20f) null else yStart to yEnd
        }.getOrNull()
    }

    private fun readSvgViewBox(page: Int): FloatArray? {
        val gz = pageFile(page)
        val raw = legacyPageFile(page)
        val file = when {
            gz.exists() -> gz
            raw.exists() -> raw
            else -> return null
        }
        return runCatching {
            val stream = if (file == gz) GZIPInputStream(file.inputStream()) else file.inputStream()
            val head = stream.use { s ->
                val buf = ByteArray(1024)
                val n = s.read(buf)
                if (n > 0) String(buf, 0, n, Charsets.UTF_8) else ""
            }
            val m = Regex("""viewBox="([^"]+)"""").find(head) ?: return null
            val parts = m.groupValues[1].trim().split(Regex("""[\s,]+""")).mapNotNull { it.toFloatOrNull() }
            if (parts.size == 4 && parts[2] > 0f && parts[3] > 0f) floatArrayOf(parts[0], parts[1], parts[2], parts[3]) else null
        }.getOrNull()
    }

    /**
     * Parses BOTH kfgqpc-1441 polygon formats:
     * - Pages 3–604: SVG path syntax (`M x y L x y ... Z`) in `341.25 × 505` space
     * - Pages 1–2: comma-separated (`x,y x,y ...`) in ornate `~240 × ~225` space
     */
    private fun parsePolygonPaths(poly: String): List<List<Pair<Float, Float>>> {
        if (poly.isBlank()) return emptyList()
        return if (poly.contains('M') || poly.contains('L')) {
            val pointRegex = Regex("""([ML])\s*(-?[0-9]+(?:\.[0-9]+)?)\s+(-?[0-9]+(?:\.[0-9]+)?)""")
            val paths = mutableListOf<List<Pair<Float, Float>>>()
            val cur = mutableListOf<Pair<Float, Float>>()
            for (m in pointRegex.findAll(poly)) {
                val cmd = m.groupValues[1]
                val x = m.groupValues[2].toFloatOrNull() ?: continue
                val y = m.groupValues[3].toFloatOrNull() ?: continue
                if (cmd == "M" && cur.isNotEmpty()) {
                    if (cur.size >= 3) paths.add(cur.toList())
                    cur.clear()
                }
                cur.add(x to y)
            }
            if (cur.size >= 3) paths.add(cur.toList())
            paths
        } else {
            val pairRegex = Regex("""(-?[0-9]+(?:\.[0-9]+)?)\s*,\s*(-?[0-9]+(?:\.[0-9]+)?)""")
            val pts = pairRegex.findAll(poly).mapNotNull { m ->
                val x = m.groupValues[1].toFloatOrNull() ?: return@mapNotNull null
                val y = m.groupValues[2].toFloatOrNull() ?: return@mapNotNull null
                x to y
            }.toList()
            if (pts.size >= 3) listOf(pts) else emptyList()
        }
    }

    /** Maps raw JSON polygon coordinates to normalized (0..1) image space. */
    private fun normalizePoint(
        page: Int,
        x: Float,
        y: Float,
        viewY: Float,
        viewH: Float,
        docW: Float,
    ): Pair<Float, Float> {
        // Pages 1–2 (Al-Faatiha & Al-Baqara opening) sit in a centered ornate frame inside the SVG
        return if (page <= 2) {
            val nx = 0.08f + (x / 240f) * 0.84f
            val ny = 0.24f + (y / 230f) * 0.56f
            nx.coerceIn(0f, 1f) to ny.coerceIn(0f, 1f)
        } else {
            (x / docW).coerceIn(0f, 1f) to ((y - viewY) / viewH).coerceIn(0f, 1f)
        }
    }

    /**
     * Loads normalized (0..1) polygon path(s) for [ayahNumber] in [surahNumber] on [page],
     * accounting for any shared-page crop offset.
     */
    suspend fun loadAyahPolygons(
        page: Int,
        surahNumber: Int,
        ayahNumber: Int,
        isSharedPage: Boolean,
    ): List<List<Pair<Float, Float>>> = withContext(Dispatchers.IO) {
        val jf = jsonFile(page)
        if (!jf.exists()) return@withContext emptyList()
        runCatching {
            val docW = 341.25f
            val docH = 505f
            val crop = if (isSharedPage) computeSurahCrop(page, surahNumber, docH) else null
            val viewY = crop?.first ?: 0f
            val viewH = if (crop != null) (crop.second - crop.first).coerceAtLeast(1f) else docH
            val arr = JSONArray(jf.readText(Charsets.UTF_8))
            val polygons = mutableListOf<List<Pair<Float, Float>>>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                if (obj.getInt("surahNumber") != surahNumber) continue
                val aNum = obj.optInt("ayahNumber", obj.optInt("verseNumber", -1))
                if (aNum != ayahNumber) continue
                parsePolygonPaths(obj.optString("polygon", "")).forEach { rawPts ->
                    polygons.add(rawPts.map { (x, y) -> normalizePoint(page, x, y, viewY, viewH, docW) })
                }
            }
            polygons
        }.getOrDefault(emptyList())
    }

    /**
     * Hit-tests a normalized (0..1) tap point on [page] against the ayah polygons for [surahNumber].
     * Supports both SVG path (pp. 3–604) and comma-separated (pp. 1–2) formats, with nearest-ayah fallback.
     */
    suspend fun hitTestAyah(
        page: Int,
        surahNumber: Int,
        isSharedPage: Boolean,
        nx: Float,
        ny: Float,
    ): Int? = withContext(Dispatchers.IO) {
        val jf = jsonFile(page)
        if (!jf.exists()) return@withContext null
        runCatching {
            val docW = 341.25f
            val docH = 505f
            val crop = if (isSharedPage) computeSurahCrop(page, surahNumber, docH) else null
            val viewY = crop?.first ?: 0f
            val viewH = if (crop != null) (crop.second - crop.first).coerceAtLeast(1f) else docH
            val arr = JSONArray(jf.readText(Charsets.UTF_8))
            var bestAyah: Int? = null
            var bestDist = Float.MAX_VALUE
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                if (obj.getInt("surahNumber") != surahNumber) continue
                val aNum = obj.optInt("ayahNumber", obj.optInt("verseNumber", -1))
                if (aNum <= 0) continue
                parsePolygonPaths(obj.optString("polygon", "")).forEach { rawPts ->
                    val pts = rawPts.map { (x, y) -> normalizePoint(page, x, y, viewY, viewH, docW) }
                    if (pointInPolygon(nx, ny, pts)) return@withContext aNum
                    if (pts.isNotEmpty()) {
                        val cx = pts.map { it.first }.average().toFloat()
                        val cy = pts.map { it.second }.average().toFloat()
                        val d = (cx - nx) * (cx - nx) + (cy - ny) * (cy - ny)
                        if (d < bestDist) {
                            bestDist = d
                            bestAyah = aNum
                        }
                    }
                }
            }
            if (bestDist <= 0.08f) bestAyah else null
        }.getOrNull()
    }

    private fun pointInPolygon(x: Float, y: Float, pts: List<Pair<Float, Float>>): Boolean {
        var inside = false
        var j = pts.lastIndex
        for (i in pts.indices) {
            val (xi, yi) = pts[i]
            val (xj, yj) = pts[j]
            val intersect = ((yi > y) != (yj > y)) &&
                (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 1e-6f) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    suspend fun loadMultiAyahPolygons(
        page: Int,
        surahNumber: Int,
        ayahNumbers: Set<Int>,
        isSharedPage: Boolean,
    ): List<List<Pair<Float, Float>>> = withContext(Dispatchers.IO) {
        if (ayahNumbers.isEmpty()) return@withContext emptyList()
        val jf = jsonFile(page)
        if (!jf.exists()) return@withContext emptyList()
        runCatching {
            val docW = 341.25f
            val docH = 505f
            val crop = if (isSharedPage) computeSurahCrop(page, surahNumber, docH) else null
            val viewY = crop?.first ?: 0f
            val viewH = if (crop != null) (crop.second - crop.first).coerceAtLeast(1f) else docH
            val arr = JSONArray(jf.readText(Charsets.UTF_8))
            val polygons = mutableListOf<List<Pair<Float, Float>>>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                if (obj.getInt("surahNumber") != surahNumber) continue
                val aNum = obj.optInt("ayahNumber", obj.optInt("verseNumber", -1))
                if (aNum !in ayahNumbers) continue
                parsePolygonPaths(obj.optString("polygon", "")).forEach { rawPts ->
                    polygons.add(rawPts.map { (x, y) -> normalizePoint(page, x, y, viewY, viewH, docW) })
                }
            }
            polygons
        }.getOrDefault(emptyList())
    }

    suspend fun renderPageBitmap(
        page: Int,
        surahNumber: Int,
        isSharedPage: Boolean,
        targetWidthPx: Int,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "$page:$surahNumber:$isSharedPage:$targetWidthPx"
        bitmapCache.get(cacheKey)?.let { return@withContext it }

        val gzFile = pageFile(page)
        val legacyFile = legacyPageFile(page)
        val isGz = gzFile.exists()
        val file = if (isGz) gzFile else legacyFile
        if (!file.exists()) return@withContext null
        runCatching {
            val rawStream = if (isGz) GZIPInputStream(file.inputStream()) else file.inputStream()
            rawStream.use { stream ->
                val svg = SVG.getFromInputStream(stream)
                val vb = svg.documentViewBox
                val docW = if (vb != null && vb.width() > 0f) vb.width() else 341.25f
                val docH = if (vb != null && vb.height() > 0f) vb.height() else 505f

                val crop = if (isSharedPage) computeSurahCrop(page, surahNumber, docH) else null
                val viewY = crop?.first ?: 0f
                val viewH = if (crop != null) crop.second - crop.first else docH
                if (crop != null) {
                    svg.setDocumentViewBox(0f, viewY, docW, viewH)
                }

                val aspect = (viewH / docW).coerceIn(0.15f, 3.0f)
                val w = targetWidthPx.coerceAtLeast(360)
                val h = (w * aspect).toInt().coerceAtLeast(80)
                svg.setDocumentWidth(w.toFloat())
                svg.setDocumentHeight(h.toFloat())
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                svg.renderToCanvas(canvas)
                bitmapCache.put(cacheKey, bmp)
                bmp
            }
        }.getOrNull()
    }

    companion object {
        const val TOTAL_PAGES = 604
        private const val PACK_DIR = "madani_1441h"
        private const val PACK_ZIP_URL =
            "https://github.com/jaheent/alqurandata/releases/download/data-v1/madani_1441h.zip"
        private const val ZIP_SHA256 =
            "6d21b175d1c7746f4f93c0029bd471ccb926a0157550087b9a10509b22e3fdd0"
    }
}

package com.quran.space.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import com.caverock.androidsvg.SVG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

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

    private fun downloadFile(urlStr: String, dest: File, minBytes: Long, gzip: Boolean = false): Boolean {
        val tmp = File(dir, "${dest.name}.tmp")
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "AlQuranAndroid/1.0")
            }
            conn.inputStream.use { input ->
                if (gzip) {
                    GZIPOutputStream(tmp.outputStream()).use { output -> input.copyTo(output) }
                } else {
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
            }
            if (tmp.length() >= minBytes) {
                if (tmp.renameTo(dest)) {
                    true
                } else {
                    tmp.delete()
                    false
                }
            } else {
                tmp.delete()
                false
            }
        } catch (_: Throwable) {
            tmp.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadAll(
        sharedPages: Set<Int> = emptySet(),
        onProgress: (done: Int, total: Int) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        packMutex.withLock {
            dir.mkdirs()
            val missing = (1..TOTAL_PAGES).filter { p ->
                !pageFile(p).let { it.exists() && it.length() > 512 } &&
                    !legacyPageFile(p).let { it.exists() && it.length() > 1024 }
            }
            val done = AtomicInteger(TOTAL_PAGES - missing.size)
            onProgress(done.get(), TOTAL_PAGES)

            val gate = Semaphore(6)
            coroutineScope {
                val svgJobs = missing.map { page ->
                    async {
                        gate.withPermit {
                            val success = downloadFile(SVG_URL_TMPL.format(page), pageFile(page), 512L, gzip = true)
                            if (success) onProgress(done.incrementAndGet(), TOTAL_PAGES)
                            success
                        }
                    }
                }
                val jsonJobs = sharedPages
                    .filter { !jsonFile(it).let { f -> f.exists() && f.length() > 20 } }
                    .map { page ->
                        async {
                            gate.withPermit {
                                downloadFile(JSON_URL_TMPL.format(page), jsonFile(page), 20L)
                            }
                        }
                    }
                val svgOk = svgJobs.awaitAll().all { it }
                jsonJobs.awaitAll()
                svgOk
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
            // Ensure JSON exists for shared pages (handles upgrades from packs downloaded before JSON support)
            if (isSharedPage && !jsonFile(page).exists()) {
                dir.mkdirs()
                downloadFile(JSON_URL_TMPL.format(page), jsonFile(page), 20L)
            }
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
        private const val SVG_URL_TMPL =
            "https://raw.githubusercontent.com/quran-ws/quran-svg/main/mushafs/hafs/kfgqpc-1441/svg/%03d.svg"
        private const val JSON_URL_TMPL =
            "https://raw.githubusercontent.com/quran-ws/quran-svg/main/mushafs/hafs/kfgqpc-1441/json/%03d.json"
    }
}

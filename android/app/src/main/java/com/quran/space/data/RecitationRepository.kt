package com.quran.space.data

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

enum class RecitationMode(val label: String) {
    FULL_SURAH("Full Surah"),
    AYAH_BY_AYAH("Ayah-by-Ayah"),
}

data class AyahTiming(
    val ayah: Int,
    val fromMs: Long,
    val toMs: Long,
)

data class Reciter(
    val id: String,
    val nameEn: String,
    val nameAr: String = "",
    val style: String = "",
    val surahServerUrl: String? = null, // e.g. "https://server8.mp3quran.net/afs/"
    val ayahEditionId: String? = null,  // e.g. "ar.alafasy"
    val ayahBitrate: Int = 128,
    val quranComId: Int? = null,        // Quran.com v4 chapter_recitations ID for paired MP3 + ayah timestamps
    val featured: Boolean = false,
) {
    val supportsFullSurah: Boolean get() = !surahServerUrl.isNullOrBlank() || quranComId != null
    val supportsAyahByAyah: Boolean get() = !ayahEditionId.isNullOrBlank()
    val supportsTimings: Boolean get() = quranComId != null
    val modeLabel: String
        get() = when {
            supportsFullSurah && supportsAyahByAyah -> "Both"
            supportsFullSurah -> "Surah"
            else -> "Ayah"
        }
}

/**
 * Provides featured Qaris (both full-surah and ayah-by-ayah), fetches/caches full live
 * catalogs from mp3quran.net (248 full-surah Qaris) and api.alquran.cloud (190 ayah editions),
 * and stores optional offline full-surah MP3 files under noBackupFilesDir/recitations/.
 */
class RecitationRepository(context: Context) {

    private val dir = File(context.applicationContext.noBackupFilesDir, "recitations")
    private val surahCatalogFile = File(dir, "mp3quran_catalog.json")
    private val ayahCatalogFile = File(dir, "alquran_audio_catalog.json")

    fun featuredReciters(): List<Reciter> = FEATURED

    private fun surahFile(reciterId: String, surah: Int): File =
        File(File(dir, reciterId.replace('/', '_')), "%03d.mp3".format(surah))

    private fun timingsFile(reciterId: String, surah: Int): File =
        File(File(File(dir, reciterId.replace('/', '_')), "timings"), "%03d.json".format(surah))

    fun loadSurahTimings(reciterId: String, surah: Int): List<AyahTiming> {
        val file = timingsFile(reciterId, surah)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(file.readText())
            List(arr.length()) { i ->
                val row = arr.getJSONArray(i)
                AyahTiming(
                    ayah = row.getInt(0),
                    fromMs = row.getLong(1),
                    toMs = row.getLong(2),
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchTimingsAndAudioUrl(reciter: Reciter, surah: Int): String? = withContext(Dispatchers.IO) {
        val qId = reciter.quranComId ?: return@withContext null
        var conn: HttpURLConnection? = null
        try {
            val url = "https://api.quran.com/api/v4/chapter_recitations/$qId/$surah?segments=true"
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "AlQuranAndroid/1.0")
            }
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val audioFile = JSONObject(raw).getJSONObject("audio_file")
            val audioUrl = audioFile.optString("audio_url", "").takeIf { it.isNotBlank() }
            val ts = audioFile.optJSONArray("timestamps")
            if (ts != null && ts.length() > 0) {
                val compact = org.json.JSONArray()
                for (i in 0 until ts.length()) {
                    val item = ts.getJSONObject(i)
                    val ayahNum = item.optString("verse_key", "").substringAfter(':').toIntOrNull() ?: continue
                    val row = org.json.JSONArray()
                        .put(ayahNum)
                        .put(item.optLong("timestamp_from", 0L))
                        .put(item.optLong("timestamp_to", 0L))
                    compact.put(row)
                }
                val dest = timingsFile(reciter.id, surah)
                dest.parentFile?.mkdirs()
                dest.writeText(compact.toString())
            }
            audioUrl
        } catch (t: Throwable) {
            Log.w(TAG, "Failed fetching timings for ${reciter.id} surah $surah", t)
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun ayahFile(reciterId: String, globalAyah: Int): File =
        File(File(dir, "${reciterId.replace('/', '_')}_ayah"), "$globalAyah.mp3")

    fun isSurahDownloaded(reciterId: String, surah: Int): Boolean =
        surahFile(reciterId, surah).let { it.exists() && it.length() > 10_000 }

    fun isAyahDownloaded(reciterId: String, globalAyah: Int): Boolean =
        ayahFile(reciterId, globalAyah).let { it.exists() && it.length() > 2_000 }

    fun downloadedSurahs(reciterId: String): Set<Int> {
        val recDir = File(dir, reciterId.replace('/', '_'))
        if (!recDir.exists()) return emptySet()
        return recDir.listFiles()
            ?.filter { it.name.endsWith(".mp3") && it.length() > 10_000 }
            ?.mapNotNull { it.nameWithoutExtension.toIntOrNull() }
            ?.toSet()
            .orEmpty()
    }

    fun downloadedAyahCount(reciterId: String): Int {
        val recDir = File(dir, "${reciterId.replace('/', '_')}_ayah")
        if (!recDir.exists()) return 0
        return recDir.listFiles()?.count { it.name.endsWith(".mp3") && it.length() > 2_000 } ?: 0
    }

    fun downloadedBytes(reciterId: String, mode: RecitationMode): Long {
        val folderName = if (mode == RecitationMode.AYAH_BY_AYAH) {
            "${reciterId.replace('/', '_')}_ayah"
        } else {
            reciterId.replace('/', '_')
        }
        val recDir = File(dir, folderName)
        if (!recDir.exists()) return 0L
        val mp3Bytes = recDir.listFiles()?.filter { it.name.endsWith(".mp3") }?.sumOf { it.length() } ?: 0L
        val timingBytes = File(recDir, "timings").listFiles()?.sumOf { it.length() } ?: 0L
        return mp3Bytes + timingBytes
    }

    fun sizeLabel(reciter: Reciter, mode: RecitationMode): String {
        val bytes = downloadedBytes(reciter.id, mode)
        if (bytes > 50_000L && isReciterReadyOffline(reciter, mode)) {
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1024.0) "%.1f GB".format(mb / 1024.0) else "%.0f MB".format(mb)
        }
        // Approximate offline total (~16.5 hrs average tilawah)
        val estMb = if (mode == RecitationMode.AYAH_BY_AYAH) {
            ((reciter.ayahBitrate.coerceAtLeast(32) * 59_400.0) / 8.0 / 1024.0).toInt()
        } else {
            620
        }
        return if (estMb >= 1024) "~%.1f GB".format(estMb / 1024.0) else "~$estMb MB"
    }

    fun isReciterReadyOffline(reciter: Reciter, mode: RecitationMode): Boolean =
        if (mode == RecitationMode.AYAH_BY_AYAH) {
            reciter.supportsAyahByAyah && downloadedAyahCount(reciter.id) >= 6236
        } else {
            reciter.supportsFullSurah && downloadedSurahs(reciter.id).size >= 114
        }

    /** Offline-only URI: returns local file only (zero streaming, zero buffering). */
    fun surahPlayableUri(reciter: Reciter, surah: Int): Uri? {
        val local = surahFile(reciter.id, surah)
        return if (local.exists() && local.length() > 10_000) Uri.fromFile(local) else null
    }

    /** Offline-only URI: returns local file only (zero streaming, zero buffering). */
    fun ayahPlayableUri(reciter: Reciter, globalAyahNumber: Int): Uri? {
        val local = ayahFile(reciter.id, globalAyahNumber)
        return if (local.exists() && local.length() > 2_000) Uri.fromFile(local) else null
    }

    suspend fun downloadAyah(reciter: Reciter, globalAyahNumber: Int): Boolean = withContext(Dispatchers.IO) {
        val edition = reciter.ayahEditionId?.takeIf { it.isNotBlank() } ?: return@withContext false
        val dest = ayahFile(reciter.id, globalAyahNumber)
        if (dest.exists() && dest.length() > 2_000) return@withContext true
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, "${dest.name}.tmp")
        var conn: HttpURLConnection? = null
        try {
            val url = "https://cdn.islamic.network/quran/audio/${reciter.ayahBitrate}/$edition/$globalAyahNumber.mp3"
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("User-Agent", "AlQuranAndroid/1.0")
            }
            conn.inputStream.use { input -> tmp.outputStream().use { out -> input.copyTo(out) } }
            if (tmp.length() > 2_000 && tmp.renameTo(dest)) true else {
                tmp.delete()
                false
            }
        } catch (t: Throwable) {
            tmp.delete()
            Log.w(TAG, "Failed downloading ayah $globalAyahNumber for ${reciter.id}", t)
            false
        } finally {
            conn?.disconnect()
        }
    }

    /** Downloads all 114 surahs (Gapless) or all 6,236 ayahs (Gap) offline. */
    suspend fun downloadAllOffline(
        reciter: Reciter,
        mode: RecitationMode,
        onProgress: (done: Int, total: Int) -> Unit,
    ): Boolean = withContext(Dispatchers.IO) {
        if (mode == RecitationMode.FULL_SURAH) {
            val total = 114
            var done = downloadedSurahs(reciter.id).size
            onProgress(done, total)
            for (s in 1..total) {
                if (isSurahDownloaded(reciter.id, s)) continue
                val ok = downloadSurah(reciter, s)
                if (!ok) return@withContext false
                done++
                onProgress(done, total)
            }
            true
        } else {
            val total = 6236
            var done = downloadedAyahCount(reciter.id)
            onProgress(done, total)
            for (g in 1..total) {
                if (isAyahDownloaded(reciter.id, g)) continue
                val ok = downloadAyah(reciter, g)
                if (!ok) return@withContext false
                done++
                if (done % 10 == 0 || done == total) onProgress(done, total)
            }
            true
        }
    }

    suspend fun downloadSurah(
        reciter: Reciter,
        surah: Int,
        onBytes: (downloaded: Long, total: Long) -> Unit = { _, _ -> },
    ): Boolean = withContext(Dispatchers.IO) {
        val pairedUrl = if (reciter.quranComId != null) fetchTimingsAndAudioUrl(reciter, surah) else null
        val downloadUrl = pairedUrl ?: reciter.surahServerUrl?.trimEnd('/')?.let { "$it/${"%03d".format(surah)}.mp3" }
            ?: return@withContext false
        val dest = surahFile(reciter.id, surah)
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, "${dest.name}.tmp")
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 60_000
                setRequestProperty("User-Agent", "AlQuranAndroid/1.0")
            }
            val totalBytes = conn.contentLengthLong
            var readTotal = 0L
            val buf = ByteArray(16 * 1024)
            conn.inputStream.use { input ->
                tmp.outputStream().use { out ->
                    while (true) {
                        kotlinx.coroutines.currentCoroutineContext().let { ctx ->
                            if (!ctx[kotlinx.coroutines.Job]?.isActive.let { it != false }) {
                                throw kotlinx.coroutines.CancellationException()
                            }
                        }
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        readTotal += n
                        onBytes(readTotal, totalBytes)
                    }
                }
            }
            if (tmp.length() > 10_000 && tmp.renameTo(dest)) {
                true
            } else {
                tmp.delete()
                false
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            tmp.delete()
            throw ce
        } catch (t: Throwable) {
            tmp.delete()
            Log.w(TAG, "Failed downloading surah $surah for ${reciter.id}", t)
            false
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun deleteSurah(reciterId: String, surah: Int) = withContext(Dispatchers.IO) {
        surahFile(reciterId, surah).delete()
    }

    suspend fun deleteOfflinePack(reciterId: String, mode: RecitationMode) = withContext(Dispatchers.IO) {
        val folderName = if (mode == RecitationMode.AYAH_BY_AYAH) {
            "${reciterId.replace('/', '_')}_ayah"
        } else {
            reciterId.replace('/', '_')
        }
        val recDir = File(dir, folderName)
        if (recDir.exists()) recDir.deleteRecursively()
    }

    /** Returns featured 6 Qaris followed by the cached/live full catalog for both modes. */
    suspend fun loadCatalog(forceRefresh: Boolean = false): List<Reciter> = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val result = mutableListOf<Reciter>()
        result.addAll(FEATURED)
        val seenIds = FEATURED.mapTo(mutableSetOf()) { it.id }

        // 1. mp3quran.net full-surah catalog (248 Qaris)
        val mp3Raw = HttpCache.readOrFetch(surahCatalogFile, MP3QURAN_URL, forceRefresh, minBytes = 200L)

        if (mp3Raw != null) {
            runCatching {
                val reciters = JSONObject(mp3Raw).getJSONArray("reciters")
                for (i in 0 until reciters.length()) {
                    val r = reciters.getJSONObject(i)
                    val name = r.optString("name", "").trim()
                    val moshafs = r.optJSONArray("moshaf") ?: continue
                    if (moshafs.length() == 0) continue
                    val m = moshafs.getJSONObject(0)
                    val server = m.optString("server", "").trim()
                    val totalSurahs = m.optInt("surah_total", 0)
                    if (name.isBlank() || server.isBlank() || totalSurahs < 100) continue
                    val id = "mp3q_${r.optInt("id", i)}"
                    if (id in seenIds) continue
                    seenIds.add(id)
                    result.add(
                        Reciter(
                            id = id,
                            nameEn = name,
                            style = m.optString("name", "").trim(),
                            surahServerUrl = server,
                        ),
                    )
                }
            }.onFailure {
                Log.w(TAG, "Failed parsing mp3quran catalog", it)
            }
        }

        // 2. api.alquran.cloud ayah-by-ayah audio catalog (190 editions)
        val alqRaw = HttpCache.readOrFetch(ayahCatalogFile, ALQURAN_AUDIO_URL, forceRefresh, minBytes = 200L)

        if (alqRaw != null) {
            runCatching {
                val data = JSONObject(alqRaw).getJSONArray("data")
                for (i in 0 until data.length()) {
                    val o = data.getJSONObject(i)
                    val edId = o.optString("identifier", "").trim()
                    val nameEn = o.optString("englishName", "").trim()
                    val nameAr = o.optString("name", "").trim()
                    val lang = o.optString("language", "")
                    if (edId.isBlank() || nameEn.isBlank() || lang != "ar") continue
                    val id = "alq_$edId"
                    if (id in seenIds || FEATURED.any { it.ayahEditionId == edId }) continue
                    seenIds.add(id)
                    result.add(
                        Reciter(
                            id = id,
                            nameEn = nameEn,
                            nameAr = nameAr,
                            style = "Ayah-by-Ayah",
                            ayahEditionId = edId,
                        ),
                    )
                }
            }.onFailure {
                Log.w(TAG, "Failed parsing alquran audio catalog", it)
            }
        }

        result
    }

    companion object {
        private const val TAG = "RecitationRepository"
        private const val MP3QURAN_URL = "https://www.mp3quran.net/api/v3/reciters?language=eng"
        private const val ALQURAN_AUDIO_URL = "https://api.alquran.cloud/v1/edition/format/audio"

        // Cumulative global ayah start offsets (1-indexed) for surahs 1..114
        val SURAH_GLOBAL_AYAH_START = intArrayOf(
            0,
            1, 8, 294, 494, 670, 790, 955, 1161, 1236, 1365,
            1474, 1597, 1708, 1751, 1803, 1902, 2030, 2141, 2251, 2349,
            2484, 2596, 2674, 2792, 2856, 2933, 3160, 3253, 3341, 3410,
            3470, 3504, 3534, 3607, 3661, 3706, 3789, 3971, 4059, 4134,
            4219, 4273, 4326, 4415, 4474, 4511, 4546, 4584, 4613, 4631,
            4676, 4736, 4785, 4847, 4902, 4980, 5076, 5105, 5127, 5151,
            5164, 5178, 5189, 5200, 5218, 5230, 5242, 5272, 5324, 5376,
            5420, 5448, 5476, 5496, 5552, 5592, 5623, 5673, 5713, 5759,
            5801, 5830, 5849, 5885, 5910, 5932, 5949, 5968, 5994, 6024,
            6044, 6059, 6080, 6091, 6099, 6107, 6126, 6131, 6139, 6147,
            6158, 6169, 6177, 6180, 6189, 6194, 6198, 6205, 6208, 6214,
            6217, 6222, 6226, 6231,
        )

        val FEATURED = listOf(
            Reciter(
                id = "alafasy",
                nameEn = "Mishary Rashid al-Afasy",
                nameAr = "مشاري العفاسي",
                style = "Murattal",
                surahServerUrl = "https://download.quranicaudio.com/quran/mishaari_raashid_al_3afaasee/",
                ayahEditionId = "ar.alafasy",
                quranComId = 7,
                featured = true,
            ),
            Reciter(
                id = "husary",
                nameEn = "Mahmoud Khalil al-Husary",
                nameAr = "محمود الحصري",
                style = "Murattal",
                surahServerUrl = "https://download.quranicaudio.com/quran/mahmood_khaleel_al-husaree/",
                ayahEditionId = "ar.husary",
                quranComId = 6,
                featured = true,
            ),
            Reciter(
                id = "abdulbasit",
                nameEn = "AbdulBaset AbdulSamad",
                nameAr = "عبد الباسط",
                style = "Murattal",
                surahServerUrl = "https://download.quranicaudio.com/quran/abdul_basit_murattal/",
                ayahEditionId = "ar.abdulbasitmurattal",
                ayahBitrate = 192,
                quranComId = 2,
                featured = true,
            ),
            Reciter(
                id = "maher",
                nameEn = "Maher al-Muaiqly",
                nameAr = "ماهر المعيقلي",
                style = "Murattal",
                surahServerUrl = "https://download.quranicaudio.com/quran/maher_256/",
                ayahEditionId = "ar.mahermuaiqly",
                featured = true,
            ),
            Reciter(
                id = "ghamdi",
                nameEn = "Saad al-Ghamdi",
                nameAr = "سعد الغامدي",
                style = "Full Surah",
                surahServerUrl = "https://download.quranicaudio.com/quran/sa3d_al-ghaamidi/complete/",
                ayahEditionId = null,
                featured = true,
            ),
            Reciter(
                id = "minshawi",
                nameEn = "Muhammad Siddiq al-Minshawi",
                nameAr = "المنشاوي",
                style = "Murattal",
                surahServerUrl = "https://download.quranicaudio.com/quran/muhammad_siddeeq_al-minshaawee/",
                ayahEditionId = "ar.minshawi",
                quranComId = 9,
                featured = true,
            ),
        )
    }
}

package com.quran.space.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class TranslationEdition(
    val id: String,
    val name: String,
    val englishName: String,
    val language: String,
    val builtIn: Boolean = false,
) {
    val shortLabel: String
        get() = englishName
            .replace("The ", "")
            .replace(" Foundation", "")
            .trim()

    val languageLabel: String
        get() {
            if (language.isBlank()) return "Other"
            return java.util.Locale(language.lowercase())
                .getDisplayLanguage(java.util.Locale.ENGLISH)
                .replaceFirstChar { it.uppercase() }
                .ifBlank { language.uppercase() }
        }
}

data class TranslatedAyahHit(
    val key: String,
    val surah: Int,
    val ayah: Int,
    val editionId: String,
    val languageLabel: String,
    val text: String,
)

/**
 * Manages the full api.alquran.cloud translation catalog and offline downloads
 * inside context.noBackupFilesDir/translations/.
 * Sahih International (en.sahih) is built into quran_core.db and always available offline.
 */
class TranslationManager(context: Context) {

    private val dir = File(context.applicationContext.noBackupFilesDir, DIR_NAME)
    private val catalogFile = File(dir, "catalog.json")
    private val metaFile = File(dir, "downloaded_meta.json")

    // In-memory cache shared across Dispatchers.IO coroutines: editionId -> (surah:ayah -> text)
    private val loadedCache = ConcurrentHashMap<String, Map<String, String>>()

    private fun editionFile(id: String): File = File(dir, "${id.replace('/', '_')}.json")

    fun builtInSahih(): TranslationEdition = TranslationEdition(
        id = BUILTIN_SAHIH_ID,
        name = "Sahih International",
        englishName = "Sahih International",
        language = "en",
        builtIn = true,
    )

    fun isDownloaded(id: String): Boolean =
        id == BUILTIN_SAHIH_ID || (editionFile(id).let { it.exists() && it.length() > 1024 })

    fun getDownloadedEditions(): List<TranslationEdition> {
        val result = mutableListOf(builtInSahih())
        if (!metaFile.exists()) return result
        runCatching {
            val obj = JSONObject(metaFile.readText(Charsets.UTF_8))
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                if (id == BUILTIN_SAHIH_ID || !isDownloaded(id)) continue
                val m = obj.getJSONObject(id)
                result.add(
                    TranslationEdition(
                        id = id,
                        name = m.optString("name", id),
                        englishName = m.optString("englishName", id),
                        language = m.optString("language", ""),
                    ),
                )
            }
        }
        return result
    }

    private fun saveDownloadedMeta(edition: TranslationEdition) {
        dir.mkdirs()
        val obj = runCatching {
            if (metaFile.exists()) JSONObject(metaFile.readText(Charsets.UTF_8)) else JSONObject()
        }.getOrDefault(JSONObject())
        obj.put(
            edition.id,
            JSONObject()
                .put("name", edition.name)
                .put("englishName", edition.englishName)
                .put("language", edition.language),
        )
        metaFile.writeText(obj.toString(), Charsets.UTF_8)
    }

    private fun removeDownloadedMeta(id: String) {
        if (!metaFile.exists()) return
        runCatching {
            val obj = JSONObject(metaFile.readText(Charsets.UTF_8))
            obj.remove(id)
            metaFile.writeText(obj.toString(), Charsets.UTF_8)
        }
    }

    /** Returns cached catalog if available, otherwise fetches all translation editions from api.alquran.cloud. */
    suspend fun loadCatalog(forceRefresh: Boolean = false): List<TranslationEdition> = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val raw = HttpCache.readOrFetch(catalogFile, CATALOG_URL, forceRefresh)
            ?: return@withContext listOf(builtInSahih())

        runCatching {
            val root = JSONObject(raw)
            val data: JSONArray = root.getJSONArray("data")
            val list = mutableListOf(builtInSahih())
            for (i in 0 until data.length()) {
                val o = data.getJSONObject(i)
                val id = o.optString("identifier", "")
                if (id.isBlank() || id == BUILTIN_SAHIH_ID) continue
                list.add(
                    TranslationEdition(
                        id = id,
                        name = o.optString("name", id),
                        englishName = o.optString("englishName", id),
                        language = o.optString("language", ""),
                    ),
                )
            }
            list
        }.getOrDefault(listOf(builtInSahih()))
    }

    /** Downloads a full Quran translation JSON from api.alquran.cloud and flattens to compact key->text JSON. */
    suspend fun downloadEdition(edition: TranslationEdition): Boolean = withContext(Dispatchers.IO) {
        if (edition.id == BUILTIN_SAHIH_ID) return@withContext true
        dir.mkdirs()
        runCatching {
            val raw = HttpCache.get(QURAN_URL_TMPL.format(edition.id))
            val surahs = JSONObject(raw).getJSONObject("data").getJSONArray("surahs")
            val flat = JSONObject()
            for (s in 0 until surahs.length()) {
                val surahObj = surahs.getJSONObject(s)
                val sNum = surahObj.getInt("number")
                val ayahs = surahObj.getJSONArray("ayahs")
                for (a in 0 until ayahs.length()) {
                    val ayahObj = ayahs.getJSONObject(a)
                    val aNum = ayahObj.getInt("numberInSurah")
                    flat.put("$sNum:$aNum", ayahObj.optString("text", "").trim())
                }
            }
            val dest = editionFile(edition.id)
            val tmp = File(dir, "${dest.name}.tmp")
            tmp.writeText(flat.toString(), Charsets.UTF_8)
            tmp.renameTo(dest)
            saveDownloadedMeta(edition)
            loadedCache.remove(edition.id)
            true
        }.getOrDefault(false)
    }

    suspend fun deleteEdition(id: String) = withContext(Dispatchers.IO) {
        if (id == BUILTIN_SAHIH_ID) return@withContext
        editionFile(id).delete()
        removeDownloadedMeta(id)
        loadedCache.remove(id)
    }

    /** Preloads all downloaded translation JSON files into memory so search stays instant. */
    suspend fun warmCache() = withContext(Dispatchers.IO) {
        for (ed in getDownloadedEditions()) {
            if (ed.builtIn) continue
            ensureLoaded(ed.id)
        }
    }

    private fun ensureLoaded(editionId: String): Map<String, String>? {
        loadedCache[editionId]?.let { return it }
        val file = editionFile(editionId)
        if (!file.exists()) return null
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val map = HashMap<String, String>(6300)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
            loadedCache[editionId] = map
            map
        }.onFailure {
            Log.w(TAG, "Failed to load translation cache for $editionId", it)
        }.getOrNull()
    }

    /** Searches all downloaded non-built-in Quran translation packs using in-memory cache. */
    suspend fun searchInstalled(query: String, limit: Int = 8): List<TranslatedAyahHit> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val hits = ArrayList<TranslatedAyahHit>(limit)
        for (ed in getDownloadedEditions()) {
            if (ed.builtIn || hits.size >= limit) continue
            val map = ensureLoaded(ed.id) ?: continue
            val label = ed.languageLabel
            for ((k, v) in map) {
                if (v.contains(q, ignoreCase = true)) {
                    val s = k.substringBefore(':').toIntOrNull() ?: continue
                    val a = k.substringAfter(':').toIntOrNull() ?: continue
                    hits.add(
                        TranslatedAyahHit(
                            key = k,
                            surah = s,
                            ayah = a,
                            editionId = ed.id,
                            languageLabel = label,
                            text = v,
                        ),
                    )
                    if (hits.size >= limit) break
                }
            }
        }
        hits
    }

    /** Loads a single surah's ayahNumber->text map for a downloaded edition. */
    suspend fun loadSurahTranslations(editionId: String, surahNumber: Int): Map<Int, String> = withContext(Dispatchers.IO) {
        if (editionId == BUILTIN_SAHIH_ID) return@withContext emptyMap()
        val all = ensureLoaded(editionId) ?: return@withContext emptyMap()

        val prefix = "$surahNumber:"
        buildMap {
            for ((k, v) in all) {
                if (k.startsWith(prefix)) {
                    val a = k.substringAfter(':').toIntOrNull()
                    if (a != null) put(a, v)
                }
            }
        }
    }

    companion object {
        const val BUILTIN_SAHIH_ID = "en.sahih"
        private const val TAG = "TranslationManager"
        private const val DIR_NAME = "translations"
        private const val CATALOG_URL = "https://api.alquran.cloud/v1/edition/type/translation"
        private const val QURAN_URL_TMPL = "https://api.alquran.cloud/v1/quran/%s"
    }
}

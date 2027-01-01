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
 * Manages the Quran translation catalog and offline downloads from jaheent/alqurandata,
 * stored in context.noBackupFilesDir/translations/.
 * Sahih International (en.sahih) is built into quran_core.db and always available offline.
 */
class TranslationManager(context: Context) {

    private val dir = File(context.applicationContext.noBackupFilesDir, DIR_NAME)
    private val catalogFile = File(dir, "catalog_v1.json")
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

    /** Returns cached catalog if available, otherwise fetches all translation editions from jaheent/alqurandata. */
    suspend fun loadCatalog(forceRefresh: Boolean = false): List<TranslationEdition> = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val raw = HttpCache.readOrFetch(catalogFile, CATALOG_URL, forceRefresh)
            ?: return@withContext listOf(builtInSahih())

        runCatching {
            val root = JSONObject(raw)
            val data: JSONArray = root.getJSONArray("editions")
            val list = mutableListOf(builtInSahih())
            for (i in 0 until data.length()) {
                val o = data.getJSONObject(i)
                val id = o.optString("id", "")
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

    /** Downloads a pre-flattened gzipped Quran translation JSON from jaheent/alqurandata. */
    suspend fun downloadEdition(edition: TranslationEdition): Boolean = withContext(Dispatchers.IO) {
        if (edition.id == BUILTIN_SAHIH_ID) return@withContext true
        dir.mkdirs()
        val safeId = edition.id.replace('/', '_')
        val ok = HttpCache.downloadGzipToFile(
            urlStr = EDITION_URL_TMPL.format(safeId),
            dest = editionFile(edition.id),
            minBytes = 1024L,
        )
        if (ok) {
            saveDownloadedMeta(edition)
            loadedCache.remove(edition.id)
        }
        ok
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
        private const val RELEASE_BASE = "https://github.com/jaheent/alqurandata/releases/download/data-v1"
        private const val CATALOG_URL = "$RELEASE_BASE/quran_translations_catalog.json"
        private const val EDITION_URL_TMPL = "$RELEASE_BASE/quran-tr_%s.json.gz"
    }
}

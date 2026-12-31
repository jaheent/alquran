package com.quran.space.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class HadithTranslationEdition(
    val id: String,          // e.g. "tam-bukhari", "tam-muslim", "eng-builtin"
    val collection: String,  // "bukhari" | "muslim" | "all"
    val language: String,    // display name e.g. "Tamil", "English"
    val languageCode: String, // e.g. "ta", "en", "tam"
    val builtIn: Boolean = false,
) {
    val shortLabel: String
        get() = when {
            builtIn -> "EN"
            languageCode.equals("tam", ignoreCase = true) || languageCode.equals("ta", ignoreCase = true) -> "தமிழ்"
            language.isNotBlank() -> language.take(6)
            else -> languageCode.uppercase()
        }
}

data class TranslatedHadithHit(
    val collection: String,
    val hadithNumber: Double,
    val editionId: String,
    val languageLabel: String,
    val text: String,
)

/**
 * Manages optional Hadith translation editions from fawazahmed0/hadith-api (jsDelivr CDN),
 * cached offline in context.noBackupFilesDir/hadith_translations/.
 *
 * English and Arabic are built into hadith_core.db and always available offline.
 * When a downloaded edition lacks text for a specific hadithnumber, callers fall back to English.
 */
class HadithTranslationManager(context: Context) {

    private val dir = File(context.applicationContext.noBackupFilesDir, DIR_NAME)
    private val catalogFile = File(dir, "catalog.json")
    private val metaFile = File(dir, "downloaded_meta.json")

    // Thread-safe cache: editionId -> (normalizedNumberString -> text)
    private val loadedCache = ConcurrentHashMap<String, Map<String, String>>()

    private fun editionFile(id: String): File = File(dir, "${id.replace('/', '_')}.json")

    fun isDownloaded(id: String): Boolean =
        id == BUILTIN_EN_ID || editionFile(id).let { it.exists() && it.length() > 100 }

    fun getDownloadedEditions(): List<HadithTranslationEdition> {
        val result = mutableListOf<HadithTranslationEdition>()
        if (!metaFile.exists()) return result
        runCatching {
            val obj = JSONObject(metaFile.readText(Charsets.UTF_8))
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                if (!isDownloaded(id)) continue
                val m = obj.getJSONObject(id)
                result.add(
                    HadithTranslationEdition(
                        id = id,
                        collection = m.optString("collection", id.substringAfter('-')),
                        language = m.optString("language", id.substringBefore('-')),
                        languageCode = m.optString("languageCode", id.substringBefore('-')),
                    ),
                )
            }
        }
        return result
    }

    private fun saveDownloadedMeta(edition: HadithTranslationEdition) {
        dir.mkdirs()
        val obj = runCatching {
            if (metaFile.exists()) JSONObject(metaFile.readText(Charsets.UTF_8)) else JSONObject()
        }.getOrDefault(JSONObject())
        obj.put(
            edition.id,
            JSONObject()
                .put("collection", edition.collection)
                .put("language", edition.language)
                .put("languageCode", edition.languageCode),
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

    /** Returns catalog of available Bukhari & Muslim non-Arabic/non-English editions. */
    suspend fun loadCatalog(forceRefresh: Boolean = false): List<HadithTranslationEdition> = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val raw = HttpCache.readOrFetch(catalogFile, EDITIONS_URL, forceRefresh, readTimeoutMs = 45_000)
            ?: return@withContext emptyList()

        runCatching {
            val root = JSONObject(raw)
            val list = mutableListOf<HadithTranslationEdition>()
            for (collection in listOf("bukhari", "muslim")) {
                val bookObj = root.optJSONObject(collection) ?: continue
                val editions = bookObj.optJSONArray("collection") ?: continue
                for (i in 0 until editions.length()) {
                    val o = editions.getJSONObject(i)
                    val id = o.optString("name", "")
                    val lang = o.optString("language", "")
                    if (id.isBlank()) continue
                    if (id.startsWith("ara-") || id.startsWith("eng-")) continue
                    val code = id.substringBefore('-')
                    list.add(
                        HadithTranslationEdition(
                            id = id,
                            collection = collection,
                            language = lang.ifBlank { code.uppercase() },
                            languageCode = code,
                        ),
                    )
                }
            }
            list.sortedWith(compareBy({ it.language != "Tamil" }, { it.language }, { it.collection }))
        }.getOrDefault(emptyList())
    }

    /** Downloads a full edition JSON and flattens it to { "<hadithnumber>": "<text>" }. */
    suspend fun downloadEdition(edition: HadithTranslationEdition): Boolean = withContext(Dispatchers.IO) {
        dir.mkdirs()
        runCatching {
            val raw = HttpCache.get(EDITION_URL_TMPL.format(edition.id), readTimeoutMs = 45_000)
            val hadiths = JSONObject(raw).getJSONArray("hadiths")
            val flat = JSONObject()
            for (i in 0 until hadiths.length()) {
                val h = hadiths.getJSONObject(i)
                val text = cleanHadithText(h.optString("text", ""))
                if (text.isEmpty()) continue
                val key = formatHadithNumber(h.optDouble("hadithnumber", 0.0))
                if (key != "0") flat.put(key, text)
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
        editionFile(id).delete()
        removeDownloadedMeta(id)
        loadedCache.remove(id)
    }

    /** Preloads all downloaded hadith translation packs into memory so search stays instant. */
    suspend fun warmCache() = withContext(Dispatchers.IO) {
        for (ed in getDownloadedEditions()) {
            loadEditionMap(ed.id)
        }
    }

    /** Searches all downloaded Hadith translation packs using in-memory cache. */
    suspend fun searchInstalled(query: String, limit: Int = 8): List<TranslatedHadithHit> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val hits = ArrayList<TranslatedHadithHit>(limit)
        for (ed in getDownloadedEditions()) {
            if (hits.size >= limit) break
            val map = loadedCache[ed.id] ?: loadEditionMap(ed.id)
            val label = ed.shortLabel
            for ((k, v) in map) {
                if (v.contains(q, ignoreCase = true)) {
                    val num = k.toDoubleOrNull() ?: continue
                    hits.add(
                        TranslatedHadithHit(
                            collection = ed.collection,
                            hadithNumber = num,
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

    /** Loads a downloaded edition map (hadithNumberLabel -> text) into memory. */
    suspend fun loadEditionMap(editionId: String): Map<String, String> = withContext(Dispatchers.IO) {
        if (editionId == BUILTIN_EN_ID) return@withContext emptyMap()
        loadedCache[editionId]?.let { return@withContext it }
        runCatching {
            val file = editionFile(editionId)
            if (!file.exists()) return@withContext emptyMap()
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val map = HashMap<String, String>(obj.length() + 16)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = cleanHadithText(obj.optString(k, ""))
            }
            loadedCache[editionId] = map
            map
        }.getOrDefault(emptyMap())
    }

    /**
     * Convenience helper to pick the downloaded edition ID for a given collection & language code
     * (e.g. "ta" -> "tam-bukhari" / "tam-muslim").
     */
    fun findDownloadedForLanguage(collection: String, langCode: String): HadithTranslationEdition? {
        if (langCode.isBlank() || langCode.equals("en", ignoreCase = true) || langCode.equals("eng", ignoreCase = true)) {
            return null
        }
        val normalized = if (langCode.equals("ta", ignoreCase = true)) "tam" else langCode.lowercase()
        return getDownloadedEditions().firstOrNull {
            it.collection == collection &&
                (it.languageCode.equals(normalized, ignoreCase = true) ||
                    it.languageCode.equals(langCode, ignoreCase = true))
        }
    }

    private fun cleanHadithText(raw: String): String =
        raw.replace(TRAILING_CHAPTER_TA, "").trim()

    companion object {
        const val BUILTIN_EN_ID = "en.builtin"
        const val DIR_NAME = "hadith_translations"
        private val TRAILING_CHAPTER_TA = Regex("""\s*அத்தியாயம்\s*:\s*$""")
        private const val EDITIONS_URL = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions.min.json"
        private const val EDITION_URL_TMPL = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/%s.min.json"
    }
}

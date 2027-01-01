package com.quran.space.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

data class JournalTopic(
    val id: String,
    val name: String,
    val description: String,
)

data class JournalTable(
    val headers: List<String>,
    val rows: List<List<String>>,
)

data class JournalExcerpt(
    val ref: String,
    val ar: String,
    val en: String,
)

data class JournalSection(
    val label: String,
    val body: String,
    val table: JournalTable? = null,
)

data class JournalEntry(
    val id: String,
    val topicId: String,
    val date: String,
    val ref: String,
    val title: String,
    val subtitle: String,
    val tags: List<String>,
    val ayahKeys: List<String>,
    val stripBismillahFirst: Boolean,
    val sections: List<JournalSection>,
    val footnotes: List<String> = emptyList(),
    val visualAsset: String = "",
    val excerpts: List<JournalExcerpt> = emptyList(),
)

data class BookmarkPin(
    val id: String,
    val kind: String,       // "quran" | "hadith" | "ponder"
    val targetId: String,   // surah num | "collection:bookId" | entryId
    val label: String,      // human-readable title, e.g. "19 · Maryam"
    val subId: Int = 0,     // page # (Madani) | ayah # (Text/Tr) | hadith #
    val nx: Float = 0.5f,   // 0f..1f normalized horizontal position
    val ny: Float = 0.5f,   // 0f..1f normalized vertical position
    val viewMode: String = "madani", // "madani" | "text" | "tr" | "default"
)

data class JournalData(
    val topics: List<JournalTopic>,
    val entries: List<JournalEntry>,
)

/**
 * Loads journal/entries.json off the main thread and persists read state,
 * theme mode, accent preset, glass controls, Arabic size, and motion prefs.
 */
class JournalRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val ponderDir = File(appContext.noBackupFilesDir, "ponder")
    private val cacheFile = File(ponderDir, ENTRIES_ASSET)

    suspend fun loadJournal(): JournalData = withContext(Dispatchers.IO) {
        val cached = if (cacheFile.exists() && cacheFile.length() > 20L) {
            runCatching { parseJournalJson(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
        } else null
        if (cached != null && cached.entries.isNotEmpty()) return@withContext cached
        val raw = appContext.assets.open(ENTRIES_ASSET).bufferedReader().use { it.readText() }
        parseJournalJson(raw)
    }

    /**
     * Resolves a safe `visuals/<file>.html` reference, preferring the cached remote copy
     * under `noBackupFilesDir/ponder/` and falling back to bundled APK assets.
     */
    fun resolveVisualUrl(assetPath: String): String? {
        if (!assetPath.startsWith("visuals/") || assetPath.contains("..")) return null
        val cached = File(ponderDir, assetPath)
        if (cached.exists() && cached.length() > 20L) {
            return "file://${cached.absolutePath}"
        }
        val inAssets = runCatching { appContext.assets.open(assetPath).use { true } }.getOrDefault(false)
        return if (inAssets) "file:///android_asset/$assetPath" else null
    }

    /**
     * Fetches remote Ponder entries from jaheent/alqurandata main, validates the full
     * schema via [parseJournalJson] before writing to disk, caches any referenced HTML
     * visuals best-effort, and leaves existing cache untouched on any network or parse failure.
     */
    suspend fun syncRemoteJournal(): Result<JournalData> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = HttpCache.get(PONDER_URL, readTimeoutMs = 20_000)
            val parsed = parseJournalJson(raw)
            require(parsed.entries.isNotEmpty()) { "Remote entries.json has no entries" }
            cacheFile.parentFile?.mkdirs()
            val tmp = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            tmp.writeText(raw, Charsets.UTF_8)
            if (!tmp.renameTo(cacheFile)) {
                tmp.delete()
                error("Failed to update ponder cache")
            }
            // Best-effort silent cache of any referenced remote visuals (never fails journal sync)
            parsed.entries.map { it.visualAsset }
                .filter { it.startsWith("visuals/") && !it.contains("..") }
                .distinct()
                .forEach { relPath ->
                    runCatching {
                        val visualHtml = HttpCache.get("$PONDER_BASE_URL/$relPath", readTimeoutMs = 20_000)
                        if (visualHtml.contains("<html", ignoreCase = true)) {
                            val dest = File(ponderDir, relPath)
                            dest.parentFile?.mkdirs()
                            val vTmp = File(dest.parentFile, "${dest.name}.tmp")
                            vTmp.writeText(visualHtml, Charsets.UTF_8)
                            if (!vTmp.renameTo(dest)) vTmp.delete()
                        }
                    }
                }
            parsed
        }
    }

    fun getReadEntryIds(): Set<String> =
        prefs.getStringSet(KEY_READ_ENTRIES, emptySet())?.toSet() ?: emptySet()

    fun markEntryRead(entryId: String): Set<String> {
        val next = getReadEntryIds() + entryId
        prefs.edit().putStringSet(KEY_READ_ENTRIES, next).apply()
        return next
    }

    fun getThemeMode(): String? = prefs.getString(KEY_THEME_MODE, null)
    fun setThemeMode(name: String) { prefs.edit().putString(KEY_THEME_MODE, name).apply() }

    fun getTransitionFeel(): String? = prefs.getString(KEY_TRANSITION_FEEL, null)
    fun setTransitionFeel(name: String) { prefs.edit().putString(KEY_TRANSITION_FEEL, name).apply() }

    fun getAccent(): String? = prefs.getString(KEY_ACCENT, null)
    fun setAccent(name: String) { prefs.edit().putString(KEY_ACCENT, name).apply() }

    fun getGlassOpacity(): Float = prefs.getFloat(KEY_GLASS_OPACITY, 0.90f).coerceIn(0.35f, 0.90f)
    fun setGlassOpacity(value: Float) { prefs.edit().putFloat(KEY_GLASS_OPACITY, value).apply() }

    fun getGlassBlur(): Int = prefs.getInt(KEY_GLASS_BLUR, 16).coerceIn(0, 32)
    fun setGlassBlur(value: Int) { prefs.edit().putInt(KEY_GLASS_BLUR, value).apply() }

    fun getRimGlow(): Boolean = prefs.getBoolean(KEY_RIM_GLOW, true)
    fun setRimGlow(value: Boolean) { prefs.edit().putBoolean(KEY_RIM_GLOW, value).apply() }

    fun getJellyPress(): Boolean = prefs.getBoolean(KEY_JELLY_PRESS, true)
    fun setJellyPress(value: Boolean) { prefs.edit().putBoolean(KEY_JELLY_PRESS, value).apply() }

    fun getArabicSize(): Int = prefs.getInt(KEY_ARABIC_SIZE, 25).coerceIn(18, 36)
    fun setArabicSize(value: Int) { prefs.edit().putInt(KEY_ARABIC_SIZE, value).apply() }

    fun getBackHoldMs(): Int = prefs.getInt(KEY_BACK_HOLD_MS, 150).coerceIn(100, 600)
    fun setBackHoldMs(value: Int) { prefs.edit().putInt(KEY_BACK_HOLD_MS, value).apply() }

    fun getMushafPaper(): String? = prefs.getString(KEY_MUSHAF_PAPER, null)
    fun setMushafPaper(name: String) { prefs.edit().putString(KEY_MUSHAF_PAPER, name).apply() }

    fun getArabicFont(): String? = prefs.getString(KEY_ARABIC_FONT, null)
    fun setArabicFont(name: String) { prefs.edit().putString(KEY_ARABIC_FONT, name).apply() }

    fun getFontScope(): String? = prefs.getString(KEY_FONT_SCOPE, null)
    fun setFontScope(name: String) { prefs.edit().putString(KEY_FONT_SCOPE, name).apply() }

    fun getTajweedEnabled(): Boolean = prefs.getBoolean(KEY_TAJWEED, false)
    fun setTajweedEnabled(value: Boolean) { prefs.edit().putBoolean(KEY_TAJWEED, value).apply() }

    fun getMadaniEnabled(): Boolean = prefs.getBoolean(KEY_MADANI, true)
    fun setMadaniEnabled(value: Boolean) { prefs.edit().putBoolean(KEY_MADANI, value).apply() }

    fun isMadaniPromptDone(): Boolean = prefs.getBoolean(KEY_MADANI_PROMPT_DONE, false)
    fun setMadaniPromptDone(value: Boolean) { prefs.edit().putBoolean(KEY_MADANI_PROMPT_DONE, value).apply() }

    fun getLastReadSurah(): Int = prefs.getInt(KEY_LAST_READ_SURAH, 0)
    fun getLastReadItem(): Int = prefs.getInt(KEY_LAST_READ_ITEM, 0)
    fun getLastReadOffset(): Int = prefs.getInt(KEY_LAST_READ_OFFSET, 0)
    fun saveLastRead(surah: Int, itemIndex: Int, scrollOffset: Int) {
        prefs.edit()
            .putInt(KEY_LAST_READ_SURAH, surah)
            .putInt(KEY_LAST_READ_ITEM, itemIndex)
            .putInt(KEY_LAST_READ_OFFSET, scrollOffset)
            .apply()
    }

    fun getReducedMotion(): Boolean = prefs.getBoolean(KEY_REDUCED_MOTION, false)
    fun setReducedMotion(value: Boolean) { prefs.edit().putBoolean(KEY_REDUCED_MOTION, value).apply() }

    fun getTranslationMode(): Boolean = prefs.getBoolean(KEY_TRANSLATION_MODE, false)
    fun setTranslationMode(value: Boolean) { prefs.edit().putBoolean(KEY_TRANSLATION_MODE, value).apply() }

    fun getTranslationSize(): Int = prefs.getInt(KEY_TRANSLATION_SIZE, 15).coerceIn(12, 24)
    fun setTranslationSize(value: Int) { prefs.edit().putInt(KEY_TRANSLATION_SIZE, value).apply() }

    fun isOnboardingDone(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
    fun setOnboardingDone(value: Boolean) { prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply() }

    fun getHadithLanguage(): String = prefs.getString(KEY_HADITH_LANGUAGE, "en") ?: "en"
    fun setHadithLanguage(code: String) { prefs.edit().putString(KEY_HADITH_LANGUAGE, code).apply() }

    fun getBookmarks(): List<String> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun toggleBookmark(surah: Int, ayah: Int, viewMode: String = "madani"): List<String> {
        val prefix = "$surah:$ayah"
        val cur = getBookmarks().toMutableList()
        val removed = cur.removeAll { it == prefix || it.startsWith("$prefix:") }
        if (!removed) {
            cur.add(0, "$prefix:$viewMode") // newest first, remembers view mode
        }
        val arr = org.json.JSONArray()
        cur.forEach { arr.put(it) }
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
        return cur
    }

    fun removeBookmark(key: String): List<String> {
        val prefix = key.split(':').take(2).joinToString(":")
        val cur = getBookmarks().toMutableList()
        cur.removeAll { it == key || it == prefix || it.startsWith("$prefix:") }
        val arr = org.json.JSONArray()
        cur.forEach { arr.put(it) }
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
        return cur
    }

    fun getBookmarkPins(): List<BookmarkPin> {
        val raw = prefs.getString(KEY_BOOKMARK_PINS, null) ?: return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                BookmarkPin(
                    id = o.getString("id"),
                    kind = o.optString("kind", "quran"),
                    targetId = o.optString("targetId", "1"),
                    label = o.optString("label", "Bookmark"),
                    subId = o.optInt("subId", 0),
                    nx = o.optDouble("nx", 0.5).toFloat().coerceIn(0f, 1f),
                    ny = o.optDouble("ny", 0.5).toFloat().coerceIn(0f, 1f),
                    viewMode = o.optString("viewMode", "madani"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveBookmarkPins(pins: List<BookmarkPin>) {
        val arr = org.json.JSONArray()
        pins.forEach { p ->
            arr.put(
                org.json.JSONObject()
                    .put("id", p.id)
                    .put("kind", p.kind)
                    .put("targetId", p.targetId)
                    .put("label", p.label)
                    .put("subId", p.subId)
                    .put("nx", p.nx.toDouble())
                    .put("ny", p.ny.toDouble())
                    .put("viewMode", p.viewMode),
            )
        }
        prefs.edit().putString(KEY_BOOKMARK_PINS, arr.toString()).apply()
    }

    fun addBookmarkPin(pin: BookmarkPin): List<BookmarkPin> {
        val next = listOf(pin) + getBookmarkPins().filterNot { it.id == pin.id }
        saveBookmarkPins(next)
        return next
    }

    fun removeBookmarkPin(id: String): List<BookmarkPin> {
        val next = getBookmarkPins().filterNot { it.id == id }
        saveBookmarkPins(next)
        return next
    }

    fun getReciterId(): String? = prefs.getString(KEY_RECITER_ID, null)
    fun setReciterId(id: String) { prefs.edit().putString(KEY_RECITER_ID, id).apply() }

    fun getActiveTranslations(): Set<String> {
        val saved = prefs.getStringSet(KEY_ACTIVE_TRANSLATIONS, null)?.toSet()
        return if (saved.isNullOrEmpty()) setOf(TranslationManager.BUILTIN_SAHIH_ID) else saved
    }

    fun setActiveTranslations(ids: Set<String>) {
        val clean = if (ids.isEmpty()) setOf(TranslationManager.BUILTIN_SAHIH_ID) else ids
        prefs.edit().putStringSet(KEY_ACTIVE_TRANSLATIONS, clean).apply()
    }

    companion object {
        private const val ENTRIES_ASSET = "entries.json"
        private const val PONDER_BASE_URL =
            "https://raw.githubusercontent.com/jaheent/alqurandata/main/ponder"
        private const val PONDER_URL = "$PONDER_BASE_URL/entries.json"
        private const val PREFS_NAME = "quran_space_prefs"

        internal fun parseJournalJson(raw: String): JournalData {
            val root = JSONObject(raw)

            val topicsArr = root.getJSONArray("topics")
            val topics = List(topicsArr.length()) { i ->
                val t = topicsArr.getJSONObject(i)
                JournalTopic(
                    id = t.getString("id"),
                    name = t.getString("name"),
                    description = t.optString("description", ""),
                )
            }

            val entriesArr = root.getJSONArray("entries")
            val entries = List(entriesArr.length()) { i ->
                val e = entriesArr.getJSONObject(i)
                val tagsArr = e.optJSONArray("tags")
                val tags = if (tagsArr != null) {
                    List(tagsArr.length()) { j -> tagsArr.getString(j) }
                } else emptyList()

                val ayahsArr = e.optJSONArray("ayahs")
                val ayahKeys = if (ayahsArr != null) {
                    List(ayahsArr.length()) { j -> ayahsArr.getString(j) }
                } else emptyList()

                val secArr = e.optJSONArray("sections")
                val sections = if (secArr != null) {
                    List(secArr.length()) { j ->
                        val s = secArr.getJSONObject(j)
                        val tableObj = s.optJSONObject("table")?.let { tObj ->
                            val hArr = tObj.optJSONArray("headers")
                            val rArr = tObj.optJSONArray("rows")
                            if (hArr != null && rArr != null) {
                                val headers = List(hArr.length()) { h -> hArr.getString(h) }
                                val rows = List(rArr.length()) { r ->
                                    val rowArr = rArr.getJSONArray(r)
                                    List(rowArr.length()) { c -> rowArr.getString(c) }
                                }
                                JournalTable(headers = headers, rows = rows)
                            } else null
                        }
                        JournalSection(
                            label = s.getString("label"),
                            body = s.optString("body", ""),
                            table = tableObj,
                        )
                    }
                } else emptyList()

                val exArr = e.optJSONArray("excerpts")
                val excerpts = if (exArr != null) {
                    List(exArr.length()) { j ->
                        val ex = exArr.getJSONObject(j)
                        JournalExcerpt(
                            ref = ex.optString("ref", ""),
                            ar = ex.optString("ar", ""),
                            en = ex.optString("en", ""),
                        )
                    }
                } else emptyList()

                val fnArr = e.optJSONArray("footnotes")
                val footnotes = if (fnArr != null) {
                    List(fnArr.length()) { j -> fnArr.getString(j) }
                } else emptyList()

                JournalEntry(
                    id = e.getString("id"),
                    topicId = e.getString("topic"),
                    date = e.optString("date", ""),
                    ref = e.optString("ref", ""),
                    title = e.getString("title"),
                    subtitle = e.optString("subtitle", ""),
                    tags = tags,
                    ayahKeys = ayahKeys,
                    stripBismillahFirst = e.optBoolean("strip_bismillah_first", false),
                    sections = sections,
                    footnotes = footnotes,
                    visualAsset = e.optString("visual", ""),
                    excerpts = excerpts,
                )
            }

            return JournalData(topics = topics, entries = entries)
        }
        private const val KEY_READ_ENTRIES = "read_entries"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_TRANSITION_FEEL = "transition_feel"
        private const val KEY_ACCENT = "accent_preset"
        private const val KEY_GLASS_OPACITY = "glass_opacity"
        private const val KEY_GLASS_BLUR = "glass_blur"
        private const val KEY_RIM_GLOW = "rim_glow"
        private const val KEY_JELLY_PRESS = "jelly_press"
        private const val KEY_ARABIC_SIZE = "arabic_size"
        private const val KEY_BACK_HOLD_MS = "back_hold_ms"
        private const val KEY_MUSHAF_PAPER = "mushaf_paper"
        private const val KEY_ARABIC_FONT = "arabic_font"
        private const val KEY_FONT_SCOPE = "font_scope"
        private const val KEY_TAJWEED = "tajweed_enabled"
        private const val KEY_MADANI = "madani_enabled"
        private const val KEY_MADANI_PROMPT_DONE = "madani_prompt_done"
        private const val KEY_LAST_READ_SURAH = "last_read_surah"
        private const val KEY_LAST_READ_ITEM = "last_read_item"
        private const val KEY_LAST_READ_OFFSET = "last_read_offset"
        private const val KEY_REDUCED_MOTION = "reduced_motion"
        private const val KEY_TRANSLATION_MODE = "translation_mode"
        private const val KEY_TRANSLATION_SIZE = "translation_size"
        private const val KEY_ACTIVE_TRANSLATIONS = "active_translations"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_HADITH_LANGUAGE = "hadith_language"
        private const val KEY_RECITER_ID = "reciter_id"
        private const val KEY_BOOKMARKS = "bookmarks_json"
        private const val KEY_BOOKMARK_PINS = "bookmarks_pins_json"
    }
}

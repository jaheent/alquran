package com.quran.space.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class JournalTopic(
    val id: String,
    val name: String,
    val description: String,
)

data class JournalSection(
    val label: String,
    val body: String,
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

    suspend fun loadJournal(): JournalData = withContext(Dispatchers.IO) {
        val raw = appContext.assets.open(ENTRIES_ASSET).bufferedReader().use { it.readText() }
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
                    JournalSection(
                        label = s.getString("label"),
                        body = s.getString("body"),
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
            )
        }

        JournalData(topics = topics, entries = entries)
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
        private const val PREFS_NAME = "quran_space_prefs"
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
    }
}

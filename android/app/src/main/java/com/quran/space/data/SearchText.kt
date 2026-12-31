package com.quran.space.data

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight

private val ARABIC_DIACRITICS_REGEX = Regex("""[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06DC\u06DF-\u06E4\u06E7\u06E8\u06EA-\u06ED\u0640]""")

/**
 * Strips Arabic harakat/tatweel and unifies alef/yaa/taa-marbuta forms so
 * queries match normalized FTS5 columns and Ponder entries reliably.
 */
fun normalizeArabic(input: String): String = input
    .replace(ARABIC_DIACRITICS_REGEX, "")
    .replace('أ', 'ا')
    .replace('إ', 'ا')
    .replace('آ', 'ا')
    .replace('ٱ', 'ا')
    .replace('ى', 'ي')
    .replace('ة', 'ه')
    .replace('ؤ', 'و')
    .replace('ئ', 'ي')

fun containsArabic(input: String): Boolean = input.any { it in '\u0600'..'\u06FF' }

sealed interface SearchShortcut {
    data class AyahRef(val surah: Int, val ayah: Int) : SearchShortcut
    data class SurahRef(val surah: Int) : SearchShortcut
    data class JuzRef(val juz: Int) : SearchShortcut
    data class HadithRef(val collection: String, val number: Double) : SearchShortcut
}

/**
 * Parses compact jump commands typed into the single search box:
 * - "2:255" -> Surah 2, Ayah 255
 * - "s 36" / "surah 36" -> Surah 36
 * - "juz 30" / "j 30" -> Juz 30
 * - "b 1" / "bukhari 1" / "m 196" / "muslim 196" -> Hadith #
 */
fun parseSearchShortcut(raw: String): SearchShortcut? {
    val q = raw.trim().lowercase()
    if (q.isEmpty()) return null

    Regex("""^(\d{1,3}):(\d{1,3})$""").matchEntire(q)?.let { m ->
        val s = m.groupValues[1].toIntOrNull() ?: return null
        val a = m.groupValues[2].toIntOrNull() ?: return null
        if (s in 1..114 && a >= 1) return SearchShortcut.AyahRef(s, a)
    }
    Regex("""^(?:s|surah)\s*(\d{1,3})$""").matchEntire(q)?.let { m ->
        val s = m.groupValues[1].toIntOrNull() ?: return null
        if (s in 1..114) return SearchShortcut.SurahRef(s)
    }
    Regex("""^(?:j|juz)\s*(\d{1,2})$""").matchEntire(q)?.let { m ->
        val j = m.groupValues[1].toIntOrNull() ?: return null
        if (j in 1..30) return SearchShortcut.JuzRef(j)
    }
    Regex("""^(b|bukhari|m|muslim)\s*#?\s*(\d+(?:\.\d+)?)$""").matchEntire(q)?.let { m ->
        val col = if (m.groupValues[1].startsWith("b")) "bukhari" else "muslim"
        val num = m.groupValues[2].toDoubleOrNull() ?: return null
        if (num > 0) return SearchShortcut.HadithRef(col, num)
    }
    return null
}

/** Extracts a compact snippet centered around the first match (or leading text if not found). */
fun buildMatchSnippet(text: String, query: String, maxLen: Int = 110): String {
    val clean = text.replace('\n', ' ').trim()
    val q = query.trim()
    if (clean.length <= maxLen || q.isEmpty()) return clean
    val idx = clean.indexOf(q, ignoreCase = true)
    if (idx < 0) return clean.take(maxLen).trimEnd() + "…"
    val start = (idx - 32).coerceAtLeast(0)
    val end = (idx + q.length + 62).coerceAtMost(clean.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < clean.length) "…" else ""
    return prefix + clean.substring(start, end).trim() + suffix
}

/** Bolds all case-insensitive occurrences of [query] inside [text]. */
fun highlightMatch(text: String, query: String): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val found = text.indexOf(q, startIndex = cursor, ignoreCase = true)
            if (found < 0) {
                append(text.substring(cursor))
                break
            }
            if (found > cursor) append(text.substring(cursor, found))
            val matchEnd = (found + q.length).coerceAtMost(text.length)
            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
            append(text.substring(found, matchEnd))
            pop()
            cursor = matchEnd
        }
    }
}

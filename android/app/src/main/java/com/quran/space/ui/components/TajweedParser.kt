package com.quran.space.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

/**
 * Parses api.alquran.cloud quran-tajweed markup (`[rule(:id)?[text]`) into a calm,
 * low-eye-strain AnnotatedString tuned separately for light paper and dark paper.
 */
fun parseTajweed(
    raw: String,
    isDarkPaper: Boolean,
): AnnotatedString {
    val stack = ArrayDeque<String>()
    val tagBuf = StringBuilder()

    return buildAnnotatedString {
        var openColor: Color? = null
        var i = 0
        val n = raw.length
        while (i < n) {
            val ch = raw[i]
            if (ch == '[') {
                val inner = raw.indexOf('[', i + 1)
                if (inner > i + 1) {
                    tagBuf.setLength(0)
                    var valid = true
                    for (j in i + 1 until inner) {
                        val c = raw[j]
                        if (c in 'a'..'z' || c in '0'..'9' || c == ':') {
                            tagBuf.append(c)
                        } else {
                            valid = false
                            break
                        }
                    }
                    if (valid && tagBuf.isNotEmpty() && tagBuf[0] in 'a'..'z') {
                        val ruleCode = tagBuf.toString().substringBefore(':')
                        stack.addLast(ruleCode)
                        i = inner + 1
                        continue
                    }
                }
            } else if (ch == ']' && stack.isNotEmpty()) {
                stack.removeLast()
                i += 1
                continue
            }

            // Skip zero-width non-joiners that can split Arabic ligatures in some renderers
            if (ch != '\u200C') {
                val isMark = ch in '\u064B'..'\u065F' || ch == '\u0670' || ch in '\u06D6'..'\u06ED'
                // Keep combining diacritics attached to their base letter's span so shaddah/harakat never split.
                val targetColor = if (isMark) {
                    openColor
                } else {
                    stack.lastOrNull()?.let { tajweedColorFor(it, isDarkPaper) }
                }
                if (targetColor != openColor) {
                    if (openColor != null) pop()
                    if (targetColor != null) pushStyle(SpanStyle(color = targetColor))
                    openColor = targetColor
                }
                append(ch)
            }
            i += 1
        }
        if (openColor != null) pop()
    }
}

private fun tajweedColorFor(rule: String, isDark: Boolean): Color? = when (rule) {
    // Silent letters, hamzat wasl, lam shamsiyyah
    "h", "l", "s" -> if (isDark) Color(0xFF7B8494) else Color(0xFF94A3B8)
    // Ghunnah (nasalization)
    "g" -> if (isDark) Color(0xFF7BC49A) else Color(0xFF2D6A4F)
    // Ikhfa / Ikhfa shafawi
    "f", "c", "d" -> if (isDark) Color(0xFF6BBFBE) else Color(0xFF0F766E)
    // Qalqalah (echoing stop)
    "q" -> if (isDark) Color(0xFF7AB8E8) else Color(0xFF1D4ED8)
    // Idgham / Iqlab
    "a", "u", "w", "i" -> if (isDark) Color(0xFFDCA86E) else Color(0xFFB45309)
    // Madd (normal / permissible)
    "n", "p" -> if (isDark) Color(0xFFB4A1E6) else Color(0xFF6D28D9)
    // Madd (obligatory / necessary)
    "o", "m" -> if (isDark) Color(0xFFE28A9E) else Color(0xFFBE123C)
    else -> null
}

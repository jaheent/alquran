package com.quran.space.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TajweedParserTest {
    @Test
    fun stripsMarkupAndZeroWidthNonJoiner() {
        val parsed = parseTajweed("فَإِ[n[نّ]\u200Cَ", isDarkPaper = false)
        assertEquals("فَإِنّ" + "َ", parsed.text)
    }

    @Test
    fun appliesSpanStyleForKnownRule() {
        val parsed = parseTajweed("[g[مِنْ]", isDarkPaper = true)
        assertEquals("مِنْ", parsed.text)
        assertTrue(parsed.spanStyles.isNotEmpty())
    }

    @Test
    fun keepsPlainTextAndUnmatchedCloseBracket() {
        val parsed = parseTajweed("abc]def", isDarkPaper = false)
        assertEquals("abc]def", parsed.text)
        assertTrue(parsed.spanStyles.isEmpty())
    }
}

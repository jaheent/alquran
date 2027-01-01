package com.quran.space.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTextTest {
    @Test
    fun normalizesArabicDiacriticsAndForms() {
        assertEquals("الرحمن", normalizeArabic("ٱلرَّحْمَٰنِ"))
        assertEquals("امين", normalizeArabic("أمين"))
        assertTrue(containsArabic("صبر"))
        assertFalse(containsArabic("patience"))
    }

    @Test
    fun parsesSearchShortcutsAndRejectsInvalidOnes() {
        assertEquals(SearchShortcut.AyahRef(2, 255), parseSearchShortcut("2:255"))
        assertEquals(SearchShortcut.SurahRef(36), parseSearchShortcut("s 36"))
        assertEquals(SearchShortcut.JuzRef(30), parseSearchShortcut("juz 30"))
        assertEquals(SearchShortcut.HadithRef("bukhari", 1.0), parseSearchShortcut("b 1"))
        assertEquals(SearchShortcut.HadithRef("muslim", 196.0), parseSearchShortcut("muslim 196"))
        assertNull(parseSearchShortcut("115:1"))
        assertNull(parseSearchShortcut("juz 31"))
        assertNull(parseSearchShortcut("hello"))
    }

    @Test
    fun buildsCompactMatchSnippet() {
        val text = "In the beginning there was calm reflection and patience during hardship and steady gratitude."
        val snippet = buildMatchSnippet(text, "patience", maxLen = 40)
        assertTrue(snippet.contains("patience"))
        assertTrue(snippet.length <= text.length)
    }
}

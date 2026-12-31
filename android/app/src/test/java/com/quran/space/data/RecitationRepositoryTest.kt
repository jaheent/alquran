package com.quran.space.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecitationRepositoryTest {
    @Test
    fun globalAyahOffsetsAreStrictlyIncreasingForAllSurahs() {
        val starts = RecitationRepository.SURAH_GLOBAL_AYAH_START
        assertEquals(115, starts.size)
        assertEquals(1, starts[1])
        assertEquals(6231, starts[114])
        for (i in 1 until 114) {
            assertTrue("Offset $i should be < offset ${i + 1}", starts[i] < starts[i + 1])
        }
    }

    @Test
    fun reciterModeLabelsMatchCapabilities() {
        val both = Reciter(id = "a", nameEn = "A", surahServerUrl = "https://x/", ayahEditionId = "ar.a")
        val surahOnly = Reciter(id = "b", nameEn = "B", surahServerUrl = "https://x/")
        val ayahOnly = Reciter(id = "c", nameEn = "C", ayahEditionId = "ar.c")
        assertEquals("Both", both.modeLabel)
        assertEquals("Surah", surahOnly.modeLabel)
        assertEquals("Ayah", ayahOnly.modeLabel)
    }
}

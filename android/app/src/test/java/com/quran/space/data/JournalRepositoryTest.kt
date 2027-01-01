package com.quran.space.data

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalRepositoryTest {
    @Test
    fun parsesValidJournalJson() {
        val raw = """
            {
              "topics": [{"id": "t1", "name": "Tawhid", "description": "Oneness"}],
              "entries": [{
                "id": "e1",
                "topic": "t1",
                "title": "Ayatul Kursi",
                "sections": [{"label": "Core", "body": "Text"}]
              }]
            }
        """.trimIndent()
        val data = JournalRepository.parseJournalJson(raw)
        assertEquals(1, data.topics.size)
        assertEquals(1, data.entries.size)
        assertEquals("e1", data.entries[0].id)
    }

    @Test
    fun parsesEmptyEntriesList() {
        val raw = """{"topics": [], "entries": []}"""
        val data = JournalRepository.parseJournalJson(raw)
        assertTrue(data.entries.isEmpty())
    }

    @Test(expected = JSONException::class)
    fun rejectsEntryMissingTopic() {
        val raw = """{"topics": [], "entries": [{"id": "e1", "title": "No Topic"}]}"""
        JournalRepository.parseJournalJson(raw)
    }
}

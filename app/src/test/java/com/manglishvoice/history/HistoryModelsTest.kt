package com.manglishvoice.history

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryModelsTest {

    private class FakeHistoryRepository : HistoryRepository {
        private var nextId = 1L
        private val store = mutableListOf<HistoryItem>()

        override fun getAll(): List<HistoryItem> =
            store.sortedWith(compareByDescending<HistoryItem> { it.timestampMillis }.thenByDescending { it.id })

        override fun insert(
            malayalamText: String,
            rawManglishText: String,
            finalManglishText: String,
            wasCorrected: Boolean,
            timestampMillis: Long
        ): Long {
            if (malayalamText.isBlank() || finalManglishText.isBlank()) return -1L
            val id = nextId++
            store.add(HistoryItem(id, malayalamText.trim(), rawManglishText.trim(), finalManglishText.trim(), timestampMillis, wasCorrected))
            return id
        }

        override fun updateFinalText(id: Long, newFinalText: String): Boolean {
            val cleaned = newFinalText.trim()
            if (cleaned.isEmpty()) return false
            val idx = store.indexOfFirst { it.id == id }
            if (idx < 0) return false
            store[idx] = store[idx].copy(finalManglishText = cleaned)
            return true
        }

        override fun deleteById(id: Long): Boolean = store.removeAll { it.id == id }

        override fun clearAll(): Int {
            val count = store.size
            store.clear()
            return count
        }
    }

    @Test
    fun `inserts reads newest first edits deletes and clears all`() {
        val repo = FakeHistoryRepository()
        val id1 = repo.insert("നാളെ", "naale", "naale", false, timestampMillis = 100L)
        val id2 = repo.insert("ഓഫീസിൽ", "oopheesil", "office-il", true, timestampMillis = 200L)

        val list = repo.getAll()
        assertEquals(2, list.size)
        assertEquals(id2, list[0].id)
        assertEquals("office-il", list[0].finalManglishText)
        assertTrue(list[0].wasCorrected)

        assertTrue(repo.updateFinalText(id1, "Naale"))
        assertFalse(repo.updateFinalText(id1, "   "))
        assertEquals("Naale", repo.getAll().first { it.id == id1 }.finalManglishText)

        assertTrue(repo.deleteById(id2))
        assertEquals(1, repo.getAll().size)

        assertEquals(1, repo.clearAll())
        assertTrue(repo.getAll().isEmpty())
    }

    @Test
    fun `rejects blank malayalam or manglish entries`() {
        val repo = FakeHistoryRepository()
        assertEquals(-1L, repo.insert("   ", "naale", "naale", false))
        assertEquals(-1L, repo.insert("നാളെ", "naale", "   ", false))
        assertTrue(repo.getAll().isEmpty())
    }
}

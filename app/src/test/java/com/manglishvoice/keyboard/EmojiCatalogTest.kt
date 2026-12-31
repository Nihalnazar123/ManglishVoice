package com.manglishvoice.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogTest {

    @Test
    fun `all non-recent emoji categories are populated`() {
        EmojiCategory.entries
            .filter { it != EmojiCategory.RECENT }
            .forEach { category ->
                val list = EmojiCatalog.emojisFor(category, emptyList())
                assertTrue("Category $category should not be empty", list.isNotEmpty())
            }
    }

    @Test
    fun `mergeRecent prepends deduplicates and enforces maxCount`() {
        val step1 = EmojiCatalog.mergeRecent(emptyList(), "😀", maxCount = 3)
        assertEquals(listOf("😀"), step1)

        val step2 = EmojiCatalog.mergeRecent(step1, "🙏", maxCount = 3)
        assertEquals(listOf("🙏", "😀"), step2)

        val step3 = EmojiCatalog.mergeRecent(step2, "❤️", maxCount = 3)
        assertEquals(listOf("❤️", "🙏", "😀"), step3)

        val step4 = EmojiCatalog.mergeRecent(step3, "🙏", maxCount = 3)
        assertEquals(listOf("🙏", "❤️", "😀"), step4)

        val step5 = EmojiCatalog.mergeRecent(step4, "☕", maxCount = 3)
        assertEquals(listOf("☕", "🙏", "❤️"), step5)
    }

    @Test
    fun `personal dictionary words surface in suggestion engine`() {
        val engine = com.manglishvoice.suggestions.BilingualSuggestionEngine(
            personalWordsProvider = { setOf("Kozhikode", "Thrissur") }
        )
        val results = engine.suggest(currentWord = "kozh", previousWord = null, maxResults = 5)
        assertTrue(results.any { it.text.equals("Kozhikode", ignoreCase = true) })
    }
}

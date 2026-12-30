package com.manglishvoice.suggestions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BilingualSuggestionEngineTest {

    private val engine = BilingualSuggestionEngine()

    @Test
    fun `returns both english and manglish candidates in one unified list`() {
        val results = engine.suggest(currentWord = "na", previousWord = null, maxResults = 6)
        assertTrue(results.any { it.language == SuggestionLanguage.ENGLISH })
        assertTrue(results.any { it.language == SuggestionLanguage.MANGLISH })
        // No duplicates (case-insensitive).
        assertEquals(results.size, results.map { it.text.lowercase() }.toSet().size)
    }

    @Test
    fun `surfaces manglish spelling variants when typing njan`() {
        val results = engine.suggest(currentWord = "njan", previousWord = null, maxResults = 6)
        val texts = results.map { it.text }
        assertTrue(texts.contains("njaan"))
        assertTrue(texts.contains("njan"))
    }

    @Test
    fun `returns next word predictions after space using previous word`() {
        val manglishNext = engine.suggest(currentWord = "", previousWord = "naale", maxResults = 4)
        assertTrue(manglishNext.isNotEmpty())
        assertTrue(manglishNext.all { it.source == SuggestionSource.NEXT_WORD })
        assertTrue(manglishNext.any { it.text == "kaanam" || it.text == "varum" })

        val englishNext = engine.suggest(currentWord = "", previousWord = "good", maxResults = 4)
        assertTrue(englishNext.any { it.text == "morning" })
    }

    @Test
    fun `preserves leading capitalization for typed word`() {
        val results = engine.suggest(currentWord = "Njan", previousWord = null, maxResults = 4)
        assertTrue(results.all { it.text.first().isUpperCase() })
    }

    @Test
    fun `returns empty for digits punctuation or unknown gibberish without fabrication`() {
        assertTrue(engine.suggest("1234", null, 6).isEmpty())
        assertTrue(engine.suggest("??!", null, 6).isEmpty())
        assertTrue(engine.suggest("zzqqxx", null, 6).isEmpty())
        assertFalse(engine.suggest("ok", null, 6).isEmpty())
    }
}

package com.manglishvoice.transliteration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConservativeManglishCorrectorTest {

    private val corrector = ConservativeManglishCorrector()

    @Test
    fun `polishes high confidence loanwords and pronouns without translating`() {
        val result = corrector.correct("naale njaan oopheesil varum")
        assertTrue(result.wasCorrected)
        assertFalse(result.usedFallback)
        assertEquals("naale njaan oopheesil varum", result.rawText)
        assertEquals("naale njan office-il varum", result.finalText)
        assertFalse(result.finalText.lowercase().contains("tomorrow"))
    }

    @Test
    fun `normalizes extra spaces and stray space before punctuation`() {
        val result = corrector.correct("ningal   evideyaanu ?")
        assertTrue(result.wasCorrected)
        assertEquals("ningal evideyaanu?", result.finalText)
    }

    @Test
    fun `preserves names ambiguous words mixed english numbers and emoji`() {
        val input = "Basil Kochi-yil 2026 meettingil varum! 😊"
        val result = corrector.correct(input)
        assertEquals("Basil Kochi-yil 2026 meeting-il varum! 😊", result.finalText)
    }

    @Test
    fun `leaves unknown and already clean informal manglish untouched`() {
        val input = "da macha scene illa"
        val result = corrector.correct(input)
        assertFalse(result.wasCorrected)
        assertEquals(input, result.finalText)
    }

    @Test
    fun `handles blank input safely`() {
        val result = corrector.correct("   ")
        assertFalse(result.wasCorrected)
        assertEquals("   ", result.finalText)
    }
}

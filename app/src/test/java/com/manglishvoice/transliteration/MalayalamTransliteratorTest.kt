package com.manglishvoice.transliteration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MalayalamTransliteratorTest {

    private val transliterator = MalayalamTransliterator()

    @Test
    fun `handles empty and whitespace input`() {
        assertEquals("", transliterator.transliterate(""))
        assertEquals("   ", transliterator.transliterate("   "))
    }

    @Test
    fun `transliterates independent vowels short and long`() {
        assertEquals("a aa i ee u oo", transliterator.transliterate("അ ആ ഇ ഈ ഉ ഊ"))
        assertEquals("e ee ai o oo au", transliterator.transliterate("എ ഏ ഐ ഒ ഓ ഔ"))
        assertEquals("ru", transliterator.transliterate("ഋ"))
    }

    @Test
    fun `transliterates consonants with inherent vowel and matras`() {
        assertEquals("ka kaa ki kee ku koo", transliterator.transliterate("ക കാ കി കീ കു കൂ"))
        assertEquals("ke kee kai ko koo kau", transliterator.transliterate("കെ കേ കൈ കൊ കോ കൗ"))
        assertEquals("kru", transliterator.transliterate("കൃ"))
    }

    @Test
    fun `transliterates chillus without inherent vowel`() {
        assertEquals("n", transliterator.transliterate("ൺ"))
        assertEquals("n", transliterator.transliterate("ൻ"))
        assertEquals("r", transliterator.transliterate("ർ"))
        assertEquals("l", transliterator.transliterate("ൽ"))
        assertEquals("l", transliterator.transliterate("ൾ"))
        assertEquals("k", transliterator.transliterate("ൿ"))
        assertEquals("njaan", transliterator.transliterate("ഞാൻ"))
        assertEquals("varunnu", transliterator.transliterate("വരുന്നു"))
    }

    @Test
    fun `transliterates common conjuncts accurately`() {
        assertEquals("engane", transliterator.transliterate("എങ്ങനെ"))
        assertEquals("ningal", transliterator.transliterate("നിങ്ങൾ"))
        assertEquals("ente", transliterator.transliterate("എന്റെ"))
        assertEquals("ninte", transliterator.transliterate("നിന്റെ"))
        assertEquals("pattum", transliterator.transliterate("പറ്റും"))
        assertEquals("paranju", transliterator.transliterate("പറഞ്ഞു"))
        assertEquals("kshamikkuka", transliterator.transliterate("ക്ഷമിക്കുക"))
        assertEquals("amma", transliterator.transliterate("അമ്മ"))
        assertEquals("nalla", transliterator.transliterate("നല്ല"))
    }

    @Test
    fun `handles anusvara visarga and word-final virama`() {
        assertEquals("samam", transliterator.transliterate("സമം"))
        assertEquals("namah", transliterator.transliterate("നമഃ"))
        assertEquals("vannu", transliterator.transliterate("വന്ന്"))
        assertEquals("cheythu", transliterator.transliterate("ചെയ്ത്"))
    }

    @Test
    fun `transliterates malayalam numerals and preserves ascii digits`() {
        assertEquals("0123456789", transliterator.transliterate("൦൧൨൩൪൫൬൭൮൯"))
        assertEquals("2026", transliterator.transliterate("2026"))
    }

    @Test
    fun `preserves mixed english punctuation and emoji without translation`() {
        val result = transliterator.transliterate("നാളെ office-ൽ കാണാം! 😊")
        assertEquals("naale office-l kaanaam! 😊", result)
        assertFalse(result.lowercase().contains("tomorrow"))
        assertFalse(result.lowercase().contains("meet"))
    }

    @Test
    fun `transliterates core product sentences deterministically`() {
        val sentence1 = transliterator.transliterate("നാളെ ഞാൻ ഓഫീസിൽ വരും")
        assertEquals("naale njaan oopheesil varum", sentence1)

        val sentence2 = transliterator.transliterate("നിങ്ങൾ എവിടെയാണ്?")
        assertEquals("ningal evideyaanu?", sentence2)

        // Ensure deterministic output across repeated invocations.
        assertEquals(sentence1, transliterator.transliterate("നാളെ ഞാൻ ഓഫീസിൽ വരും"))
    }

    @Test
    fun `handles malformed or stray unicode safely`() {
        assertEquals("", transliterator.transliterate("\u0D4D"))
        assertEquals("aa", transliterator.transliterate("\u0D3E"))
        assertEquals("ka", transliterator.transliterate("\u0D4Dക"))
    }
}

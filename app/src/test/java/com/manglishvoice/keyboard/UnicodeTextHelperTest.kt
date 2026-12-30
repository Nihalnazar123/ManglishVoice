package com.manglishvoice.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test

class UnicodeTextHelperTest {

    @Test
    fun `handles null empty and ascii text`() {
        assertEquals(0, UnicodeTextHelper.lastGraphemeLength(null))
        assertEquals(0, UnicodeTextHelper.lastGraphemeLength(""))
        assertEquals(1, UnicodeTextHelper.lastGraphemeLength("a"))
        assertEquals(1, UnicodeTextHelper.lastGraphemeLength("hello"))
    }

    @Test
    fun `deletes surrogate pair and zwj emoji sequences as single grapheme`() {
        val thumbsUp = "hi👍"
        assertEquals(2, UnicodeTextHelper.lastGraphemeLength(thumbsUp))

        val family = "ok👨‍👩‍👧‍👦"
        val familyLength = "👨‍👩‍👧‍👦".length
        assertEquals(familyLength, UnicodeTextHelper.lastGraphemeLength(family))
    }

    @Test
    fun `deletes malayalam base with vowel sign and conjunct cleanly`() {
        val kaa = "ാ".let { "ക$it" } // കാ (\u0D15\u0D3E)
        assertEquals(kaa.length, UnicodeTextHelper.lastGraphemeLength(kaa))

        val ksha = "ക്ഷ" // \u0D15\u0D4D\u0D37
        assertEquals(ksha.length, UnicodeTextHelper.lastGraphemeLength("ാക്ഷ".removePrefix("ാ")))
    }

    @Test
    fun `deletes only last character when multiple malayalam clusters present`() {
        val word = "നാളെ" // നാ + ളെ
        val lastCluster = "ളെ"
        assertEquals(lastCluster.length, UnicodeTextHelper.lastGraphemeLength(word))
    }
}

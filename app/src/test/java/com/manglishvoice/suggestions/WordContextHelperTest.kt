package com.manglishvoice.suggestions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordContextHelperTest {

    @Test
    fun `handles empty null and single word`() {
        assertEquals(WordContext("", null), WordContextHelper.extract(null))
        assertEquals(WordContext("", null), WordContextHelper.extract(""))
        assertEquals(WordContext("njan", null), WordContextHelper.extract("njan"))
    }

    @Test
    fun `extracts previous word after space and punctuation`() {
        assertEquals(WordContext("", "naale"), WordContextHelper.extract("naale "))
        assertEquals(WordContext("var", "office-il"), WordContextHelper.extract("njan office-il var"))
        assertEquals(WordContext("", "good"), WordContextHelper.extract("hello, good "))
    }

    @Test
    fun `returns null previous word when only one word before space`() {
        assertEquals(WordContext("", "good"), WordContextHelper.extract("good "))
        assertEquals(WordContext("hi", null), WordContextHelper.extract("   hi"))
    }
}

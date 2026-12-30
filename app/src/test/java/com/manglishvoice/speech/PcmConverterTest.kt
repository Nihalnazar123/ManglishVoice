package com.manglishvoice.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class PcmConverterTest {

    @Test
    fun `pcm16ToFloat converts silence and extremes within unit range`() {
        val input = shortArrayOf(0, Short.MAX_VALUE, Short.MIN_VALUE, 16384, -16384)
        val output = FloatArray(input.size)

        val count = PcmConverter.pcm16ToFloat(input, input.size, output)

        assertEquals(5, count)
        assertEquals(0f, output[0], 1e-6f)
        assertEquals(32767f / 32768f, output[1], 1e-5f)
        assertEquals(-1f, output[2], 1e-6f)
        assertEquals(0.5f, output[3], 1e-5f)
        assertEquals(-0.5f, output[4], 1e-5f)
    }

    @Test
    fun `pcm16ToFloat clamps count to smallest array`() {
        val input = shortArrayOf(1000, 2000, 3000)
        val output = FloatArray(2)

        val count = PcmConverter.pcm16ToFloat(input, 10, output)

        assertEquals(2, count)
    }

    @Test
    fun `normalizeLanguageCode extracts primary base code`() {
        assertEquals("ml", PcmConverter.normalizeLanguageCode("ml-IN"))
        assertEquals("ml", PcmConverter.normalizeLanguageCode("ML_in"))
        assertEquals("ml", PcmConverter.normalizeLanguageCode("ml"))
        assertEquals("ml", PcmConverter.normalizeLanguageCode(null))
        assertEquals("ml", PcmConverter.normalizeLanguageCode("   "))
        assertEquals("en", PcmConverter.normalizeLanguageCode("en-US"))
    }
}

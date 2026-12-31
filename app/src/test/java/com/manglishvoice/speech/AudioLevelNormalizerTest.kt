package com.manglishvoice.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioLevelNormalizerTest {

    @Test
    fun `fromPcm16 returns zero for silence or empty input`() {
        assertEquals(0f, AudioLevelNormalizer.fromPcm16(shortArrayOf(), 0), 1e-6f)
        assertEquals(0f, AudioLevelNormalizer.fromPcm16(ShortArray(160), 160), 1e-6f)
    }

    @Test
    fun `fromPcm16 rises with speech energy and clamps at one`() {
        val quiet = ShortArray(160) { 100 }
        val speech = ShortArray(160) { 4000 }
        val loud = ShortArray(160) { Short.MAX_VALUE }

        val q = AudioLevelNormalizer.fromPcm16(quiet, quiet.size)
        val s = AudioLevelNormalizer.fromPcm16(speech, speech.size)
        val l = AudioLevelNormalizer.fromPcm16(loud, loud.size)

        assertTrue("Expected quiet < speech ($q < $s)", q < s)
        assertTrue("Expected speech in (0,1), got $s", s in 0f..1f)
        assertEquals(1f, l, 1e-6f)
    }

    @Test
    fun `fromRmsDb normalizes bounds and ignores non-finite values`() {
        assertEquals(0f, AudioLevelNormalizer.fromRmsDb(-5f), 1e-6f)
        assertEquals(0f, AudioLevelNormalizer.fromRmsDb(-2f), 1e-6f)
        assertEquals(0.5f, AudioLevelNormalizer.fromRmsDb(4f), 1e-6f)
        assertEquals(1f, AudioLevelNormalizer.fromRmsDb(10f), 1e-6f)
        assertEquals(1f, AudioLevelNormalizer.fromRmsDb(18f), 1e-6f)
        assertEquals(0f, AudioLevelNormalizer.fromRmsDb(Float.NaN), 1e-6f)
        assertEquals(0f, AudioLevelNormalizer.fromRmsDb(Float.POSITIVE_INFINITY), 1e-6f)
    }
}

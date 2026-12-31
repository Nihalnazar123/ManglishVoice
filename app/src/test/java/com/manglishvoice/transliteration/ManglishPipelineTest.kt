package com.manglishvoice.transliteration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ManglishPipelineTest {

    private val pipeline = ManglishPipeline()

    @Test
    fun `returns null for empty or blank input`() {
        assertNull(pipeline.process(""))
        assertNull(pipeline.process("   \n\t  "))
    }

    @Test
    fun `converts malayalam phrase into structured pipeline result`() {
        val result = pipeline.process("  നിങ്ങൾ എവിടെയാണ്?  ")
        assertNotNull(result)
        assertEquals("നിങ്ങൾ എവിടെയാണ്?", result?.malayalamText)
        assertEquals("ningal evideyaanu?", result?.manglishText)
    }

    @Test
    fun `preserves mixed english and avoids translation`() {
        val result = pipeline.process("നാളെ office-ൽ കാണാം!")
        assertNotNull(result)
        assertEquals("naale office-l kaanaam!", result?.manglishText)
    }

    @Test
    fun `formatForInsertion prepends single space only after non-whitespace`() {
        assertEquals("naale", pipeline.formatForInsertion("naale", null))
        assertEquals("naale", pipeline.formatForInsertion("naale", ' '))
        assertEquals("naale", pipeline.formatForInsertion("naale", '\n'))
        assertEquals(" naale", pipeline.formatForInsertion("naale", 'i'))
        assertEquals(" naale", pipeline.formatForInsertion("naale", '.'))
        assertEquals("", pipeline.formatForInsertion("", 'a'))
    }

    @Test
    fun `applies conservative correction only when enabled`() {
        val disabled = ManglishPipeline(isCorrectionEnabledProvider = { false })
        val rawResult = disabled.process("നാളെ ഞാൻ ഓഫീസിൽ വരും")
        assertEquals("naale njaan oopheesil varum", rawResult?.rawManglishText)
        assertEquals("naale njaan office-il varum", rawResult?.manglishText)
        assertEquals(false, rawResult?.correctionApplied)

        val enabled = ManglishPipeline(isCorrectionEnabledProvider = { true })
        val correctedResult = enabled.process("നാളെ ഞാൻ ഓഫീസിൽ വരും")
        assertEquals("naale njaan oopheesil varum", correctedResult?.rawManglishText)
        assertEquals("naale njan office-il varum", correctedResult?.manglishText)
        assertEquals(true, correctedResult?.correctionApplied)
    }

    @Test
    fun `falls back to raw transliteration when corrector fails or returns blank`() {
        val throwingCorrector = ManglishCorrector { throw IllegalStateException("timeout") }
        val throwingPipeline = ManglishPipeline(
            corrector = throwingCorrector,
            isCorrectionEnabledProvider = { true }
        )
        val result1 = throwingPipeline.process("നാളെ ഞാൻ ഓഫീസിൽ വരും")
        assertEquals("naale njaan office-il varum", result1?.manglishText)
        assertEquals(true, result1?.usedCorrectionFallback)
        assertEquals(false, result1?.correctionApplied)

        val blankCorrector = ManglishCorrector {
            CorrectionResult(rawText = it, finalText = "   ", wasCorrected = true)
        }
        val blankPipeline = ManglishPipeline(
            corrector = blankCorrector,
            isCorrectionEnabledProvider = { true }
        )
        val result2 = blankPipeline.process("നാളെ ഞാൻ ഓഫീസിൽ വരും")
        assertEquals("naale njaan office-il varum", result2?.manglishText)
        assertEquals(false, result2?.correctionApplied)
    }
}

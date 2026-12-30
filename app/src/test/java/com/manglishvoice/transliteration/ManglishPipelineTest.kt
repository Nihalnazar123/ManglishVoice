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
}

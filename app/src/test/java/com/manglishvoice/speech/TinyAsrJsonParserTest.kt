package com.manglishvoice.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TinyAsrJsonParserTest {

    @Test
    fun `parseEvents handles commit partial and eou events`() {
        val json = """
            [
              {"type":"commit","words":[{"text":"നാളെ","start":0.1,"end":0.4},{"text":"ഞാൻ","start":0.5,"end":0.8}]},
              {"type":"partial","open":[{"text":"ഓഫീസിൽ"}],"tail":[{"text":"വരും"}]},
              {"type":"eou","at":1.5,"p":0.91}
            ]
        """.trimIndent()

        val events = TinyAsrJsonParser.parseEvents(json)

        assertEquals(listOf("നാളെ", "ഞാൻ"), events.committedWords)
        assertNull(events.replacedWords)
        assertEquals(listOf("ഓഫീസിൽ", "വരും"), events.partialWords)
        assertTrue(events.endOfUtterance)
    }

    @Test
    fun `parseEvents handles replace event and unicode escapes`() {
        val json = """
            [{"type":"replace","words":[{"text":"\u0d28\u0d2e\u0d38\u0d4d\u0d15\u0d3e\u0d30\u0d02"}]}]
        """.trimIndent()

        val events = TinyAsrJsonParser.parseEvents(json)

        assertEquals(listOf("നമസ്കാരം"), events.replacedWords)
        assertFalse(events.endOfUtterance)
    }

    @Test
    fun `parseEvents ignores low probability eou`() {
        val json = """[{"type":"eou","at":0.8,"p":0.32}]"""

        val events = TinyAsrJsonParser.parseEvents(json)

        assertFalse(events.endOfUtterance)
    }

    @Test
    fun `parseEvents fails closed on null blank or malformed json`() {
        assertEquals(TinyAsrEvents(), TinyAsrJsonParser.parseEvents(null))
        assertEquals(TinyAsrEvents(), TinyAsrJsonParser.parseEvents(""))
        assertEquals(TinyAsrEvents(), TinyAsrJsonParser.parseEvents("[]"))
        assertEquals(TinyAsrEvents(), TinyAsrJsonParser.parseEvents("{not-an-array"))
        assertEquals(TinyAsrEvents(), TinyAsrJsonParser.parseEvents("[{\"type\":\"commit\""))
    }

    @Test
    fun `joinWords formats spacing and closing punctuation cleanly`() {
        assertEquals("നാളെ ഞാൻ വരും.", TinyAsrJsonParser.joinWords(listOf("നാളെ", " ", "ഞാൻ", "വരും", ".")))
        assertEquals("", TinyAsrJsonParser.joinWords(emptyList()))
        assertEquals("നമസ്കാരം!", TinyAsrJsonParser.joinWords(listOf("നമസ്കാരം", "!")))
        assertEquals("നമസ്കാരം.", TinyAsrJsonParser.joinWords(listOf("നമസ്കാരം.'")))
    }
}

package com.manglishvoice.transliteration

import org.junit.Assert.assertEquals
import org.junit.Test

class EnglishCodeSwitchRestorerTest {

    @Test
    fun `restores reported mixed Malayalam-English sentence accurately`() {
        val input = "ente peeru njan varunnathu puthanchara enna sthalathonnaanu njan inphoobaarkkil soophttveyar testtu enchineeyar varkku cheyyuka."
        val expected = "ente peeru njan varunnathu puthanchara enna sthalathonnaanu njan Infopark-il software test engineer work cheyyuka."
        assertEquals(expected, EnglishCodeSwitchRestorer.restore(input))
    }

    @Test
    fun `preserves Malayalam-only sentence completely unchanged`() {
        val input = "naale njan veettil varum ningal evideyaanu?"
        assertEquals(input, EnglishCodeSwitchRestorer.restore(input))
    }

    @Test
    fun `preserves already English tokens verbatim`() {
        val input = "Njan Google Meet-il join cheyyam using Chrome and Slack"
        assertEquals(input, EnglishCodeSwitchRestorer.restore(input))
    }

    @Test
    fun `restores tech terms job titles companies and suffixed forms`() {
        assertEquals(
            "Njan Infopark-il software tester engineer aayittu work cheyyuka",
            EnglishCodeSwitchRestorer.restore(
                "Njan inphopaarkkil soophtveyar testtar enjineeyar aayittu varkku cheyyuka"
            )
        )
        assertEquals(
            "office-il meeting undu phone edukku",
            EnglishCodeSwitchRestorer.restore("oopheesil meetting undu phoon edukku")
        )
        assertEquals(
            "WhatsApp message send cheyyu",
            EnglishCodeSwitchRestorer.restore("vaattsapp messej send cheyyu")
        )
    }

    @Test
    fun `handles English words at start middle and end`() {
        assertEquals("Hello njan varum", EnglishCodeSwitchRestorer.restore("hello njan varum").replaceFirstChar { it.uppercaseChar() })
        assertEquals("njan team-il undu", EnglishCodeSwitchRestorer.restore("njan teemil undu"))
        assertEquals("entha update?", EnglishCodeSwitchRestorer.restore("entha update?"))
    }

    @Test
    fun `end-to-end ManglishPipeline preserves code-switched Malayalam script input`() {
        val pipeline = ManglishPipeline(isCorrectionEnabledProvider = { false })
        val result = pipeline.process("ഞാൻ ഇൻഫോപാർക്കിൽ സോഫ്റ്റ്‌വെയർ എഞ്ചിനീയർ വർക്ക് ചെയ്യുന്നു")
        requireNotNull(result)
        assertEquals(
            "njaan Infopark-il software engineer work cheyyunnu",
            result.manglishText
        )
    }
}

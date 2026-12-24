package com.manglishvoice.ui.setup

import com.manglishvoice.AppConfig
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemSetupHelperTest {

    @Test
    fun `isImeEnabledInList matches exact package prefix only`() {
        val enabled = listOf(
            "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME",
            "com.manglishvoice/.keyboard.ManglishInputMethod"
        )
        assertTrue(SystemSetupHelper.isImeEnabledInList(enabled, AppConfig.PACKAGE_NAME))

        val lookalike = listOf(
            "com.manglishvoice.other/.FakeIme",
            "com.manglishvoice2/.FakeIme"
        )
        assertFalse(SystemSetupHelper.isImeEnabledInList(lookalike, AppConfig.PACKAGE_NAME))
        assertFalse(SystemSetupHelper.isImeEnabledInList(emptyList(), AppConfig.PACKAGE_NAME))
    }

    @Test
    fun `isImeSelected matches exact package prefix and rejects empty or lookalike`() {
        assertTrue(
            SystemSetupHelper.isImeSelected(
                "com.manglishvoice/.keyboard.ManglishInputMethod",
                AppConfig.PACKAGE_NAME
            )
        )
        assertFalse(SystemSetupHelper.isImeSelected(null, AppConfig.PACKAGE_NAME))
        assertFalse(SystemSetupHelper.isImeSelected("", AppConfig.PACKAGE_NAME))
        assertFalse(
            SystemSetupHelper.isImeSelected(
                "com.manglishvoice2/.keyboard.FakeIme",
                AppConfig.PACKAGE_NAME
            )
        )
    }
}

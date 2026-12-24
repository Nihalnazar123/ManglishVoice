package com.manglishvoice

import org.junit.Assert.assertEquals
import org.junit.Test

class AppConfigTest {
    @Test
    fun packageNameMatchesExpectedApplicationId() {
        assertEquals("com.manglishvoice", AppConfig.PACKAGE_NAME)
    }

    @Test
    fun malayalamLocaleIsMlIn() {
        assertEquals("ml-IN", AppConfig.MALAYALAM_LOCALE)
    }
}

package com.manglishvoice.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppDestinationTest {

    @Test
    fun `setup steps progress sequentially forward and backward`() {
        assertEquals(1, SetupStep.ENABLE_KEYBOARD.stepNumber)
        assertEquals(2, SetupStep.SELECT_KEYBOARD.stepNumber)
        assertEquals(3, SetupStep.MIC_PERMISSION.stepNumber)

        assertEquals(SetupStep.SELECT_KEYBOARD, SetupStep.ENABLE_KEYBOARD.next())
        assertEquals(SetupStep.MIC_PERMISSION, SetupStep.SELECT_KEYBOARD.next())
        assertNull(SetupStep.MIC_PERMISSION.next())

        assertNull(SetupStep.ENABLE_KEYBOARD.previous())
        assertEquals(SetupStep.ENABLE_KEYBOARD, SetupStep.SELECT_KEYBOARD.previous())
        assertEquals(SetupStep.SELECT_KEYBOARD, SetupStep.MIC_PERMISSION.previous())
    }
}

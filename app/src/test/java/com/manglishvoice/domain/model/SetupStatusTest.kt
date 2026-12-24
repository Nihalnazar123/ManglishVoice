package com.manglishvoice.domain.model

import com.manglishvoice.ui.navigation.SetupStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupStatusTest {

    @Test
    fun `initial status is zero of three complete`() {
        val status = SetupStatus()
        assertEquals(0, status.completedCount)
        assertEquals(3, status.totalCount)
        assertFalse(status.isAllComplete)
        assertEquals(SetupStep.ENABLE_KEYBOARD, status.nextIncompleteStep())
    }

    @Test
    fun `nextIncompleteStep advances in expected order`() {
        assertEquals(
            SetupStep.SELECT_KEYBOARD,
            SetupStatus(isKeyboardEnabled = true).nextIncompleteStep()
        )
        assertEquals(
            SetupStep.MIC_PERMISSION,
            SetupStatus(isKeyboardEnabled = true, isKeyboardSelected = true).nextIncompleteStep()
        )
        assertNull(
            SetupStatus(
                isKeyboardEnabled = true,
                isKeyboardSelected = true,
                isMicPermissionGranted = true
            ).nextIncompleteStep()
        )
    }

    @Test
    fun `completedCount and isAllComplete reflect individual flags`() {
        val partial = SetupStatus(isMicPermissionGranted = true)
        assertEquals(1, partial.completedCount)
        assertFalse(partial.isAllComplete)
        assertTrue(partial.isStepComplete(SetupStep.MIC_PERMISSION))
        assertFalse(partial.isStepComplete(SetupStep.ENABLE_KEYBOARD))

        val complete = SetupStatus(
            isKeyboardEnabled = true,
            isKeyboardSelected = true,
            isMicPermissionGranted = true
        )
        assertEquals(3, complete.completedCount)
        assertTrue(complete.isAllComplete)
    }
}

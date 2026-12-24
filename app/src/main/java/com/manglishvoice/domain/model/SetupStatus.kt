package com.manglishvoice.domain.model

import com.manglishvoice.ui.navigation.SetupStep

/**
 * Snapshot of the live Android setup prerequisites required before voice dictation works.
 */
data class SetupStatus(
    val isKeyboardEnabled: Boolean = false,
    val isKeyboardSelected: Boolean = false,
    val isMicPermissionGranted: Boolean = false
) {
    val completedCount: Int
        get() = listOf(isKeyboardEnabled, isKeyboardSelected, isMicPermissionGranted).count { it }

    val totalCount: Int
        get() = TOTAL_STEPS

    val isAllComplete: Boolean
        get() = completedCount == TOTAL_STEPS

    fun isStepComplete(step: SetupStep): Boolean = when (step) {
        SetupStep.ENABLE_KEYBOARD -> isKeyboardEnabled
        SetupStep.SELECT_KEYBOARD -> isKeyboardSelected
        SetupStep.MIC_PERMISSION -> isMicPermissionGranted
    }

    fun nextIncompleteStep(): SetupStep? = when {
        !isKeyboardEnabled -> SetupStep.ENABLE_KEYBOARD
        !isKeyboardSelected -> SetupStep.SELECT_KEYBOARD
        !isMicPermissionGranted -> SetupStep.MIC_PERMISSION
        else -> null
    }

    companion object {
        const val TOTAL_STEPS = 3
    }
}

package com.manglishvoice.ui.navigation

/**
 * Top-level tabs displayed in the bottom navigation bar.
 */
enum class MainTab {
    HOME,
    HISTORY,
    SETTINGS
}

/**
 * Ordered steps in the keyboard & permission onboarding flow.
 */
enum class SetupStep(val stepNumber: Int) {
    ENABLE_KEYBOARD(1),
    SELECT_KEYBOARD(2),
    MIC_PERMISSION(3);

    fun next(): SetupStep? = when (this) {
        ENABLE_KEYBOARD -> SELECT_KEYBOARD
        SELECT_KEYBOARD -> MIC_PERMISSION
        MIC_PERMISSION -> null
    }

    fun previous(): SetupStep? = when (this) {
        ENABLE_KEYBOARD -> null
        SELECT_KEYBOARD -> ENABLE_KEYBOARD
        MIC_PERMISSION -> SELECT_KEYBOARD
    }
}

/**
 * Navigation state across the companion app screens.
 */
sealed interface AppScreen {
    data class Tab(val tab: MainTab) : AppScreen
    data class Setup(val step: SetupStep) : AppScreen
}

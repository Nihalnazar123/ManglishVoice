package com.manglishvoice.keyboard

/**
 * Keyboard layer mode.
 */
enum class KeyboardMode {
    ALPHA,
    SYMBOLS
}

/**
 * Shift key behavior for the alpha layout.
 */
enum class ShiftState {
    OFF,
    ON,
    LOCKED
}

/**
 * Pure Kotlin state and layout model for the Manglish Voice QWERTY keyboard.
 */
data class KeyboardState(
    val mode: KeyboardMode = KeyboardMode.ALPHA,
    val shiftState: ShiftState = ShiftState.OFF
) {
    fun onShiftTapped(): KeyboardState {
        if (mode != KeyboardMode.ALPHA) return this
        val next = when (shiftState) {
            ShiftState.OFF -> ShiftState.ON
            ShiftState.ON -> ShiftState.LOCKED
            ShiftState.LOCKED -> ShiftState.OFF
        }
        return copy(shiftState = next)
    }

    fun onCharacterCommitted(): KeyboardState {
        return if (mode == KeyboardMode.ALPHA && shiftState == ShiftState.ON) {
            copy(shiftState = ShiftState.OFF)
        } else {
            this
        }
    }

    fun onToggleMode(): KeyboardState {
        return when (mode) {
            KeyboardMode.ALPHA -> copy(mode = KeyboardMode.SYMBOLS, shiftState = ShiftState.OFF)
            KeyboardMode.SYMBOLS -> copy(mode = KeyboardMode.ALPHA, shiftState = ShiftState.OFF)
        }
    }

    fun isUppercase(): Boolean = mode == KeyboardMode.ALPHA && shiftState != ShiftState.OFF

    fun resolveKeyText(baseKey: String): String {
        return if (isUppercase()) baseKey.uppercase() else baseKey
    }

    fun currentRows(): Triple<List<String>, List<String>, List<String>> = when (mode) {
        KeyboardMode.ALPHA -> Triple(
            KeyboardLayout.ALPHA_ROW_1,
            KeyboardLayout.ALPHA_ROW_2,
            KeyboardLayout.ALPHA_ROW_3
        )
        KeyboardMode.SYMBOLS -> Triple(
            KeyboardLayout.SYMBOLS_ROW_1,
            KeyboardLayout.SYMBOLS_ROW_2,
            KeyboardLayout.SYMBOLS_ROW_3
        )
    }
}

object KeyboardLayout {
    val ALPHA_ROW_1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val ALPHA_ROW_2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val ALPHA_ROW_3 = listOf("z", "x", "c", "v", "b", "n", "m")

    val SYMBOLS_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val SYMBOLS_ROW_2 = listOf("@", "#", "₹", "_", "&", "-", "+", "(", ")", "/")
    val SYMBOLS_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")
}

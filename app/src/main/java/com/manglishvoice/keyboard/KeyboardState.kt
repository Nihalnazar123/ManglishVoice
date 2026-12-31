package com.manglishvoice.keyboard

/**
 * Keyboard layer mode.
 */
enum class KeyboardMode {
    ALPHA,
    SYMBOLS,
    SYMBOLS_MORE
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
            KeyboardMode.SYMBOLS,
            KeyboardMode.SYMBOLS_MORE -> copy(mode = KeyboardMode.ALPHA, shiftState = ShiftState.OFF)
        }
    }

    fun onToggleMoreSymbols(): KeyboardState {
        return when (mode) {
            KeyboardMode.SYMBOLS -> copy(mode = KeyboardMode.SYMBOLS_MORE, shiftState = ShiftState.OFF)
            KeyboardMode.SYMBOLS_MORE -> copy(mode = KeyboardMode.SYMBOLS, shiftState = ShiftState.OFF)
            KeyboardMode.ALPHA -> this
        }
    }

    /**
     * Applies one-shot auto-capitalization without overriding an active Caps Lock.
     */
    fun applyAutoCap(shouldCapitalize: Boolean): KeyboardState {
        if (mode != KeyboardMode.ALPHA || shiftState == ShiftState.LOCKED) return this
        return copy(shiftState = if (shouldCapitalize) ShiftState.ON else ShiftState.OFF)
    }

    fun resetToAlpha(shouldCapitalize: Boolean = false): KeyboardState {
        return KeyboardState(
            mode = KeyboardMode.ALPHA,
            shiftState = if (shouldCapitalize) ShiftState.ON else ShiftState.OFF
        )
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
        KeyboardMode.SYMBOLS_MORE -> Triple(
            KeyboardLayout.SYMBOLS_MORE_ROW_1,
            KeyboardLayout.SYMBOLS_MORE_ROW_2,
            KeyboardLayout.SYMBOLS_MORE_ROW_3
        )
    }
}

/**
 * Pure Kotlin helper deciding when a double Spacebar tap should convert to `". "`.
 */
object DoubleSpacePeriodHelper {
    const val DOUBLE_SPACE_WINDOW_MS = 500L

    fun shouldConvert(
        enabled: Boolean,
        isSensitive: Boolean,
        nowMs: Long,
        lastSpaceMs: Long,
        textBeforeCursor: String?
    ): Boolean {
        if (!enabled || isSensitive) return false
        if (lastSpaceMs <= 0L || (nowMs - lastSpaceMs) > DOUBLE_SPACE_WINDOW_MS) return false
        val before = textBeforeCursor ?: return false
        if (before.length < 2 || !before.endsWith(" ")) return false
        val prev = before[before.length - 2]
        return prev.isLetterOrDigit() || prev == ')' || prev == '"' || prev == '\''
    }
}

object KeyboardLayout {
    val ALPHA_ROW_1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    val ALPHA_ROW_2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    val ALPHA_ROW_3 = listOf("z", "x", "c", "v", "b", "n", "m")

    val SYMBOLS_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val SYMBOLS_ROW_2 = listOf("@", "#", "$", "₹", "%", "&", "-", "+", "(", ")")
    val SYMBOLS_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

    val SYMBOLS_MORE_ROW_1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "∆")
    val SYMBOLS_MORE_ROW_2 = listOf("€", "£", "¥", "_", "^", "°", "=", "{", "}", "\\")
    val SYMBOLS_MORE_ROW_3 = listOf("/", "<", ">", "[", "]", "©", "®")
}

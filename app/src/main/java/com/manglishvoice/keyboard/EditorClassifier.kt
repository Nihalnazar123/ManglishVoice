package com.manglishvoice.keyboard

/**
 * Supported editor action behaviors for the keyboard Enter/action key.
 */
enum class EditorAction {
    NEWLINE,
    GO,
    SEARCH,
    SEND,
    NEXT,
    DONE,
    CUSTOM,
    NONE
}

/**
 * Automatic keyboard layout selected from Android [android.view.inputmethod.EditorInfo.inputType].
 */
enum class InputLayoutKind {
    TEXT,
    EMAIL,
    URL,
    NUMBER,
    DECIMAL,
    SIGNED_NUMBER,
    DECIMAL_SIGNED,
    PHONE,
    DATETIME,
    PASSWORD,
    PIN
}

/**
 * Pure Kotlin classifier for Android [android.view.inputmethod.EditorInfo] integer flags.
 * Uses raw framework bitmask constants so classification is directly unit-testable on the JVM.
 */
object EditorClassifier {
    // android.text.InputType constants
    const val TYPE_MASK_CLASS = 0x0000000f
    const val TYPE_MASK_VARIATION = 0x00000ff0
    const val TYPE_CLASS_TEXT = 0x00000001
    const val TYPE_CLASS_NUMBER = 0x00000002
    const val TYPE_CLASS_PHONE = 0x00000003
    const val TYPE_CLASS_DATETIME = 0x00000004
    const val TYPE_TEXT_FLAG_CAP_CHARACTERS = 0x00001000
    const val TYPE_TEXT_FLAG_CAP_WORDS = 0x00002000
    const val TYPE_TEXT_FLAG_CAP_SENTENCES = 0x00004000
    const val TYPE_TEXT_FLAG_MULTI_LINE = 0x00020000

    const val TYPE_NUMBER_FLAG_SIGNED = 0x00001000
    const val TYPE_NUMBER_FLAG_DECIMAL = 0x00002000

    const val TYPE_TEXT_VARIATION_URI = 0x00000010
    const val TYPE_TEXT_VARIATION_EMAIL_ADDRESS = 0x00000020
    const val TYPE_TEXT_VARIATION_PASSWORD = 0x00000080
    const val TYPE_TEXT_VARIATION_VISIBLE_PASSWORD = 0x00000090
    const val TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS = 0x000000d0
    const val TYPE_TEXT_VARIATION_WEB_PASSWORD = 0x000000e0
    const val TYPE_NUMBER_VARIATION_PASSWORD = 0x00000010

    // android.view.inputmethod.EditorInfo constants
    const val IME_MASK_ACTION = 0x000000ff
    const val IME_ACTION_UNSPECIFIED = 0x00000000
    const val IME_ACTION_NONE = 0x00000001
    const val IME_ACTION_GO = 0x00000002
    const val IME_ACTION_SEARCH = 0x00000003
    const val IME_ACTION_SEND = 0x00000004
    const val IME_ACTION_NEXT = 0x00000005
    const val IME_ACTION_DONE = 0x00000006
    const val IME_FLAG_NO_ENTER_ACTION = 0x40000000

    /**
     * Returns true for password or PIN fields where voice capture must not be offered.
     */
    fun isSensitiveInput(inputType: Int): Boolean {
        val inputClass = inputType and TYPE_MASK_CLASS
        val variation = inputType and TYPE_MASK_VARIATION
        return when (inputClass) {
            TYPE_CLASS_TEXT -> variation == TYPE_TEXT_VARIATION_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_WEB_PASSWORD
            TYPE_CLASS_NUMBER -> variation == TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    /**
     * Selects the appropriate keyboard layout automatically from `EditorInfo.inputType`.
     */
    fun resolveLayoutKind(inputType: Int): InputLayoutKind {
        val inputClass = inputType and TYPE_MASK_CLASS
        val variation = inputType and TYPE_MASK_VARIATION
        return when (inputClass) {
            TYPE_CLASS_NUMBER -> when {
                variation == TYPE_NUMBER_VARIATION_PASSWORD -> InputLayoutKind.PIN
                (inputType and TYPE_NUMBER_FLAG_DECIMAL) != 0 &&
                    (inputType and TYPE_NUMBER_FLAG_SIGNED) != 0 -> InputLayoutKind.DECIMAL_SIGNED
                (inputType and TYPE_NUMBER_FLAG_DECIMAL) != 0 -> InputLayoutKind.DECIMAL
                (inputType and TYPE_NUMBER_FLAG_SIGNED) != 0 -> InputLayoutKind.SIGNED_NUMBER
                else -> InputLayoutKind.NUMBER
            }
            TYPE_CLASS_PHONE -> InputLayoutKind.PHONE
            TYPE_CLASS_DATETIME -> InputLayoutKind.DATETIME
            TYPE_CLASS_TEXT -> when (variation) {
                TYPE_TEXT_VARIATION_PASSWORD,
                TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
                TYPE_TEXT_VARIATION_WEB_PASSWORD -> InputLayoutKind.PASSWORD
                TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> InputLayoutKind.EMAIL
                TYPE_TEXT_VARIATION_URI -> InputLayoutKind.URL
                else -> InputLayoutKind.TEXT
            }
            else -> InputLayoutKind.TEXT
        }
    }

    /**
     * Prevents inserting a second decimal point inside the current numeric token (e.g., `250.50`).
     */
    fun canInsertDecimalSeparator(textBeforeCursor: String?): Boolean {
        val before = textBeforeCursor.orEmpty()
        val currentToken = before.takeLastWhile { !it.isWhitespace() }
        return !currentToken.contains('.')
    }

    /**
     * Returns true when the editor allows multiple lines of text.
     */
    fun isMultiLine(inputType: Int): Boolean {
        return (inputType and TYPE_MASK_CLASS) == TYPE_CLASS_TEXT &&
            (inputType and TYPE_TEXT_FLAG_MULTI_LINE) != 0
    }

    /**
     * Returns true when the active editor requests automatic capitalization at the current cursor.
     * Always returns false for sensitive/password fields.
     */
    fun shouldAutoCapitalize(inputType: Int, textBeforeCursor: String?): Boolean {
        if (isSensitiveInput(inputType)) return false
        if ((inputType and TYPE_MASK_CLASS) != TYPE_CLASS_TEXT) return false
        if ((inputType and TYPE_TEXT_FLAG_CAP_CHARACTERS) != 0) return true

        val before = textBeforeCursor.orEmpty()
        if ((inputType and TYPE_TEXT_FLAG_CAP_WORDS) != 0) {
            return before.isEmpty() || before.last().isWhitespace()
        }
        if ((inputType and TYPE_TEXT_FLAG_CAP_SENTENCES) != 0) {
            val trimmed = before.trimEnd()
            if (trimmed.isEmpty()) return true
            val last = trimmed.last()
            return (last == '.' || last == '!' || last == '?' || before.endsWith('\n')) &&
                before.last().isWhitespace()
        }
        return false
    }

    /**
     * Determines what the keyboard Enter/action key should perform for the active editor.
     */
    fun resolveAction(inputType: Int, imeOptions: Int, actionId: Int = 0): EditorAction {
        val multiLine = isMultiLine(inputType)
        val noEnterAction = (imeOptions and IME_FLAG_NO_ENTER_ACTION) != 0

        if (multiLine && noEnterAction) {
            return EditorAction.NEWLINE
        }

        if (actionId != 0) {
            return EditorAction.CUSTOM
        }

        val action = imeOptions and IME_MASK_ACTION
        return when (action) {
            IME_ACTION_GO -> EditorAction.GO
            IME_ACTION_SEARCH -> EditorAction.SEARCH
            IME_ACTION_SEND -> EditorAction.SEND
            IME_ACTION_NEXT -> EditorAction.NEXT
            IME_ACTION_DONE -> EditorAction.DONE
            IME_ACTION_NONE, IME_ACTION_UNSPECIFIED -> if (multiLine) EditorAction.NEWLINE else EditorAction.NONE
            else -> if (multiLine) EditorAction.NEWLINE else EditorAction.NONE
        }
    }
}

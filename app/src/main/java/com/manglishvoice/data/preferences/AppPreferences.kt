package com.manglishvoice.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.manglishvoice.speech.RecognitionMode

/**
 * User-selectable vertical size preset for the keyboard keys.
 */
enum class KeyboardHeight(val keyRowDp: Int) {
    COMPACT(42),
    STANDARD(48),
    TALL(56)
}

/**
 * Lightweight persistent preferences shared between the companion app ([com.manglishvoice.MainActivity])
 * and the system keyboard service ([com.manglishvoice.keyboard.ManglishInputMethod]).
 */
class AppPreferences(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun isAutoCorrectionEnabled(): Boolean =
        prefs.getBoolean(KEY_AUTO_CORRECTION, false)

    fun setAutoCorrectionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CORRECTION, enabled).apply()
    }

    fun getRecognitionMode(): RecognitionMode {
        val stored = prefs.getString(KEY_RECOGNITION_MODE, RecognitionMode.AUTO.name)
        return RecognitionMode.entries.firstOrNull { it.name == stored } ?: RecognitionMode.AUTO
    }

    fun setRecognitionMode(mode: RecognitionMode) {
        prefs.edit().putString(KEY_RECOGNITION_MODE, mode.name).apply()
    }

    fun isHistoryEnabled(): Boolean =
        prefs.getBoolean(KEY_HISTORY_ENABLED, true)

    fun setHistoryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HISTORY_ENABLED, enabled).apply()
    }

    fun isSuggestionsEnabled(): Boolean =
        prefs.getBoolean(KEY_SUGGESTIONS_ENABLED, true)

    fun setSuggestionsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SUGGESTIONS_ENABLED, enabled).apply()
    }

    fun isDoubleSpacePeriodEnabled(): Boolean =
        prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true)

    fun setDoubleSpacePeriodEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD, enabled).apply()
    }

    fun isHapticFeedbackEnabled(): Boolean =
        prefs.getBoolean(KEY_HAPTIC_FEEDBACK, true)

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC_FEEDBACK, enabled).apply()
    }

    fun isKeypressSoundEnabled(): Boolean =
        prefs.getBoolean(KEY_KEYPRESS_SOUND, false)

    fun setKeypressSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_KEYPRESS_SOUND, enabled).apply()
    }

    fun getRecentEmojis(): List<String> {
        val raw = prefs.getString(KEY_RECENT_EMOJIS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(LIST_SEPARATOR).filter { it.isNotEmpty() }
    }

    fun recordRecentEmoji(emoji: String, maxCount: Int = MAX_RECENT_EMOJIS) {
        if (emoji.isBlank()) return
        val updated = (listOf(emoji) + getRecentEmojis().filter { it != emoji }).take(maxCount)
        prefs.edit().putString(KEY_RECENT_EMOJIS, updated.joinToString(LIST_SEPARATOR)).apply()
    }

    fun getPersonalDictionary(): Set<String> {
        return prefs.getStringSet(KEY_PERSONAL_DICTIONARY, emptySet())
            ?.toSortedSet(String.CASE_INSENSITIVE_ORDER)
            ?: emptySet()
    }

    fun addPersonalWord(word: String): Boolean {
        val trimmed = word.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_PERSONAL_WORD_LEN) return false
        val current = getPersonalDictionary().toMutableSet()
        if (current.any { it.equals(trimmed, ignoreCase = true) }) return false
        current.add(trimmed)
        prefs.edit().putStringSet(KEY_PERSONAL_DICTIONARY, current).apply()
        return true
    }

    fun removePersonalWord(word: String) {
        val current = getPersonalDictionary().toMutableSet()
        current.removeAll { it.equals(word.trim(), ignoreCase = true) }
        prefs.edit().putStringSet(KEY_PERSONAL_DICTIONARY, current).apply()
    }

    fun isNumberRowEnabled(): Boolean =
        prefs.getBoolean(KEY_NUMBER_ROW, false)

    fun setNumberRowEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NUMBER_ROW, enabled).apply()
    }

    fun getKeyboardHeight(): KeyboardHeight {
        val stored = prefs.getString(KEY_KEYBOARD_HEIGHT, KeyboardHeight.STANDARD.name)
        return KeyboardHeight.entries.firstOrNull { it.name == stored } ?: KeyboardHeight.STANDARD
    }

    fun setKeyboardHeight(height: KeyboardHeight) {
        prefs.edit().putString(KEY_KEYBOARD_HEIGHT, height.name).apply()
    }

    /**
     * Records a user-selected word locally to boost frequently used suggestions.
     * Never call for password or sensitive fields.
     */
    fun recordWordSelection(word: String) {
        val clean = word.trim().lowercase()
        if (clean.length < 2 || clean.length > MAX_PERSONAL_WORD_LEN) return
        val counts = getWordUsageCounts().toMutableMap()
        counts[clean] = (counts[clean] ?: 0) + 1
        val serialized = counts.entries
            .sortedByDescending { it.value }
            .take(MAX_TRACKED_WORDS)
            .joinToString(LIST_SEPARATOR) { "${it.key}:${it.value}" }
        prefs.edit().putString(KEY_WORD_USAGE_COUNTS, serialized).apply()
    }

    fun getWordUsageCounts(): Map<String, Int> {
        val raw = prefs.getString(KEY_WORD_USAGE_COUNTS, "").orEmpty()
        if (raw.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, Int>()
        for (entry in raw.split(LIST_SEPARATOR)) {
            val sep = entry.indexOf(':')
            if (sep <= 0) continue
            val word = entry.substring(0, sep)
            val count = entry.substring(sep + 1).toIntOrNull() ?: continue
            if (count > 0) map[word] = count
        }
        return map
    }

    companion object {
        private const val PREFS_NAME = "manglish_voice_prefs"
        private const val KEY_AUTO_CORRECTION = "auto_correction_enabled"
        private const val KEY_RECOGNITION_MODE = "recognition_mode"
        private const val KEY_HISTORY_ENABLED = "history_enabled"
        private const val KEY_SUGGESTIONS_ENABLED = "suggestions_enabled"
        private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period_enabled"
        private const val KEY_HAPTIC_FEEDBACK = "haptic_feedback_enabled"
        private const val KEY_KEYPRESS_SOUND = "keypress_sound_enabled"
        private const val KEY_NUMBER_ROW = "number_row_enabled"
        private const val KEY_KEYBOARD_HEIGHT = "keyboard_height"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
        private const val KEY_PERSONAL_DICTIONARY = "personal_dictionary"
        private const val KEY_WORD_USAGE_COUNTS = "word_usage_counts"
        private const val LIST_SEPARATOR = "\u001F"
        private const val MAX_RECENT_EMOJIS = 24
        private const val MAX_PERSONAL_WORD_LEN = 40
        private const val MAX_TRACKED_WORDS = 200
    }
}

package com.manglishvoice.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.manglishvoice.speech.RecognitionMode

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

    companion object {
        private const val PREFS_NAME = "manglish_voice_prefs"
        private const val KEY_AUTO_CORRECTION = "auto_correction_enabled"
        private const val KEY_RECOGNITION_MODE = "recognition_mode"
        private const val KEY_HISTORY_ENABLED = "history_enabled"
        private const val KEY_SUGGESTIONS_ENABLED = "suggestions_enabled"
        private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period_enabled"
    }
}

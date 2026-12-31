package com.manglishvoice.speech

import kotlin.math.sqrt

/**
 * Pure Kotlin helper converting raw microphone RMS values into a normalized `[0f, 1f]` audio
 * level suitable for driving the live voice waveform visualizer.
 */
object AudioLevelNormalizer {
    private const val PCM16_NORM = 1.0 / 32768.0
    private const val PCM_SPEECH_FLOOR = 0.012
    private const val PCM_SPEECH_CEIL = 0.22

    private const val RMS_DB_MIN = -2.0f
    private const val RMS_DB_MAX = 10.0f

    fun fromPcm16(samples: ShortArray, count: Int): Float {
        val safeCount = minOf(count, samples.size)
        if (safeCount <= 0) return 0f
        var sumSq = 0.0
        for (i in 0 until safeCount) {
            val v = samples[i] * PCM16_NORM
            sumSq += v * v
        }
        val rms = sqrt(sumSq / safeCount)
        if (!rms.isFinite()) return 0f
        val normalized = (rms - PCM_SPEECH_FLOOR) / (PCM_SPEECH_CEIL - PCM_SPEECH_FLOOR)
        return normalized.toFloat().coerceIn(0f, 1f)
    }

    fun fromRmsDb(rmsdB: Float): Float {
        if (!rmsdB.isFinite()) return 0f
        return ((rmsdB - RMS_DB_MIN) / (RMS_DB_MAX - RMS_DB_MIN)).coerceIn(0f, 1f)
    }
}

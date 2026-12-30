package com.manglishvoice.speech

/**
 * Pure Kotlin helpers for preparing 16 kHz mono audio and language codes for TinyASR.
 */
object PcmConverter {
    const val TARGET_SAMPLE_RATE_HZ = 16_000
    const val CHUNK_SAMPLES = 1_600 // 100 ms at 16 kHz

    private const val PCM16_SCALE = 1f / 32768f

    /**
     * Converts [count] signed 16-bit PCM samples from [input] into normalized floats in `[-1, 1]`
     * written into [output]. Returns the number of samples written.
     */
    fun pcm16ToFloat(input: ShortArray, count: Int, output: FloatArray): Int {
        val safeCount = minOf(count, input.size, output.size).coerceAtLeast(0)
        for (i in 0 until safeCount) {
            val sample = input[i] * PCM16_SCALE
            output[i] = sample.coerceIn(-1f, 1f)
        }
        return safeCount
    }

    /**
     * Normalizes a BCP-47 locale tag (e.g., `"ml-IN"`, `"ML_in"`) to the single base language
     * code expected by TinyASR (e.g., `"ml"`).
     */
    fun normalizeLanguageCode(locale: String?): String {
        if (locale.isNullOrBlank()) return "ml"
        val primary = locale
            .trim()
            .substringBefore('-')
            .substringBefore('_')
            .lowercase()
        return primary.ifEmpty { "ml" }
    }
}

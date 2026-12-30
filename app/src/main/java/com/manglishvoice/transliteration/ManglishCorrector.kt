package com.manglishvoice.transliteration

/**
 * Result of applying optional Manglish correction.
 *
 * Keeps [rawText] and [finalText] distinct so original transliteration is never lost.
 */
data class CorrectionResult(
    val rawText: String,
    val finalText: String,
    val wasCorrected: Boolean,
    val usedFallback: Boolean = false
)

/**
 * Provider-neutral contract for optional, conservative Manglish post-processing.
 *
 * Implementations must:
 * - Never translate Malayalam into English.
 * - Preserve names, dialect variations, numbers, emoji, and mixed English.
 * - Fail open to the raw transliteration on uncertainty or error.
 */
fun interface ManglishCorrector {
    fun correct(rawManglish: String): CorrectionResult
}

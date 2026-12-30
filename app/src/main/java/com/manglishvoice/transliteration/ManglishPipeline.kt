package com.manglishvoice.transliteration

/**
 * Output of the Manglish conversion pipeline.
 *
 * Keeps intermediate Malayalam text, raw transliteration, and final (optionally corrected)
 * Manglish distinct so nothing is silently lost.
 */
data class PipelineResult(
    val malayalamText: String,
    val rawManglishText: String,
    val manglishText: String,
    val correctionApplied: Boolean = false,
    val usedCorrectionFallback: Boolean = false
)

/**
 * Orchestrates Malayalam-script text conversion into Manglish ready for direct editor insertion.
 *
 * Optional correction is strictly opt-in via [isCorrectionEnabledProvider] and fails open to
 * the raw transliteration on any error or unsafe output.
 */
class ManglishPipeline(
    private val transliterator: Transliterator = MalayalamTransliterator(),
    private val corrector: ManglishCorrector? = ConservativeManglishCorrector(),
    private val isCorrectionEnabledProvider: () -> Boolean = { false }
) {
    /**
     * Converts [malayalamText] into a [PipelineResult], or returns `null` when blank.
     */
    fun process(malayalamText: String): PipelineResult? {
        val cleaned = malayalamText.trim()
        if (cleaned.isEmpty()) return null
        val rawManglish = transliterator.transliterate(cleaned)
        if (rawManglish.isBlank()) return null

        val activeCorrector = corrector
        if (activeCorrector == null || !isCorrectionEnabledProvider()) {
            return PipelineResult(
                malayalamText = cleaned,
                rawManglishText = rawManglish,
                manglishText = rawManglish
            )
        }

        val correctionResult = runCatching {
            activeCorrector.correct(rawManglish)
        }.getOrElse {
            CorrectionResult(
                rawText = rawManglish,
                finalText = rawManglish,
                wasCorrected = false,
                usedFallback = true
            )
        }

        val safeFinal = correctionResult.finalText.takeIf { it.isNotBlank() } ?: rawManglish
        return PipelineResult(
            malayalamText = cleaned,
            rawManglishText = rawManglish,
            manglishText = safeFinal,
            correctionApplied = correctionResult.wasCorrected && safeFinal != rawManglish,
            usedCorrectionFallback = correctionResult.usedFallback || safeFinal.isBlank()
        )
    }

    /**
     * Prepends a single space when inserting immediately after non-whitespace text so consecutive
     * typed or spoken phrases stay separated naturally.
     */
    fun formatForInsertion(manglish: String, charBeforeCursor: Char?): String {
        if (manglish.isEmpty()) return manglish
        return if (charBeforeCursor != null && !charBeforeCursor.isWhitespace()) {
            " $manglish"
        } else {
            manglish
        }
    }
}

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
    private val isCorrectionEnabledProvider: () -> Boolean = { false },
    private val codeSwitchRestorer: (String) -> String = EnglishCodeSwitchRestorer::restore
) {
    /**
     * Converts [malayalamText] into a [PipelineResult], or returns `null` when blank.
     *
     * Preserves code-switched English words (including words rendered phonetically in Malayalam
     * script by `ml-IN` speech recognizers) without translating genuine Malayalam words.
     */
    fun process(malayalamText: String): PipelineResult? {
        val cleaned = malayalamText.trim()
        if (cleaned.isEmpty()) return null
        val rawManglish = transliterator.transliterate(cleaned)
        if (rawManglish.isBlank()) return null
        val restored = codeSwitchRestorer(rawManglish)

        val activeCorrector = corrector
        if (activeCorrector == null || !isCorrectionEnabledProvider()) {
            return PipelineResult(
                malayalamText = cleaned,
                rawManglishText = rawManglish,
                manglishText = restored
            )
        }

        val correctionResult = runCatching {
            activeCorrector.correct(restored)
        }.getOrElse {
            CorrectionResult(
                rawText = restored,
                finalText = restored,
                wasCorrected = false,
                usedFallback = true
            )
        }

        val safeFinal = correctionResult.finalText.takeIf { it.isNotBlank() } ?: restored
        return PipelineResult(
            malayalamText = cleaned,
            rawManglishText = rawManglish,
            manglishText = safeFinal,
            correctionApplied = correctionResult.wasCorrected && safeFinal != restored,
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

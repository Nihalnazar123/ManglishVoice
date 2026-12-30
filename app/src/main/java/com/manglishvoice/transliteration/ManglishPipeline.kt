package com.manglishvoice.transliteration

/**
 * Output of the deterministic Manglish conversion pipeline.
 *
 * Keeps the intermediate Malayalam transcript distinct from the Romanized Manglish output
 * (and ready for Phase 8 optional correction).
 */
data class PipelineResult(
    val malayalamText: String,
    val manglishText: String
)

/**
 * Orchestrates Malayalam-script text conversion into Manglish ready for direct editor insertion.
 *
 * Never translates to English, never logs user text, and never throws on empty/blank input.
 */
class ManglishPipeline(
    private val transliterator: Transliterator = MalayalamTransliterator()
) {
    /**
     * Converts [malayalamText] into a [PipelineResult], or returns `null` when blank.
     */
    fun process(malayalamText: String): PipelineResult? {
        val cleaned = malayalamText.trim()
        if (cleaned.isEmpty()) return null
        val manglish = transliterator.transliterate(cleaned)
        if (manglish.isBlank()) return null
        return PipelineResult(
            malayalamText = cleaned,
            manglishText = manglish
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

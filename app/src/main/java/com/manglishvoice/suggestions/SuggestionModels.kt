package com.manglishvoice.suggestions

/**
 * Language classification metadata for a candidate inside the unified suggestion strip.
 * Used internally for balanced ranking and optional compact accessibility/label hints.
 */
enum class SuggestionLanguage {
    ENGLISH,
    MANGLISH,
    UNKNOWN
}

/**
 * Origin of a suggestion candidate.
 */
enum class SuggestionSource {
    EXACT,
    COMPLETION,
    VARIANT,
    NEXT_WORD
}

/**
 * Single suggestion candidate displayed in the unified English + Manglish suggestion strip.
 */
data class SuggestionCandidate(
    val text: String,
    val language: SuggestionLanguage,
    val source: SuggestionSource,
    val score: Int
)

/**
 * Pure Kotlin contract for bilingual suggestion generation.
 */
fun interface SuggestionProvider {
    fun suggest(
        currentWord: String,
        previousWord: String?,
        maxResults: Int
    ): List<SuggestionCandidate>

    companion object {
        const val DEFAULT_MAX_RESULTS = 6
    }
}

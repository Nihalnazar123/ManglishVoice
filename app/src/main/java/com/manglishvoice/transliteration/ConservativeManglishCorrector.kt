package com.manglishvoice.transliteration

/**
 * Offline, deterministic, conservative rule-based Manglish corrector.
 *
 * Applies only minimal spacing/punctuation cleanup and high-confidence loanword/spelling
 * normalizations. Ambiguous words (e.g., potential proper names like "Basil") are intentionally
 * left untouched.
 */
class ConservativeManglishCorrector : ManglishCorrector {

    override fun correct(rawManglish: String): CorrectionResult {
        if (rawManglish.isBlank()) {
            return CorrectionResult(
                rawText = rawManglish,
                finalText = rawManglish,
                wasCorrected = false
            )
        }

        val normalizedSpacing = MULTI_SPACE_REGEX.replace(rawManglish.trim(), " ")
        val normalizedPunctuation = SPACE_BEFORE_PUNCT_REGEX.replace(normalizedSpacing, "$1")

        val corrected = TOKEN_REGEX.replace(normalizedPunctuation) { match ->
            val token = match.value
            val replacement = SAFE_SPELLING_MAP[token.lowercase()] ?: return@replace token
            matchLeadingCase(token, replacement)
        }

        if (!isSafeCandidate(rawManglish, corrected)) {
            return CorrectionResult(
                rawText = rawManglish,
                finalText = rawManglish,
                wasCorrected = false,
                usedFallback = true
            )
        }

        return CorrectionResult(
            rawText = rawManglish,
            finalText = corrected,
            wasCorrected = corrected != rawManglish
        )
    }

    private fun matchLeadingCase(original: String, replacement: String): String {
        return if (original.firstOrNull()?.isUpperCase() == true) {
            replacement.replaceFirstChar { it.uppercaseChar() }
        } else {
            replacement
        }
    }

    private fun isSafeCandidate(raw: String, candidate: String): Boolean {
        if (candidate.isBlank()) return false
        val rawLen = raw.trim().length
        if (rawLen == 0) return false
        val ratio = candidate.length.toDouble() / rawLen.toDouble()
        return ratio in MIN_LENGTH_RATIO..MAX_LENGTH_RATIO
    }

    companion object {
        private val MULTI_SPACE_REGEX = Regex("\\s{2,}")
        private val SPACE_BEFORE_PUNCT_REGEX = Regex("\\s+([,.?!;:])")
        private val TOKEN_REGEX = Regex("[A-Za-z]+(?:-[A-Za-z]+)*")
        private const val MIN_LENGTH_RATIO = 0.5
        private const val MAX_LENGTH_RATIO = 1.6

        /**
         * High-confidence whole-token phonetic-to-Manglish spellings.
         * Ambiguous words are excluded to avoid altering names or meaning.
         */
        private val SAFE_SPELLING_MAP: Map<String, String> = mapOf(
            "njaan" to "njan",
            "oopheesil" to "office-il",
            "oophees" to "office",
            "hoospittalil" to "hospital-il",
            "hoospittal" to "hospital",
            "skoolil" to "school-il",
            "skool" to "school",
            "meettingil" to "meeting-il",
            "meetting" to "meeting",
            "phoonil" to "phone-il",
            "phoon" to "phone"
        )
    }
}

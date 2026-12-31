package com.manglishvoice.suggestions

/**
 * Fast, offline, deterministic bilingual English + Manglish suggestion engine.
 *
 * Returns a single deduplicated, balanced list combining relevant English and Manglish candidates
 * without fabricating entries for a language that has no confident match.
 */
class BilingualSuggestionEngine(
    private val englishWords: List<String> = BilingualDictionary.ENGLISH_WORDS,
    private val manglishWords: List<String> = BilingualDictionary.MANGLISH_WORDS,
    private val variantGroups: List<List<String>> = BilingualDictionary.MANGLISH_VARIANT_GROUPS,
    private val nextWordBigrams: Map<String, List<Pair<String, SuggestionLanguage>>> =
        BilingualDictionary.NEXT_WORD_BIGRAMS,
    private val personalWordsProvider: () -> Set<String> = { emptySet() }
) : SuggestionProvider {

    private val variantLookup: Map<String, List<String>> = buildVariantLookup(variantGroups)

    override fun suggest(
        currentWord: String,
        previousWord: String?,
        maxResults: Int
    ): List<SuggestionCandidate> {
        if (maxResults <= 0) return emptyList()

        val cleanedWord = currentWord.trim()
        if (cleanedWord.isEmpty()) {
            return suggestNextWords(previousWord, maxResults)
        }

        // Do not generate noisy suggestions for pure digits or symbols.
        if (cleanedWord.none { it.isLetter() }) {
            return emptyList()
        }

        val lower = cleanedWord.lowercase()
        val keepLeadingUpper = cleanedWord.firstOrNull()?.isUpperCase() == true

        val manglishMatches = collectMatches(
            query = lower,
            vocabulary = manglishWords,
            language = SuggestionLanguage.MANGLISH,
            keepLeadingUpper = keepLeadingUpper
        )

        val englishMatches = collectMatches(
            query = lower,
            vocabulary = englishWords,
            language = SuggestionLanguage.ENGLISH,
            keepLeadingUpper = keepLeadingUpper
        )

        // Include explicit spelling variants (e.g., "njan" -> "njaan", "oopheesil" -> "office-il").
        val variantMatches = variantLookup[lower]
            .orEmpty()
            .filter { it.lowercase() != lower }
            .mapIndexed { idx, variant ->
                SuggestionCandidate(
                    text = applyCase(variant, keepLeadingUpper),
                    language = SuggestionLanguage.MANGLISH,
                    source = SuggestionSource.VARIANT,
                    score = 92 - idx
                )
            }

        val personalMatches = personalWordsProvider()
            .filter { it.lowercase().startsWith(lower) }
            .sortedBy { it.length }
            .map { word ->
                SuggestionCandidate(
                    text = applyCase(word, keepLeadingUpper),
                    language = SuggestionLanguage.UNKNOWN,
                    source = SuggestionSource.EXACT,
                    score = if (word.lowercase() == lower) 105 else 95
                )
            }

        val combined = interleaveBalanced(
            manglish = (personalMatches + variantMatches + manglishMatches).dedupeByLower(),
            english = englishMatches.dedupeByLower(),
            maxResults = maxResults
        )

        return combined
    }

    private fun suggestNextWords(
        previousWord: String?,
        maxResults: Int
    ): List<SuggestionCandidate> {
        val prev = previousWord?.trim()?.lowercase()?.trim { !it.isLetterOrDigit() && it != '-' }
            ?: return emptyList()
        if (prev.isEmpty()) return emptyList()

        val hits = nextWordBigrams[prev] ?: return emptyList()
        return hits
            .distinctBy { it.first.lowercase() }
            .take(maxResults)
            .mapIndexed { idx, (word, lang) ->
                SuggestionCandidate(
                    text = word,
                    language = lang,
                    source = SuggestionSource.NEXT_WORD,
                    score = 80 - idx
                )
            }
    }

    private fun collectMatches(
        query: String,
        vocabulary: List<String>,
        language: SuggestionLanguage,
        keepLeadingUpper: Boolean
    ): List<SuggestionCandidate> {
        val exact = mutableListOf<SuggestionCandidate>()
        val prefix = mutableListOf<SuggestionCandidate>()

        for (word in vocabulary) {
            val lowerWord = word.lowercase()
            when {
                lowerWord == query -> exact.add(
                    SuggestionCandidate(
                        text = applyCase(word, keepLeadingUpper),
                        language = language,
                        source = SuggestionSource.EXACT,
                        score = 100
                    )
                )
                lowerWord.startsWith(query) -> {
                    // Prefer shorter, closer completions.
                    val score = (85 - (lowerWord.length - query.length)).coerceAtLeast(10)
                    prefix.add(
                        SuggestionCandidate(
                            text = applyCase(word, keepLeadingUpper),
                            language = language,
                            source = SuggestionSource.COMPLETION,
                            score = score
                        )
                    )
                }
            }
        }

        prefix.sortWith(compareByDescending<SuggestionCandidate> { it.score }.thenBy { it.text })
        return exact + prefix
    }

    private fun interleaveBalanced(
        manglish: List<SuggestionCandidate>,
        english: List<SuggestionCandidate>,
        maxResults: Int
    ): List<SuggestionCandidate> {
        val result = mutableListOf<SuggestionCandidate>()
        val seen = mutableSetOf<String>()

        var mIdx = 0
        var eIdx = 0
        var preferManglish = shouldLeadWithManglish(manglish, english)

        while (result.size < maxResults && (mIdx < manglish.size || eIdx < english.size)) {
            val next = if (preferManglish) {
                if (mIdx < manglish.size) manglish[mIdx++] else english[eIdx++]
            } else {
                if (eIdx < english.size) english[eIdx++] else manglish[mIdx++]
            }
            if (seen.add(next.text.lowercase())) {
                result.add(next)
            }
            preferManglish = !preferManglish
        }

        return result
    }

    private fun shouldLeadWithManglish(
        manglish: List<SuggestionCandidate>,
        english: List<SuggestionCandidate>
    ): Boolean {
        val topM = manglish.firstOrNull()?.score ?: -1
        val topE = english.firstOrNull()?.score ?: -1
        return topM >= topE
    }

    private fun List<SuggestionCandidate>.dedupeByLower(): List<SuggestionCandidate> {
        val seen = mutableSetOf<String>()
        return filter { seen.add(it.text.lowercase()) }
    }

    private fun applyCase(word: String, keepLeadingUpper: Boolean): String {
        return if (keepLeadingUpper) {
            word.replaceFirstChar { it.uppercaseChar() }
        } else {
            word
        }
    }

    private fun buildVariantLookup(groups: List<List<String>>): Map<String, List<String>> {
        val map = mutableMapOf<String, List<String>>()
        for (group in groups) {
            for (term in group) {
                map[term.lowercase()] = group
            }
        }
        return map
    }
}

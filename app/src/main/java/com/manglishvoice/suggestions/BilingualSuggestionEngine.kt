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
    private val nextWordTrigrams: Map<String, List<Pair<String, SuggestionLanguage>>> =
        BilingualDictionary.NEXT_WORD_TRIGRAMS,
    private val personalWordsProvider: () -> Set<String> = { emptySet() },
    private val usageCountsProvider: () -> Map<String, Int> = { emptyMap() },
    private val englishIndexProvider: () -> EnglishDictionaryIndex? = { null }
) : SuggestionProvider {

    private val variantLookup: Map<String, List<String>> = buildVariantLookup(variantGroups)

    override fun suggest(
        currentWord: String,
        previousWord: String?,
        maxResults: Int
    ): List<SuggestionCandidate> {
        return suggestWithContext(
            currentWord = currentWord,
            previousWord = previousWord,
            earlierWord = null,
            maxResults = maxResults
        )
    }

    fun suggestWithContext(
        currentWord: String,
        previousWord: String?,
        earlierWord: String? = null,
        maxResults: Int
    ): List<SuggestionCandidate> {
        if (maxResults <= 0) return emptyList()

        val cleanedWord = currentWord.trim()
        if (cleanedWord.isEmpty()) {
            return suggestNextWords(previousWord, earlierWord, maxResults)
        }

        // Do not generate noisy suggestions for pure digits or symbols.
        if (cleanedWord.none { it.isLetter() }) {
            return emptyList()
        }

        val lower = cleanedWord.lowercase()
        val keepLeadingUpper = cleanedWord.firstOrNull()?.isUpperCase() == true
        val usageCounts = usageCountsProvider()

        val manglishMatches = collectMatches(
            query = lower,
            vocabulary = manglishWords,
            language = SuggestionLanguage.MANGLISH,
            keepLeadingUpper = keepLeadingUpper,
            usageCounts = usageCounts
        )

        val englishIndex = englishIndexProvider()
        val englishMatches = if (englishIndex != null) {
            collectFromIndex(lower, englishIndex, keepLeadingUpper, usageCounts, maxResults)
        } else {
            collectMatches(
                query = lower,
                vocabulary = englishWords,
                language = SuggestionLanguage.ENGLISH,
                keepLeadingUpper = keepLeadingUpper,
                usageCounts = usageCounts
            )
        }

        // Include explicit spelling variants (e.g., "njan" -> "njaan", "oopheesil" -> "office-il").
        val variantMatches = variantLookup[lower]
            .orEmpty()
            .filter { it.lowercase() != lower }
            .mapIndexed { idx, variant ->
                SuggestionCandidate(
                    text = applyCase(variant, keepLeadingUpper),
                    language = SuggestionLanguage.MANGLISH,
                    source = SuggestionSource.VARIANT,
                    score = 92 - idx + usageBoost(variant.lowercase(), usageCounts)
                )
            }

        val personalMatches = personalWordsProvider()
            .filter { it.lowercase().startsWith(lower) }
            .sortedWith(
                compareByDescending<String> { it.equals(lower, ignoreCase = true) }
                    .thenByDescending { usageCounts[it.lowercase()] ?: 0 }
                    .thenBy { it.length }
            )
            .map { word ->
                SuggestionCandidate(
                    text = applyCase(word, keepLeadingUpper),
                    language = SuggestionLanguage.UNKNOWN,
                    source = SuggestionSource.EXACT,
                    score = (if (word.lowercase() == lower) 110 else 96) +
                        usageBoost(word.lowercase(), usageCounts)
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
        earlierWord: String?,
        maxResults: Int
    ): List<SuggestionCandidate> {
        val prev = previousWord?.trim()?.lowercase()?.trim { !it.isLetterOrDigit() && it != '-' }
            ?: return emptyList()
        if (prev.isEmpty()) return emptyList()

        val earlier = earlierWord?.trim()?.lowercase()?.trim { !it.isLetterOrDigit() && it != '-' }
        val trigramHits = if (!earlier.isNullOrEmpty()) {
            nextWordTrigrams["$earlier $prev"]
        } else {
            null
        }
        val hits = trigramHits ?: nextWordBigrams[prev] ?: return emptyList()
        val usageCounts = usageCountsProvider()
        return hits
            .distinctBy { it.first.lowercase() }
            .sortedByDescending { usageCounts[it.first.lowercase()] ?: 0 }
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

    private fun collectFromIndex(
        query: String,
        index: EnglishDictionaryIndex,
        keepLeadingUpper: Boolean,
        usageCounts: Map<String, Int>,
        maxResults: Int
    ): List<SuggestionCandidate> {
        val prefixHits = index.lookupPrefix(query, maxResults * 2)
        val out = ArrayList<SuggestionCandidate>(prefixHits.size + 4)

        for ((word, rank) in prefixHits) {
            val isPriority = rank < EnglishDictionaryIndex.PRIORITY_TIER_END
            val freqBonus = when {
                rank < 300 -> 28
                rank < EnglishDictionaryIndex.PRIORITY_TIER_END -> 24
                rank < 5_000 -> 6
                rank < 15_000 -> 3
                else -> 0
            }
            val boost = usageBoost(word, usageCounts)
            val candidate = if (word == query) {
                SuggestionCandidate(
                    text = applyCase(word, keepLeadingUpper),
                    language = SuggestionLanguage.ENGLISH,
                    source = SuggestionSource.EXACT,
                    score = 100 + freqBonus + boost
                )
            } else {
                val maxPenalty = if (isPriority) 6 else 20
                val lenPenalty = (word.length - query.length).coerceAtMost(maxPenalty)
                SuggestionCandidate(
                    text = applyCase(word, keepLeadingUpper),
                    language = SuggestionLanguage.ENGLISH,
                    source = SuggestionSource.COMPLETION,
                    score = (78 + freqBonus - lenPenalty + boost).coerceAtLeast(10)
                )
            }
            out.add(candidate)
        }

        // Light edit-distance-1 typo fallback when prefix hits are sparse.
        if (out.size < 2 && query.length >= 4) {
            for ((word, _) in index.lookupNearMatches(query, 3)) {
                out.add(
                    SuggestionCandidate(
                        text = applyCase(word, keepLeadingUpper),
                        language = SuggestionLanguage.ENGLISH,
                        source = SuggestionSource.COMPLETION,
                        score = 65 + usageBoost(word, usageCounts)
                    )
                )
            }
        }

        out.sortWith(compareByDescending<SuggestionCandidate> { it.score }.thenBy { it.text })
        return out
    }

    private fun collectMatches(
        query: String,
        vocabulary: List<String>,
        language: SuggestionLanguage,
        keepLeadingUpper: Boolean,
        usageCounts: Map<String, Int> = emptyMap()
    ): List<SuggestionCandidate> {
        val exact = mutableListOf<SuggestionCandidate>()
        val prefix = mutableListOf<SuggestionCandidate>()

        for (word in vocabulary) {
            val lowerWord = word.lowercase()
            val boost = usageBoost(lowerWord, usageCounts)
            when {
                lowerWord == query -> exact.add(
                    SuggestionCandidate(
                        text = applyCase(word, keepLeadingUpper),
                        language = language,
                        source = SuggestionSource.EXACT,
                        score = 100 + boost
                    )
                )
                lowerWord.startsWith(query) -> {
                    // Prefer shorter, closer completions.
                    val score = (85 - (lowerWord.length - query.length) + boost).coerceAtLeast(10)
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

    private fun usageBoost(lowerWord: String, usageCounts: Map<String, Int>): Int {
        val count = usageCounts[lowerWord] ?: return 0
        return (count * 3).coerceAtMost(15)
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

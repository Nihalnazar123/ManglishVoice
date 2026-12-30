package com.manglishvoice.transliteration

/**
 * Pure Kotlin, deterministic, offline rule-based Malayalam-to-Manglish transliterator.
 *
 * Converts Malayalam script into Romanized Manglish while preserving non-Malayalam text
 * (English words, digits, punctuation, emoji, whitespace) verbatim.
 */
class MalayalamTransliterator : Transliterator {

    override fun transliterate(input: String): String {
        if (input.isEmpty()) return input

        val out = StringBuilder(input.length * 2)
        var i = 0
        val length = input.length

        while (i < length) {
            // 1. Check 3-char conjunct overrides (C + VIRAMA + C, or chillu + VIRAMA + C).
            if (i + 2 < length && input[i + 1] == MalayalamCharacterTable.VIRAMA) {
                val cluster = input.substring(i, i + 3)
                val conjunct = MalayalamCharacterTable.CONJUNCTS[cluster]
                if (conjunct != null) {
                    out.append(conjunct)
                    i = appendVowelOrInherent(input, i + 3, out)
                    continue
                }
            }

            val ch = input[i]

            // 2. Skip joiners used for visual shaping only (after conjunct matching).
            if (ch == MalayalamCharacterTable.ZERO_WIDTH_JOINER ||
                ch == MalayalamCharacterTable.ZERO_WIDTH_NON_JOINER
            ) {
                i++
                continue
            }

            // 3. Independent vowels.
            val vowel = MalayalamCharacterTable.INDEPENDENT_VOWELS[ch]
            if (vowel != null) {
                out.append(vowel)
                i++
                continue
            }

            // 4. Chillus (consonants without inherent vowel).
            val chillu = MalayalamCharacterTable.CHILLUS[ch]
            if (chillu != null) {
                out.append(chillu)
                i++
                continue
            }

            // 5. Consonants (carry inherent "a" unless modified by vowel sign or virama).
            val consonant = resolveConsonant(input, i)
            if (consonant != null) {
                out.append(consonant)
                i = appendVowelOrInherent(input, i + 1, out)
                continue
            }

            // 6. Anusvara, Visarga, stray dependent vowel signs, and digits.
            when {
                ch == MalayalamCharacterTable.ANUSVARA -> out.append('m')
                ch == MalayalamCharacterTable.VISARGA -> out.append('h')
                ch == MalayalamCharacterTable.VIRAMA -> {
                    // Stray virama without a preceding consonant is ignored safely.
                }
                MalayalamCharacterTable.DEPENDENT_VOWELS.containsKey(ch) -> {
                    out.append(MalayalamCharacterTable.DEPENDENT_VOWELS.getValue(ch))
                }
                MalayalamCharacterTable.DIGITS.containsKey(ch) -> {
                    out.append(MalayalamCharacterTable.DIGITS.getValue(ch))
                }
                else -> out.append(ch)
            }
            i++
        }

        return out.toString()
    }

    /**
     * Resolves the vowel following a consonant or conjunct starting at [nextIndex], returning the
     * next unread index in [input].
     */
    private fun appendVowelOrInherent(
        input: String,
        nextIndex: Int,
        out: StringBuilder
    ): Int {
        if (nextIndex >= input.length) {
            out.append('a')
            return nextIndex
        }

        val next = input[nextIndex]
        val dependentVowel = MalayalamCharacterTable.DEPENDENT_VOWELS[next]
        if (dependentVowel != null) {
            out.append(dependentVowel)
            return nextIndex + 1
        }

        if (next == MalayalamCharacterTable.VIRAMA) {
            // Check whether virama is word-final (samvruthokaram / half-u) vs mid-word cluster.
            val afterVirama = nextIndex + 1
            val isWordEnd = afterVirama >= input.length ||
                isJoinerFollowedByWordEnd(input, afterVirama) ||
                !isMalayalamLetter(input[afterVirama])
            if (isWordEnd) {
                out.append('u')
            }
            return afterVirama
        }

        // Default inherent vowel.
        out.append('a')
        return nextIndex
    }

    private fun isJoinerFollowedByWordEnd(input: String, index: Int): Boolean {
        val ch = input[index]
        if (ch != MalayalamCharacterTable.ZERO_WIDTH_NON_JOINER &&
            ch != MalayalamCharacterTable.ZERO_WIDTH_JOINER
        ) {
            return false
        }
        return index + 1 >= input.length || !isMalayalamLetter(input[index + 1])
    }

    private fun isMalayalamLetter(ch: Char): Boolean {
        return MalayalamCharacterTable.CONSONANTS.containsKey(ch) ||
            MalayalamCharacterTable.INDEPENDENT_VOWELS.containsKey(ch) ||
            MalayalamCharacterTable.CHILLUS.containsKey(ch)
    }

    /**
     * Resolves a consonant sound at [index].
     * In Malayalam, single retroflex `ട` occurring after a vowel or consonant (not word-initial
     * and not geminated `ട്ട`) is voiced as `d` in everyday Manglish (e.g., `എവിടെ` → `evide`).
     */
    private fun resolveConsonant(input: String, index: Int): String? {
        val ch = input[index]
        val base = MalayalamCharacterTable.CONSONANTS[ch] ?: return null
        if (ch == 'ട' && index > 0 && input[index - 1] != MalayalamCharacterTable.VIRAMA) {
            val prev = input[index - 1]
            if (isMalayalamLetter(prev) || MalayalamCharacterTable.DEPENDENT_VOWELS.containsKey(prev)) {
                return "d"
            }
        }
        return base
    }
}

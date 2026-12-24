package com.manglishvoice.keyboard

import java.text.BreakIterator
import java.util.Locale

/**
 * Unicode-aware text helpers for safe backward deletion across ASCII, surrogate-pair emoji,
 * ZWJ emoji sequences, and Malayalam combining/conjunct characters.
 */
object UnicodeTextHelper {
    private const val ZERO_WIDTH_JOINER = '\u200D'
    private const val VARIATION_SELECTOR_16 = '\uFE0F'
    private const val SKIN_TONE_START = 0x1F3FB
    private const val SKIN_TONE_END = 0x1F3FF
    private const val MALAYALAM_VIRAMA = '\u0D4D'

    /**
     * Returns the number of UTF-16 [Char] code units to delete in order to remove the last
     * user-perceived character before the cursor from [textBeforeCursor].
     */
    fun lastGraphemeLength(textBeforeCursor: CharSequence?): Int {
        if (textBeforeCursor.isNullOrEmpty()) return 0

        val text = textBeforeCursor.toString()
        val end = text.length

        // Start from BreakIterator boundary, then extend backwards across ZWJ chains,
        // emoji modifiers/variation selectors, and Malayalam virama/combining marks so
        // composite characters delete cleanly as a unit.
        var start = previousBreakBoundary(text, end)
        while (start > 0 && shouldExtendBackward(text, start)) {
            start = previousBreakBoundary(text, start)
        }

        val length = end - start
        return if (length > 0) length else 1
    }

    private fun previousBreakBoundary(text: String, fromIndex: Int): Int {
        val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
        iterator.setText(text)
        val boundary = iterator.preceding(fromIndex)
        if (boundary != BreakIterator.DONE && boundary < fromIndex) {
            return boundary
        }
        // Defensive fallback for unpaired surrogates or unexpected boundaries.
        return if (fromIndex >= 2 && Character.isLowSurrogate(text[fromIndex - 1]) &&
            Character.isHighSurrogate(text[fromIndex - 2])
        ) {
            fromIndex - 2
        } else {
            (fromIndex - 1).coerceAtLeast(0)
        }
    }

    private fun shouldExtendBackward(text: String, boundary: Int): Boolean {
        if (boundary <= 0 || boundary >= text.length) return false
        val prevChar = text[boundary - 1]
        val currChar = text[boundary]

        // Keep ZWJ-linked sequences (e.g., family/profession emojis or Malayalam joiners) together.
        if (prevChar == ZERO_WIDTH_JOINER || currChar == ZERO_WIDTH_JOINER) {
            return true
        }

        // Keep Malayalam virama-joined conjuncts intact if BreakIterator splits at virama.
        if (prevChar == MALAYALAM_VIRAMA) {
            return true
        }

        // Keep trailing variation selector or emoji skin-tone modifier attached to its base.
        if (currChar == VARIATION_SELECTOR_16) {
            return true
        }

        val codePointAtBoundary = Character.codePointAt(text, boundary)
        if (codePointAtBoundary in SKIN_TONE_START..SKIN_TONE_END) {
            return true
        }

        // Keep Malayalam dependent vowel signs / marks attached to the preceding consonant.
        if (isMalayalamCombiningMark(currChar)) {
            return true
        }

        return false
    }

    private fun isMalayalamCombiningMark(ch: Char): Boolean {
        return ch in '\u0D00'..'\u0D03' ||
            ch in '\u0D3B'..'\u0D4D' ||
            ch == '\u0D57' ||
            ch in '\u0D62'..'\u0D63'
    }
}

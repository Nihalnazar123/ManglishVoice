package com.manglishvoice.suggestions

/**
 * Snapshot of the word currently being typed and the preceding word relative to the cursor.
 */
data class WordContext(
    val currentWord: String,
    val previousWord: String?
)

/**
 * Pure Kotlin helper extracting word context from text immediately before the cursor.
 * Never logs or persists editor text.
 */
object WordContextHelper {

    fun extract(textBeforeCursor: CharSequence?): WordContext {
        if (textBeforeCursor.isNullOrEmpty()) {
            return WordContext(currentWord = "", previousWord = null)
        }

        val text = textBeforeCursor.toString()
        val end = text.length

        var currentStart = end
        while (currentStart > 0 && isWordChar(text[currentStart - 1])) {
            currentStart--
        }
        val currentWord = text.substring(currentStart, end)

        // Walk backward over whitespace/punctuation to locate the preceding word.
        var prevEnd = currentStart
        while (prevEnd > 0 && !isWordChar(text[prevEnd - 1])) {
            prevEnd--
        }
        var prevStart = prevEnd
        while (prevStart > 0 && isWordChar(text[prevStart - 1])) {
            prevStart--
        }
        val previousWord = if (prevStart < prevEnd) {
            text.substring(prevStart, prevEnd)
        } else {
            null
        }

        return WordContext(
            currentWord = currentWord,
            previousWord = previousWord
        )
    }

    private fun isWordChar(ch: Char): Boolean {
        return ch.isLetterOrDigit() || ch == '-' || ch == '\''
    }
}

package com.manglishvoice.transliteration

/**
 * Provider-neutral contract for converting Malayalam-script text into Romanized Manglish.
 *
 * Implementations perform transliteration, **never** English translation.
 */
fun interface Transliterator {
    fun transliterate(input: String): String
}

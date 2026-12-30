package com.manglishvoice.transliteration

/**
 * Documented, deterministic Malayalam Unicode (`U+0D00–U+0D7F`) to Manglish mapping tables.
 *
 * Design notes:
 * - Preserves Malayalam words phonetically in Roman letters (transliteration, not translation).
 * - Long vowels are doubled (`aa`, `ee`, `oo`) for predictable readability.
 * - Common nasal/geminate conjuncts (`ങ്ങ`, `ന്റ`, `റ്റ`, `ക്ഷ`, etc.) use explicit overrides
 *   matching everyday Manglish spelling.
 * - Non-Malayalam characters (English words, punctuation, emoji, ASCII digits) pass through unchanged.
 */
object MalayalamCharacterTable {
    const val VIRAMA: Char = '\u0D4D'
    const val ANUSVARA: Char = '\u0D02'
    const val VISARGA: Char = '\u0D03'
    const val ZERO_WIDTH_NON_JOINER: Char = '\u200C'
    const val ZERO_WIDTH_JOINER: Char = '\u200D'

    val INDEPENDENT_VOWELS: Map<Char, String> = mapOf(
        'അ' to "a",
        'ആ' to "aa",
        'ഇ' to "i",
        'ഈ' to "ee",
        'ഉ' to "u",
        'ഊ' to "oo",
        'ഋ' to "ru",
        'ഌ' to "lu",
        'എ' to "e",
        'ഏ' to "ee",
        'ഐ' to "ai",
        'ഒ' to "o",
        'ഓ' to "oo",
        'ഔ' to "au",
        'ൠ' to "roo",
        'ൡ' to "loo"
    )

    val CONSONANTS: Map<Char, String> = mapOf(
        'ക' to "k",
        'ഖ' to "kh",
        'ഗ' to "g",
        'ഘ' to "gh",
        'ങ' to "ng",
        'ച' to "ch",
        'ഛ' to "chh",
        'ജ' to "j",
        'ഝ' to "jh",
        'ഞ' to "nj",
        'ട' to "t",
        'ഠ' to "th",
        'ഡ' to "d",
        'ഢ' to "dh",
        'ണ' to "n",
        'ത' to "th",
        'ഥ' to "th",
        'ദ' to "d",
        'ധ' to "dh",
        'ന' to "n",
        'ഩ' to "n",
        'പ' to "p",
        'ഫ' to "ph",
        'ബ' to "b",
        'ഭ' to "bh",
        'മ' to "m",
        'യ' to "y",
        'ര' to "r",
        'റ' to "r",
        'ല' to "l",
        'ള' to "l",
        'ഴ' to "zh",
        'വ' to "v",
        'ശ' to "sh",
        'ഷ' to "sh",
        'സ' to "s",
        'ഹ' to "h",
        'ഺ' to "r"
    )

    val DEPENDENT_VOWELS: Map<Char, String> = mapOf(
        '\u0D3E' to "aa", // ാ
        '\u0D3F' to "i",  // ി
        '\u0D40' to "ee", // ീ
        '\u0D41' to "u",  // ു
        '\u0D42' to "oo", // ൂ
        '\u0D43' to "ru", // ൃ
        '\u0D44' to "roo",// ൄ
        '\u0D46' to "e",  // െ
        '\u0D47' to "ee", // േ
        '\u0D48' to "ai", // ൈ
        '\u0D4A' to "o",  // ൊ
        '\u0D4B' to "oo", // ോ
        '\u0D4C' to "au", // ൌ
        '\u0D57' to "au", // ൗ
        '\u0D62' to "lu", // ൢ
        '\u0D63' to "loo" // ൣ
    )

    val CHILLUS: Map<Char, String> = mapOf(
        'ൺ' to "n",
        'ൻ' to "n",
        'ർ' to "r",
        'ൽ' to "l",
        'ൾ' to "l",
        'ൿ' to "k",
        '\u0D79' to "l",
        '\u0D54' to "m",
        '\u0D55' to "y",
        '\u0D56' to "l"
    )

    val DIGITS: Map<Char, Char> = mapOf(
        '൦' to '0',
        '൧' to '1',
        '൨' to '2',
        '൩' to '3',
        '൪' to '4',
        '൫' to '5',
        '൬' to '6',
        '൭' to '7',
        '൮' to '8',
        '൯' to '9'
    )

    /**
     * Two-consonant (C + VIRAMA + C) conjunct overrides matched before generic consonant logic.
     * Keys are exact 3-char sequences (or chillu + VIRAMA + C).
     */
    val CONJUNCTS: Map<String, String> = mapOf(
        "ങ്ങ" to "ng",
        "ഞ്ഞ" to "nj",
        "ങ്ക" to "nk",
        "ഞ്ച" to "nch",
        "ണ്ട" to "nd",
        "ന്ത" to "nth",
        "മ്പ" to "mp",
        "ന്റ" to "nt",
        "ൻ്റ" to "nt",
        "റ്റ" to "tt",
        "ക്ഷ" to "ksh",
        "ജ്ഞ" to "jn",
        "ക്ക" to "kk",
        "ച്ച" to "ch",
        "ട്ട" to "tt",
        "ത്ത" to "th",
        "പ്പ" to "pp",
        "ന്ന" to "nn",
        "മ്മ" to "mm",
        "ല്ല" to "ll",
        "ള്ള" to "ll",
        "യ്യ" to "yy",
        "വ്വ" to "vv",
        "സ്സ" to "ss"
    )
}

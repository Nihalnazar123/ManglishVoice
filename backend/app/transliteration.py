"""Deterministic Malayalam-to-Manglish transliteration & conservative correction (server-side)."""

from __future__ import annotations

import re

VIRAMA = "\u0D4D"
ANUSVARA = "\u0D02"
VISARGA = "\u0D03"
ZWJ = "\u200D"
ZWNJ = "\u200C"

INDEPENDENT_VOWELS: dict[str, str] = {
    "അ": "a", "ആ": "aa", "ഇ": "i", "ഈ": "ee", "ഉ": "u", "ഊ": "oo",
    "ഋ": "ru", "ഌ": "lu", "എ": "e", "ഏ": "ee", "ഐ": "ai",
    "ഒ": "o", "ഓ": "oo", "ഔ": "au", "ൠ": "roo", "ൡ": "loo",
}

CONSONANTS: dict[str, str] = {
    "ക": "k", "ഖ": "kh", "ഗ": "g", "ഘ": "gh", "ങ": "ng",
    "ച": "ch", "ഛ": "chh", "ജ": "j", "ഝ": "jh", "ഞ": "nj",
    "ട": "t", "ഠ": "th", "ഡ": "d", "ഢ": "dh", "ണ": "n",
    "ത": "th", "ഥ": "th", "ദ": "d", "ധ": "dh", "ന": "n", "ഩ": "n",
    "പ": "p", "ഫ": "ph", "ബ": "b", "ഭ": "bh", "മ": "m",
    "യ": "y", "ര": "r", "റ": "r", "ല": "l", "ള": "l", "ഴ": "zh",
    "വ": "v", "ശ": "sh", "ഷ": "sh", "സ": "s", "ഹ": "h", "ഺ": "r",
}

DEPENDENT_VOWELS: dict[str, str] = {
    "\u0D3E": "aa", "\u0D3F": "i", "\u0D40": "ee", "\u0D41": "u",
    "\u0D42": "oo", "\u0D43": "ru", "\u0D44": "roo", "\u0D46": "e",
    "\u0D47": "ee", "\u0D48": "ai", "\u0D4A": "o", "\u0D4B": "oo",
    "\u0D4C": "au", "\u0D57": "au", "\u0D62": "lu", "\u0D63": "loo",
}

CHILLUS: dict[str, str] = {
    "ൺ": "n", "ൻ": "n", "ർ": "r", "ൽ": "l", "ൾ": "l", "ൿ": "k",
    "\u0D79": "l", "\u0D54": "m", "\u0D55": "y", "\u0D56": "l",
}

DIGITS: dict[str, str] = {chr(0x0D66 + d): str(d) for d in range(10)}

CONJUNCTS: dict[str, str] = {
    "ങ്ങ": "ng", "ഞ്ഞ": "nj", "ങ്ക": "nk", "ഞ്ച": "nch",
    "ണ്ട": "nd", "ന്ത": "nth", "മ്പ": "mp", "ന്റ": "nt", "ൻ്റ": "nt",
    "റ്റ": "tt", "ക്ഷ": "ksh", "ജ്ഞ": "jn", "ക്ക": "kk", "ച്ച": "ch",
    "ട്ട": "tt", "ത്ത": "th", "പ്പ": "pp", "ന്ന": "nn", "മ്മ": "mm",
    "ല്ല": "ll", "ള്ള": "ll", "യ്യ": "yy", "വ്വ": "vv", "സ്സ": "ss",
}

SAFE_SPELLING_MAP: dict[str, str] = {
    "njaan": "njan",
    "oopheesil": "office-il",
    "oophees": "office",
    "hoospittalil": "hospital-il",
    "hoospittal": "hospital",
    "skoolil": "school-il",
    "skool": "school",
    "meettingil": "meeting-il",
    "meetting": "meeting",
    "phoonil": "phone-il",
    "phoon": "phone",
}

_MULTI_SPACE_RE = re.compile(r"\s{2,}")
_SPACE_PUNCT_RE = re.compile(r"\s+([,.?!;:])")
_TOKEN_RE = re.compile(r"[A-Za-z]+(?:-[A-Za-z]+)*")


def _is_malayalam_letter(ch: str) -> bool:
    return ch in CONSONANTS or ch in INDEPENDENT_VOWELS or ch in CHILLUS


def transliterate_malayalam(text: str) -> str:
    """Convert Malayalam Unicode text into Romanized Manglish without translation."""
    if not text:
        return text

    out: list[str] = []
    i = 0
    length = len(text)

    while i < length:
        if i + 2 < length and text[i + 1] == VIRAMA:
            conj = CONJUNCTS.get(text[i:i + 3])
            if conj is not None:
                out.append(conj)
                i = _append_vowel(text, i + 3, out)
                continue

        ch = text[i]
        if ch in (ZWJ, ZWNJ):
            i += 1
            continue
        if ch in INDEPENDENT_VOWELS:
            out.append(INDEPENDENT_VOWELS[ch])
            i += 1
            continue
        if ch in CHILLUS:
            out.append(CHILLUS[ch])
            i += 1
            continue
        if ch in CONSONANTS:
            consonant = CONSONANTS[ch]
            if ch == "ട" and i > 0 and text[i - 1] != VIRAMA:
                prev = text[i - 1]
                if _is_malayalam_letter(prev) or prev in DEPENDENT_VOWELS:
                    consonant = "d"
            out.append(consonant)
            i = _append_vowel(text, i + 1, out)
            continue

        if ch == ANUSVARA:
            out.append("m")
        elif ch == VISARGA:
            out.append("h")
        elif ch == VIRAMA:
            pass
        elif ch in DEPENDENT_VOWELS:
            out.append(DEPENDENT_VOWELS[ch])
        elif ch in DIGITS:
            out.append(DIGITS[ch])
        else:
            out.append(ch)
        i += 1

    return "".join(out)


def _append_vowel(text: str, next_index: int, out: list[str]) -> int:
    if next_index >= len(text):
        out.append("a")
        return next_index
    nxt = text[next_index]
    if nxt in DEPENDENT_VOWELS:
        out.append(DEPENDENT_VOWELS[nxt])
        return next_index + 1
    if nxt == VIRAMA:
        after = next_index + 1
        is_word_end = after >= len(text) or not _is_malayalam_letter(text[after])
        if after < len(text) and text[after] in (ZWJ, ZWNJ):
            is_word_end = after + 1 >= len(text) or not _is_malayalam_letter(text[after + 1])
        if is_word_end:
            out.append("u")
        return after
    out.append("a")
    return next_index


def correct_manglish_conservatively(raw_manglish: str) -> tuple[str, bool]:
    """Apply minimal spacing/punctuation cleanup and high-confidence spelling fixes."""
    if not raw_manglish.strip():
        return raw_manglish, False

    spacing = _MULTI_SPACE_RE.sub(" ", raw_manglish.strip())
    punct = _SPACE_PUNCT_RE.sub(r"\1", spacing)

    def _replace(match: re.Match[str]) -> str:
        token = match.group(0)
        replacement = SAFE_SPELLING_MAP.get(token.lower())
        if replacement is None:
            return token
        if token[0].isupper():
            return replacement[0].upper() + replacement[1:]
        return replacement

    candidate = _TOKEN_RE.sub(_replace, punct)
    raw_len = len(raw_manglish.strip())
    if not candidate.strip() or raw_len == 0:
        return raw_manglish, False
    ratio = len(candidate) / raw_len
    if ratio < 0.5 or ratio > 1.6:
        return raw_manglish, False
    return candidate, candidate != raw_manglish

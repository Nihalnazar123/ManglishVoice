# Skill: Malayalam-to-Manglish Transliteration

## Non-negotiable distinction
Transliteration converts Malayalam-script text into Roman characters while preserving the Malayalam words and meaning. It must not translate the sentence into English.

## Engineering guidance
- Define and document a consistent transliteration scheme, including long/short vowels, consonants, chillus, virama, conjuncts, anusvara, visarga, chandrakkala, punctuation and numerals.
- Decide how to represent ambiguous sounds and common informal spellings; document choices and keep output predictable.
- Separate deterministic transliteration from optional correction. Never let correction silently replace the original with an English translation.
- Preserve word boundaries, punctuation, emoji and non-Malayalam text where possible.
- Make conversion deterministic and fast; avoid network calls for core transliteration unless a justified model requires them.
- Provide a reversible/traceable mapping where practical, but do not promise perfect reversibility for ambiguous spellings.

## Required tests
Unit tests for every Malayalam vowel/consonant category, dependent vowel signs, conjuncts, chillu forms, punctuation, mixed Malayalam/English, digits, whitespace, empty input and malformed/unusual Unicode. Include real user-approved phrases representing colloquial Malayalam and regional variants. Review expected outputs with a Malayalam language reviewer.

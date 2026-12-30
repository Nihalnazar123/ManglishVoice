# Manglish Voice Test Data

This directory holds synthetic, non-private test corpora kept separate from application source code (`app/` and `backend/`).

## Files

- `manglish_corpus.csv` — Reviewed Malayalam-to-Manglish word, phrase, loanword, dialect, mixed-English, and ambiguous-name test cases (70 entries).

### Columns

| Column | Purpose |
|---|---|
| `category` | Group label (`greeting`, `pronoun`, `verb`, `daily_life`, `loanword`, `sentence`, `mixed_english`, `dialect_informal`, `ambiguous_name`, `number_punct`) |
| `malayalam` | Source Malayalam (or mixed) input text |
| `expected_raw_manglish` | Deterministic transliteration target (Phase 6) |
| `expected_corrected_manglish` | Optional conservative Manglish spelling target (Phase 8 / future tuning) |
| `notes` | Explanation or rule being verified |

> **Privacy rule:** Do not add private messages, personal phone numbers, or real user recordings to this corpus.

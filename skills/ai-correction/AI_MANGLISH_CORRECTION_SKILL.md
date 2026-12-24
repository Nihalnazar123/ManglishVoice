# Skill: Optional AI Manglish Correction

## Goal
Improve spelling/readability of Romanized Malayalam while preserving the user's original meaning, dialect, register and informal style.

## Rules
- Correction is optional and user-controlled; define whether it is enabled by default only after product approval.
- Never translate to English, summarize, formalize, add facts or change intent.
- Prefer minimal edits. Preserve names, brands, numbers, emoji, punctuation and code-switched English unless clearly erroneous.
- If uncertain, return the original text rather than guessing.
- Keep original and corrected values distinguishable in internal models and optional edit UI.
- Use a strict output schema and validate responses. Treat model output as untrusted data.
- Apply timeouts, cancellation, size limits, rate limits and safe fallback to raw transliteration.
- Do not send text to a third party without clear disclosure and an appropriate user action/setting.
- Never log private input/output. Do not include secrets or personal content in prompts unnecessarily.

## Evaluation
Build a reviewed corpus of raw Manglish, acceptable variants and target corrections. Evaluate meaning preservation, dialect preservation, over-correction, English-translation errors, latency and failure fallback. Keep correction out of the critical path if it makes insertion unreliable.

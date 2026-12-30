# Skill: Smart Bilingual English + Manglish Suggestions

## Product behaviour
- Implement one shared suggestion strip above the QWERTY keys. English and Manglish candidates must appear together in this same strip (Option 1); do not create separate panels, tabs or a language toggle for the baseline experience.
- Generate suggestions while the user types and refresh them as the composing word changes.
- Keep the current word/composing range distinct from committed text so selecting a candidate replaces or completes the intended word rather than appending a duplicate.
- Support candidate completion, spelling alternatives and next-word predictions where reliable data is available.
- Preserve the user's intended language and writing style. Never silently translate Malayalam into English. Manglish is Malayalam written in Roman characters.
- Use language/source metadata internally to rank and optionally label candidates (for example, EN and ML-Roman), while keeping all candidates in the same horizontal strip. Do not mislabel uncertain candidates.
- If only one language has useful candidates, show those candidates; do not fabricate the other language merely to fill space. When both have useful candidates, include both in the same strip.
- Keep suggestions responsive and avoid blocking the keyboard UI. Use local dictionaries/models first where practical; document any network dependency and privacy impact before adding it.
- Provide a clear way to dismiss/disable suggestions if the product settings include that control.

## Voice separation
- The microphone is a separate, persistent keyboard-toolbar action, not a suggestion candidate and not an automatic typing mode.
- Opening the keyboard shows the microphone action in its toolbar. Tapping it explicitly activates the Malayalam speech-to-Manglish flow.
- Typing, choosing a candidate or pressing space must never start microphone capture.
- After a word is typed and space is pressed, refresh suggestions for the next word while keeping the microphone action visible.
- On successful voice insertion, return to normal typing/suggestion mode unless the user explicitly continues voice mode.

## Engineering and QA
- Define a testable suggestion-provider interface and unit-test ranking, language classification, composing-range replacement and fallback behaviour.
- Test English-only, Manglish-only and mixed-language input, punctuation, numbers, emoji, repeated spaces, backspace and cursor-in-middle editing.
- Verify candidate taps do not corrupt text and do not lose cursor position.
- Verify the suggestion strip and microphone toolbar remain accessible at supported screen sizes and font scales.
- Measure latency on representative devices; never block the IME main thread with model or network work.

# Manglish Voice — Next-Version Smart Keyboard Specification

## 1. Goal
Upgrade the system keyboard into a normal smart bilingual keyboard with a separate Malayalam voice-to-Manglish feature. Typing and voice are independent ways to enter text.

## 2. Unified suggestion strip (confirmed: Option 1)
- Display one suggestion strip above the QWERTY keyboard.
- English and Manglish suggestions appear together in that same strip whenever relevant candidates are available.
- Do not use separate language sections, tabs or a toggle in the baseline design.
- Update candidates as the user types, deletes, selects a candidate or commits a word with space.
- Candidates may include word completion, spelling alternatives and next-word predictions when supported by reliable data.
- Internally classify candidates as English or Manglish when confidence permits. Optional compact labels may distinguish them, but candidates remain in one shared strip.
- Do not invent candidates solely to show both languages. If one language has no useful candidate, show the useful candidates that are available.
- Candidate selection should replace/complete the active composing word, not duplicate it, and should preserve surrounding text and cursor position.
- Mixed-language text, punctuation, numbers, emoji, backspace and editing in the middle of text must be supported.

## 3. Separate voice feature
- A microphone icon/action is visible in the keyboard toolbar whenever the keyboard is open.
- Voice translation is not automatically activated by typing, selecting suggestions or pressing space.
- Only an explicit tap on the microphone activates voice mode.
- Voice mode captures Malayalam speech, recognises Malayalam, transliterates it into Manglish, applies optional user-enabled conservative correction, and inserts the result into the active supported editor.
- After successful insertion or cancellation, return to normal typing mode and keep the suggestion strip and microphone available.
- The microphone must remain visible after a typed word and after the user presses space. Suggestions refresh for the next word without activating voice.
- Do not offer voice capture in password or sensitive fields.

## 4. Suggested interaction states
- Normal typing: shared English + Manglish suggestions and microphone action visible.
- Composing word: suggestions update for current word.
- After space: composing range resets, next-word suggestions may appear, microphone remains visible.
- Voice idle: microphone action available.
- Voice listening/processing: show clear state and Stop/Cancel controls.
- Voice success/failure/cancel: safely finish the session and restore normal typing.

## 5. Technical requirements
- Keep suggestion generation behind a testable provider interface.
- Use Android composing-text APIs appropriately (for example, `setComposingText`, `finishComposingText`, and `commitText`) and verify exact behaviour in real editors.
- Track composing range and editor/session identity; discard stale asynchronous suggestions after focus changes or service teardown.
- Do not block the IME main thread. Debounce or cancel obsolete prediction work.
- Avoid sending typed editor contents to a server without explicit product approval and clear privacy disclosure. Prefer local suggestions for the baseline unless an online design is approved.
- Do not compromise `InputConnection` safety, Unicode-safe deletion, editor actions or existing voice insertion.

## 6. QA acceptance criteria
1. English and Manglish candidates can be displayed together in one strip when both are relevant.
2. Suggestions refresh while typing and after backspace, candidate selection and space.
3. Candidate selection replaces/completes the correct composing word without duplication or loss of adjacent text.
4. Cursor-in-middle editing, punctuation, numbers, emoji and mixed-language text do not corrupt content.
5. Microphone is visible when keyboard opens and remains visible while typing and after space.
6. Voice starts only after tapping the microphone; typing, space and candidate selection never start recording.
7. Voice success, stop, cancel, permission denial and recognition failure return safely to normal typing.
8. Suggestions and voice actions are unavailable or safely restricted in sensitive/password fields as specified by the IME safety rules.
9. Tests record device/API level and actual outcomes; unexecuted tests remain NOT TESTED.

## 7. Out of scope unless separately approved
- Automatic voice activation.
- English translation of Malayalam speech.
- Separate suggestion tabs or a language switch as the default layout.
- Sending all typed text to a cloud service for prediction without explicit approval.

# Mandatory Rule: Unified English + Manglish Suggestion Bar

- Show English and Manglish suggestions together in one shared suggestion strip above the keyboard. This is the confirmed Option 1 requirement.
- Do not implement separate English/Manglish suggestion panels, tabs or a language switch as the default design.
- Refresh candidates as text is typed, edited, deleted or committed with a space.
- Selecting a candidate must replace/complete the active composing word correctly and preserve surrounding text and cursor position.
- Do not claim a suggestion is English or Manglish unless the provider can classify it with reasonable confidence.
- Never translate Malayalam into English as a substitute for Manglish transliteration.
- Keep the microphone action visible in the keyboard toolbar whenever the keyboard is open, including after typing and after pressing space.
- Microphone capture may begin only after an explicit microphone tap. Typing, suggestion selection and space must never activate voice capture.
- Voice recognition/transliteration state must not hide or break ordinary typing and suggestions; restore normal keyboard mode after completion or cancellation.
- Run tests for mixed-language suggestions, composing text replacement, cursor movement, deletion, punctuation, keyboard lifecycle, and voice isolation before marking the feature complete.

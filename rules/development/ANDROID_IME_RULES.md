# Mandatory Rule: System Keyboard & Editor Safety

- Implement the keyboard as a genuine Android `InputMethodService`; a Compose screen alone is not a system keyboard.
- User must explicitly enable and select the keyboard through Android settings.
- Inspect `EditorInfo` before offering voice capture; do not record in password or sensitive fields.
- Revalidate the active editor and `InputConnection` immediately before insertion.
- Associate async results with the originating editor/session; discard stale results after focus/app/session changes.
- Use `commitText()` for insertion; do not use clipboard automation as the primary path.
- Batch edits safely with `beginBatchEdit()` / `endBatchEdit()` in `try/finally`.
- Respect Next/Done/Search/Send actions. Do not assume Enter always means newline.
- Implement Unicode-aware deletion and test emoji plus Malayalam combining/conjunct sequences.
- Cancel microphone/recognition work when user cancels, keyboard hides, editor changes or service is destroyed.
- Handle null connections and unsupported fields without crashes or unintended insertion.

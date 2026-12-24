# Security & Privacy Review — Manglish Voice

## 1. Core Privacy Commitments

- **No raw audio storage by default:** Recorded audio is used solely for recognition and not written to persistent storage.
- **No sensitive content logging:** Never log private chat messages, dictated transcripts, or `InputConnection` contents in release or debug logs.
- **No secrets in APK:** Third-party AI/speech provider API keys live exclusively on the FastAPI backend, never hardcoded or bundled in Android resources/BuildConfig.
- **HTTPS only:** All backend requests use TLS/HTTPS; cleartext traffic disabled in release builds.
- **Transparent online processing:** Clearly inform users when audio or text leaves the device for online recognition or AI correction.
- **Strict offline-only mode:** When a user explicitly selects offline-only, never silently fall back to online processing.
- **User control over history:** Provide toggles to disable conversion history and a one-tap clear-history action.

## 2. Android IME Security Controls

- `BIND_INPUT_METHOD` permission on `ManglishInputMethod` service declaration.
- Detect sensitive/password `EditorInfo.inputType` classes and disable voice capture on those fields.
- Validate active editor session ID before every `commitText()` call to prevent cross-app text leakage.
- Request only minimal permissions (`RECORD_AUDIO`, and `INTERNET` when online features are enabled). Do not request clipboard, contacts, or storage permissions unnecessarily.
- Handle `android:allowBackup` intentionally (exclude history DB if privacy-sensitive).

## 3. Open Review Items (To Verify in Later Phases)

- Backend authentication, rate limiting, and request size limits (Phase 9).
- Offline model licensing, checksum verification, and safe local storage (Phase 10).
- Dependency vulnerability audit and ProGuard/R8 shrinking check (Phase 14–15).
- User-facing privacy policy matching actual shipped features (Phase 15).

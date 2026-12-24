# Technical Architecture — Manglish Voice

## 1. Environment & Toolchain Compatibility (Verified in Phase 0)

| Component | Detected Local Environment | Recommended Project Baseline |
|---|---|---|
| OS | Ubuntu 22.04 (Linux x86_64) | Linux dev host |
| JDK | OpenJDK `17.0.21.1` | Java 17 (`sourceCompatibility` / `targetCompatibility` 17) |
| Android SDK | `/home/desktop-08/Android/Sdk` | `ANDROID_HOME` configured |
| SDK Platforms | `android-35` (sources installed) | `compileSdk = 35`, `targetSdk = 35` |
| Build Tools | `35.0.0`, `35.0.1`, `36.0.0` | `35.0.1` / AGP default |
| Gradle Wrapper Dist (cached) | `gradle-8.11.1-bin` | Gradle `8.11.1` |
| AGP (cached) | `8.9.1` | AGP `8.9.1` |
| Kotlin Plugin (cached) | `2.0.21` | Kotlin `2.0.21` + Compose Compiler plugin `2.0.21` |
| Minimum SDK | — | `minSdk = 26` (Android 8.0) |
| ADB / Platform Tools | `1.0.41` (`35.0.2-12147458`) | Ready |
| Emulator System Image | `android-36/google_apis_playstore/x86_64` | AVD not yet created; `android-35` platform installed |
| Python | `3.10.12` | FastAPI backend in Phase 9 |
| Git | `2.56.1` | Version control ready |

> **Environment notes / gaps:**
> - `androidx.compose.*` and `com.google.dagger:hilt-*` are **not yet cached** locally, so Phase 1 Gradle build will require internet access to fetch Maven dependencies.
> - No Android Studio installation was found in `/opt` or `/usr/local`, and no AVDs exist yet in `~/.android/avd`.
> - Physical device testing is required for real Malayalam (`ml-IN`) speech recognition and airplane-mode offline checks.
> - `cmdline-tools` is not installed (`tools/bin/sdkmanager` exists as legacy tooling); if SDK package `android-36` is needed later, it should be installed cleanly or tested on API 35.

## 2. Technology Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| Companion App UI | Jetpack Compose (Material 3) |
| System Keyboard (IME) | Android `InputMethodService` + native lightweight View layout |
| Architecture | MVVM + Clean Architecture |
| DI | Hilt |
| Local Database | Room (conversion history; no raw audio) |
| Preferences | Jetpack DataStore |
| Networking | Retrofit + OkHttp (HTTPS only) |
| Initial Speech Recognition | Android `SpeechRecognizer` (`ml-IN`) behind `SpeechEngine` |
| Future Custom Audio Capture | `AudioRecord` (if needed for custom online/offline pipelines) |
| Optional Online Backend | Python 3.10+ + FastAPI |
| Testing | JUnit 4/5, Kotlin Coroutines Test, AndroidX / Espresso |

## 3. Core Processing Pipeline

```text
Audio Input
  → SpeechEngine (SpeechRecognizer / Online / Offline)
  → Malayalam Unicode Text (e.g., "നാളെ ഞാൻ ഓഫീസിൽ വരും")
  → MalayalamTransliterator (rule-based, deterministic)
  → ManglishCorrector (optional, conservative, fail-open to raw transliteration)
  → TextInsertionManager (InputConnection.commitText inside try/finally + session guard)
```

Each stage sits behind a clean interface so implementations can be replaced independently (e.g., swapping `AndroidSpeechEngine` for `OfflineSpeechEngine` or adding an `AudioRecord`-backed streamer).

## 4. Key Architecture Boundaries

- **`keyboard/`**: `ManglishInputMethod` (`InputMethodService`), `KeyboardView`, `KeyboardController`, `TextInsertionManager`.
  - Tracks an incrementing **editor session ID** created on `onStartInput` / `onStartInputView` and invalidated on `onFinishInput` / `onFinishInputView`.
  - Async speech/transliteration/correction callbacks must verify that the session ID still matches and the `InputConnection` is non-null before committing text.
  - Detects sensitive `EditorInfo.inputType` flags (password, visible password, web password, number password, PIN/sensitive variations) and disables voice capture there.
  - Uses `beginBatchEdit()` / `commitText(text, 1)` / `endBatchEdit()` inside `try / finally`.
  - Handles Unicode-safe backspace (surrogate pairs / grapheme clusters).
  - Never triggers duplicate commits on double Stop (state-machine guard).
- **`speech/`**: `SpeechEngine` interface + `AndroidSpeechEngine` (Phase 5), plus future `OnlineSpeechEngine` (Phase 9) and `OfflineSpeechEngine` (Phase 10).
  - Initial `AndroidSpeechEngine` checks `isRecognitionAvailable` and (API 31+) `isOnDeviceRecognitionAvailable`, requesting `ml-IN`.
  - Explicit states: `Idle`, `Listening`, `Processing`, `Error(reason)`.
  - Clean `start()`, `stop()`, `cancel()`, `release()`.
- **`transliteration/`**: `MalayalamTransliterator`, `ManglishCorrector`, `ManglishPipeline`.
  - Pure Kotlin unit-testable module with zero Android dependencies.
  - `ManglishCorrector` is optional and conservative; on timeout or error, `ManglishPipeline` returns raw transliteration.
- **Permission Flow:**
  - `InputMethodService` cannot show runtime permission dialogs directly.
  - If `RECORD_AUDIO` is missing when mic is tapped, keyboard shows a prompt and launches `MainActivity` (via `FLAG_ACTIVITY_NEW_TASK`) to request permission, then lets the user return to the keyboard.
- **`backend/` (Phase 9):**
  - FastAPI service exposing e.g. `POST /v1/manglish/convert` (`{ "text": "...", "correct": true }` → `{ "manglish": "..." }`).
  - Request/response validation, timeouts, HTTPS, provider API keys stored exclusively server-side.

## 5. Planned Directory Layout

```text
ManglishVoice/
├── app/src/main/java/com/manglishvoice/
│   ├── ui/ (home, setup, settings, history, result, theme)
│   ├── domain/ (model, repository, usecase)
│   ├── data/ (local, remote, repository, preferences)
│   ├── speech/
│   ├── transliteration/
│   ├── keyboard/
│   ├── history/
│   └── MainActivity.kt
├── backend/
│   ├── app/ (main.py, api/, services/, schemas/, transliteration/)
│   ├── tests/
│   ├── requirements.txt
│   └── Dockerfile
├── docs/
├── PROJECT_STATUS.md
└── README.md
```

## 6. Key Technical Risks & Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| On-device `SpeechRecognizer` may not include `ml-IN` | High | Verify on physical devices; evaluate Vosk / Whisper-based models in Phase 10; never falsely claim offline support. |
| `SpeechRecognizer` does not expose raw audio bytes | Medium | Keep `SpeechEngine` abstract; introduce `AudioRecord` layer if custom online/offline audio streaming is needed. |
| Stale speech callback inserts into wrong app/field | High | Editor session ID + `InputConnection` null check + `try/finally` batch edit + cancel on `onFinishInputView`. |
| Double Stop causes duplicate insertion | High | Atomic session/recording state guard ensuring each utterance commits at most once. |
| `RECORD_AUDIO` permission from IME service | Medium | Redirect cleanly to `MainActivity` for runtime permission request. |
| Aggressive AI correction alters meaning/dialect | Medium | Conservative prompt/rules, opt-out toggle, fallback to raw transliteration on failure. |
| API key leakage in APK | Critical | Keep all provider credentials exclusively on the FastAPI backend. |
| Third-party keyboard restrictions in secure apps | Medium | Detect password/sensitive `inputType` flags; hide/disable mic button and explain where applicable. |
| Dependency download without network in sandbox | Low/Medium | Note offline cache gaps early; request network permission/approval during Phase 1 build if needed. |
| Missing `android-35` AVD image (only `android-36` image cached) | Low | Use physical Android device for IME/speech testing and/or create API 36 AVD for basic UI smoke testing. |

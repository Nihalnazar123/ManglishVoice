# Project Status — Manglish Voice

**Last updated:** 2026-12-30  
**Current phase:** Phase 5 — Malayalam speech recognition (**Completed on branch `phase-5-speech-recognition`**, ready for review/merge before Phase 6)

## Completed Features

- **Phase 0:** Environment inspection, toolchain compatibility matrix, architecture docs, roadmap, QA plan/test cases, security/privacy review, and release checklist (`phase-0`).
- **Phase 1:** Native Kotlin + Jetpack Compose project (`com.manglishvoice`), Gradle `8.11.1`, AGP `8.9.1`, Kotlin `2.0.21`, Material 3 theme, launcher icons, minimal `HomeScreen`, `AppConfig` + `AppConfigTest` (`phase-1`).
- **Phase 2:** Main UI & onboarding — bottom navigation (`Home`, `History`, `Settings`), live setup checklist, Enable Keyboard / Select Keyboard / Microphone Permission screens, Settings skeleton, History placeholder, `RECORD_AUDIO` permission, unit tests (merged via PR #1, tagged `phase-2`).
- **Phase 3:** Native Android keyboard — `ManglishInputMethod` (`InputMethodService`), `manglish_method.xml`, `KeyboardState`/`KeyboardLayout`, lightweight native View `ManglishKeyboardView`, light/dark palettes, repeat-on-hold Backspace, real mic permission handoff, unit tests (merged via PR #2 `623c137`, including `skills/`, `rules/`, `tests/`, and `docs/MASTER_AI_DEVELOPMENT_QA_PROMPT.md`).
- **Phase 4:** Editor session tracking (`EditorSessionManager`), sensitive/action classifier (`EditorClassifier`), grapheme-safe deletion (`UnicodeTextHelper`), balanced batch-edit gateway (`TextInsertionGateway`), API 36 gesture-bar bottom inset fix verified on `Manglish_API36` emulator (`phase-4-safe-insertion`, commit `879db0d`).
- **Phase 5:**
  - `SpeechState.kt`: provider-neutral `SpeechError`, `SpeechEngineState` (`Idle`, `Listening`, `Processing`, `PartialResult`, `FinalResult`, `Error` bound to `sessionId`), and pure Kotlin `SpeechErrorMapper`.
  - `SpeechSessionGuard.kt`: thread-safe generation token guard preventing duplicate terminal callbacks and discarding stale results after stop, cancel, or editor focus changes.
  - `SpeechEngine.kt`: provider-neutral recognition interface (`ml-IN` default locale, availability & on-device checks, `start`/`stop`/`cancel`/`release`).
  - `AndroidSpeechEngine.kt`: Android `SpeechRecognizer` adapter (main-thread dispatch, `RECORD_AUDIO` flow, honest API 31+ on-device check, zero text/audio logging, full `destroy()` cleanup on release).
  - `AndroidManifest.xml`: added `<queries>` entry for `android.speech.RecognitionService` (required for Android 11+ package visibility).
  - `ManglishKeyboardView`: added `VoiceButtonState` (`IDLE` teal **Speak**, `LISTENING` crimson **Stop**, `PROCESSING` muted **Wait…**) plus `keyboard_key_stop_bg.xml` and dark/light stop colors.
  - `ManglishInputMethod`: wired Speak/Stop/Processing state machine, cancels active speech on `onStartInput`, `onStartInputView`, `onFinishInputView`, `onFinishInput`, and `onWindowHidden`, releases recognizer on `onDestroy`. Final result does **not** insert raw Malayalam (transliteration & insertion connect in Phases 6–7).
  - Added 6 JVM unit tests (`SpeechSessionGuardTest`, `SpeechErrorMapperTest`).

## Pending Features

- Phases 6–15 (starting with **Phase 6 — Malayalam-to-Manglish transliteration**: deterministic rule-based engine covering vowels, consonants, dependent signs, chillus, conjuncts, punctuation, and mixed English).
- Physical-device verification of live Malayalam (`ml-IN`) speech recognition accuracy and on-device model availability.

## Files Created (Phase 5)

- `app/src/main/java/com/manglishvoice/speech/SpeechState.kt`
- `app/src/main/java/com/manglishvoice/speech/SpeechSessionGuard.kt`
- `app/src/main/java/com/manglishvoice/speech/SpeechEngine.kt`
- `app/src/main/java/com/manglishvoice/speech/AndroidSpeechEngine.kt`
- `app/src/main/res/drawable/keyboard_key_stop_bg.xml`
- `app/src/test/java/com/manglishvoice/speech/SpeechSessionGuardTest.kt`
- `app/src/test/java/com/manglishvoice/speech/SpeechErrorMapperTest.kt`

## Files Modified (Phase 5)

- `app/src/main/AndroidManifest.xml`
- `app/src/main/java/com/manglishvoice/keyboard/ManglishInputMethod.kt`
- `app/src/main/java/com/manglishvoice/keyboard/ManglishKeyboardView.kt`
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values-night/colors.xml`
- `app/src/main/res/values/strings.xml`
- `PROJECT_STATUS.md`
- `docs/DEVELOPMENT_ROADMAP.md`
- `README.md`

## Build Status

- **PASS:** `./gradlew assembleDebug testDebugUnitTest --offline` succeeded in 8s (41 actionable tasks: 20 executed, 21 up-to-date).
  - Output APK: `app/build/outputs/apk/debug/app-debug.apk` (9.5 MB)

## Test Status

- **PASS (JVM unit tests):** `testDebugUnitTest` — **34 tests, 0 failures, 0 errors, 0 skipped**:
  - `AppConfigTest` (2 tests)
  - `SetupStatusTest` (3 tests)
  - `AppDestinationTest` (1 test)
  - `SystemSetupHelperTest` (2 tests)
  - `KeyboardStateTest` (4 tests)
  - `EditorSessionManagerTest` (3 tests)
  - `EditorClassifierTest` (4 tests)
  - `UnicodeTextHelperTest` (4 tests)
  - `TextInsertionGatewayTest` (5 tests)
  - `SpeechSessionGuardTest` (4 tests)
  - `SpeechErrorMapperTest` (2 tests)
- **PASS (Android 16 / API 36 emulator `Manglish_API36`, Phases 2–4 verified):**
  - App launch, `Home` / `History` / `Settings` / `Microphone permission` screens, live checklist sync, IME registration/binding, alpha typing (`hi` → backspace `h`), `Shift` + `a` + `?123` + `1` (`A1`), Speak-without-permission launch to mic onboarding, and edge-to-edge gesture-bar clearance verified with zero `AndroidRuntime:E` crashes.
- **PASS (Physical device — Samsung Galaxy M35 5G `SM_M356B`, Android 16 / API 36, Phase 5 verified):**
  - Debug APK installed (`Success`) and `MainActivity` launched cleanly in dark mode.
  - System recognition providers detected via `<queries>`: `com.google.android.tts` (`GoogleTTSRecognitionService`, active default), `com.google.android.as` (`AiAiSpeechRecognitionService`), `com.samsung.android.bixby.agent`.
  - Dark-mode keyboard rendered cleanly inside Samsung Settings Search with zero 3-button nav-bar overlap.
  - Live **Speak** tap started `GoogleTTSRecognitionService` with `locale: ml-IN`, opened microphone (green privacy indicator visible), displayed **`Listening (ml-IN)…`** and coral **`Stop`** button.
  - Live **Stop** tap stopped listening, released microphone (green dot cleared), fired `onEndRecognitionSession`, reset button to **`Speak`**, and displayed **`Speech captured (Manglish arrives in Phase 6)`** without inserting raw Malayalam.
  - Keyboard hide (`KEYCODE_BACK`) while listening triggered clean `RecognitionService#onDestroy` with zero `AndroidRuntime:E` crashes.
  - **Airplane-mode offline error UI verified:** With airplane mode enabled, tapping **Speak** failed cleanly with `net::ERR_INTERNET_DISCONNECTED`, released the microphone, reset the button to **`Speak`**, displayed **`Network unavailable for speech`**, and auto-reset the status message after 2.5s. Airplane mode was restored OFF immediately afterwards.
- **Not Tested (device/emulator):** Consented spoken Malayalam utterance accuracy benchmark (WER — requires a human speaking Malayalam into the mic; best measured once Phases 6–7 display/insert Manglish text) and third-party app password-field voice dimming UI check.

## Known Issues & Environment Notes

1. **Real-device offline speech finding (for Phase 10):** On the Samsung Galaxy M35 5G (`SM_M356B`), `GoogleTTSRecognitionService` logged `SodaSpeechRecognizer: Failed to get language pack of required locale: error 12` while online `NetworkSpeechRecognizer` worked. Do **not** claim offline Malayalam recognition is available until a local model or language pack is verified in airplane mode.
2. Emulator `Manglish_API36` (Android 16 / API 36) is configured; remember `adb shell settings put secure show_ime_with_hard_keyboard 1` when booting with `hw.keyboard=yes`.
3. Heavy dependencies (`Hilt`, `Room`, `DataStore`, `Retrofit/OkHttp`, `navigation-compose`) remain intentionally deferred until needed.

## Git Status & Workflow

- **Repository:** `https://github.com/Nihalnazar123/ManglishVoice` (SSH remote `origin`, default branch `main`).
- **Merged on `origin/main`:** `phase-0`, `phase-1`, `phase-2` (PR #1), `phase-3-keyboard` (PR #2 `623c137`).
- **Active branch chain:** `phase-4-safe-insertion` (`879db0d`, pushed) → `phase-5-speech-recognition` (uncommitted, ready for review/commit).

## Next Phase

- **Phase 6 — Malayalam-to-Manglish transliteration** (pending user approval):
  - Deterministic rule-based `MalayalamTransliterator` covering vowels, consonants, dependent signs, chillus, conjuncts, anusvara, visarga, punctuation, numerals, and mixed English.
  - Comprehensive unit-test corpus including `നാളെ ഞാൻ ഓഫീസിൽ വരും` → `Naale njan office-il varum`.

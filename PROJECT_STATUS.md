# Project Status — Manglish Voice

**Last updated:** 2026-12-30  
**Current phase:** Phase 7 — End-to-end voice-to-Manglish flow (**Completed on branch `phase-7-end-to-end`**, ready for live spoken device test before Phase 8)

## Completed Features

- **Phase 0:** Environment inspection, toolchain compatibility matrix, architecture docs, roadmap, QA plan/test cases, security/privacy review, and release checklist (`phase-0`).
- **Phase 1:** Native Kotlin + Jetpack Compose project (`com.manglishvoice`), Gradle `8.11.1`, AGP `8.9.1`, Kotlin `2.0.21`, Material 3 theme, launcher icons, minimal `HomeScreen`, `AppConfig` + `AppConfigTest` (`phase-1`).
- **Phase 2:** Main UI & onboarding — bottom navigation (`Home`, `History`, `Settings`), live setup checklist, Enable Keyboard / Select Keyboard / Microphone Permission screens, Settings skeleton, History placeholder, `RECORD_AUDIO` permission, unit tests (merged via PR #1, tagged `phase-2`).
- **Phase 3:** Native Android keyboard — `ManglishInputMethod` (`InputMethodService`), `manglish_method.xml`, `KeyboardState`/`KeyboardLayout`, lightweight native View `ManglishKeyboardView`, light/dark palettes, repeat-on-hold Backspace, real mic permission handoff, unit tests (merged via PR #2 `623c137`, including `skills/`, `rules/`, `tests/`, and `docs/MASTER_AI_DEVELOPMENT_QA_PROMPT.md`).
- **Phase 4:** Editor session tracking (`EditorSessionManager`), sensitive/action classifier (`EditorClassifier`), grapheme-safe deletion (`UnicodeTextHelper`), balanced batch-edit gateway (`TextInsertionGateway`), API 36 gesture-bar bottom inset fix verified on `Manglish_API36` emulator (`phase-4-safe-insertion`, commit `879db0d`).
- **Phase 5:** Provider-neutral `SpeechEngine`, `SpeechSessionGuard`, `SpeechErrorMapper`, `AndroidSpeechEngine` (`ml-IN`), `<queries>` entry, Speak/Stop/Processing UI, unit tests + verified live on Samsung Galaxy M35 5G (`SM_M356B`, Android 16) including airplane-mode offline error UI (merged via PR #3 `c977e2a`).
- **Phase 6:** Pure Kotlin `Transliterator`, `MalayalamCharacterTable`, `MalayalamTransliterator` (vowels, consonants, matras, chillus, 24 conjuncts, word-final virama, intervocalic `ട` → `d`), 10 unit tests + live SM_M356B regression pass (`phase-6-transliteration`, commit `3b41cbb`).
- **Phase 7:**
  - `ManglishPipeline.kt`: pure Kotlin pipeline converting Malayalam transcripts into `PipelineResult(malayalamText, manglishText)` plus `formatForInsertion()` smart leading-space helper (zero English translation, zero text logging).
  - `ManglishInputMethod`: wired `SpeechEngineState.FinalResult` → `ManglishPipeline.process()` → `commitVoiceText()` (`TextInsertionGateway`) directly into the active text field with zero clipboard or confirmation screen.
  - Updated Home status badge/copy and added `kb_speech_inserted_notice` / `kb_speech_err_insert` strings.
  - Added 4 JVM unit tests in `ManglishPipelineTest.kt`.

## Pending Features

- Phases 8–15 (starting with **Phase 8 — Automatic Manglish correction**: optional, conservative `ManglishCorrector` interface, opt-in/out preference, fail-open fallback to raw transliteration).
- Live human-spoken Malayalam → Manglish end-to-end test & initial WER check on the unlocked Samsung Galaxy M35 5G.

## Files Created (Phase 7)

- `app/src/main/java/com/manglishvoice/transliteration/ManglishPipeline.kt`
- `app/src/test/java/com/manglishvoice/transliteration/ManglishPipelineTest.kt`

## Files Modified (Phase 7)

- `app/src/main/java/com/manglishvoice/keyboard/ManglishInputMethod.kt`
- `app/src/main/res/values/strings.xml`
- `PROJECT_STATUS.md`
- `docs/DEVELOPMENT_ROADMAP.md`
- `README.md`

## Build Status

- **PASS:** `./gradlew assembleDebug testDebugUnitTest --offline` succeeded in 2s (41 actionable tasks: 14 executed, 27 up-to-date).
  - Output APK: `app/build/outputs/apk/debug/app-debug.apk` (9.5 MB)

## Test Status

- **PASS (JVM unit tests):** `testDebugUnitTest` — **48 tests, 0 failures, 0 errors, 0 skipped**:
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
  - `MalayalamTransliteratorTest` (10 tests)
  - `ManglishPipelineTest` (4 tests)
- **PASS (Android 16 / API 36 emulator `Manglish_API36`, Phases 2–4 verified):**
  - App launch, `Home` / `History` / `Settings` / `Microphone permission` screens, live checklist sync, IME registration/binding, alpha typing (`hi` → backspace `h`), `Shift` + `a` + `?123` + `1` (`A1`), Speak-without-permission launch to mic onboarding, and edge-to-edge gesture-bar clearance verified with zero `AndroidRuntime:E` crashes.
- **PASS (Physical device — Samsung Galaxy M35 5G `SM_M356B`, Android 16 / API 36, Phase 7 live end-to-end verified):**
  - Home screen verified (`Phase 7 · End-to-End Voice Active`, `3 of 3 steps complete`, `Review setup`).
  - Light-mode and dark-mode keyboard verified with 3-button nav-bar clearance and zero `AndroidRuntime:E` crashes.
  - Owner executed live **Speak → Malayalam speech → Stop → direct Manglish insertion** on the device: output confirmed accurate overall, with a subset of words noted for optimization (addressed by **Phase 8 — Automatic Manglish correction**).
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
- **Merged on `origin/main`:** `phase-0`, `phase-1`, `phase-2` (PR #1), `phase-3-keyboard` (PR #2 `623c137`), `phase-5-speech-recognition` (PR #3 `c977e2a`, includes Phase 4 `879db0d` & Phase 5 `d303f21`).
- **Active branch chain:** `phase-6-transliteration` (`3b41cbb`, pushed) → `phase-7-end-to-end` (uncommitted).

## Next Phase

- **Phase 8 — Automatic Manglish correction** (pending user approval):
  - `ManglishCorrector` interface, conservative rules, optional toggle, fail-open fallback to raw transliteration.

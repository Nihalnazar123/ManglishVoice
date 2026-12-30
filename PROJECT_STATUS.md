# Project Status — Manglish Voice

**Last updated:** 2026-12-30  
**Current phase:** **v2.0 Smart Keyboard (`v0.2.0`) — Phases 1–4 Complete** on branch `v2-smart-bilingual-suggestions`

## Completed Features

- **Phase 0:** Environment inspection, toolchain compatibility matrix, architecture docs, roadmap, QA plan/test cases, security/privacy review, and release checklist (`phase-0`).
- **Phase 1:** Native Kotlin + Jetpack Compose project (`com.manglishvoice`), Gradle `8.11.1`, AGP `8.9.1`, Kotlin `2.0.21`, Material 3 theme, launcher icons, minimal `HomeScreen`, `AppConfig` + `AppConfigTest` (`phase-1`).
- **Phase 2:** Main UI & onboarding — bottom navigation (`Home`, `History`, `Settings`), live setup checklist, Enable Keyboard / Select Keyboard / Microphone Permission screens, Settings skeleton, History placeholder, `RECORD_AUDIO` permission, unit tests (merged via PR #1, tagged `phase-2`).
- **Phase 3:** Native Android keyboard — `ManglishInputMethod` (`InputMethodService`), `manglish_method.xml`, `KeyboardState`/`KeyboardLayout`, lightweight native View `ManglishKeyboardView`, light/dark palettes, repeat-on-hold Backspace, real mic permission handoff, unit tests (merged via PR #2 `623c137`, including `skills/`, `rules/`, `tests/`, and `docs/MASTER_AI_DEVELOPMENT_QA_PROMPT.md`).
- **Phase 4:** Editor session tracking (`EditorSessionManager`), sensitive/action classifier (`EditorClassifier`), grapheme-safe deletion (`UnicodeTextHelper`), balanced batch-edit gateway (`TextInsertionGateway`), API 36 gesture-bar bottom inset fix verified on `Manglish_API36` emulator (`phase-4-safe-insertion`, commit `879db0d`).
- **Phase 5:** Provider-neutral `SpeechEngine`, `SpeechSessionGuard`, `SpeechErrorMapper`, `AndroidSpeechEngine` (`ml-IN`), `<queries>` entry, Speak/Stop/Processing UI, unit tests + verified live on Samsung Galaxy M35 5G (`SM_M356B`, Android 16) including airplane-mode offline error UI (merged via PR #3 `c977e2a`).
- **Phase 6:** Pure Kotlin `Transliterator`, `MalayalamCharacterTable`, `MalayalamTransliterator` (vowels, consonants, matras, chillus, 24 conjuncts, word-final virama, intervocalic `ട` → `d`), 10 unit tests + live SM_M356B regression pass (`phase-6-transliteration`, commit `3b41cbb`).
- **Phase 7:** `ManglishPipeline` wired `SpeechEngineState.FinalResult` → `MalayalamTransliterator` → `TextInsertionGateway.commitText()` with smart leading-space formatting; 48/48 tests + live spoken Malayalam → Manglish test verified accurate on `SM_M356B` (`phase-7-end-to-end`, commit `9071328`).
- **Phase 8:** `ManglishCorrector`, offline `ConservativeManglishCorrector`, opt-in pipeline integration with fail-open fallback, 70-entry `tests/data/manglish_corpus.csv` (`phase-8-correction`, commit `7764089`).
- **Phase 9:** Optional FastAPI backend (`GET /health`, `POST /v1/manglish/convert`), constant-time `X-API-Key`, rate limiter, HTTPS-only `RemoteApiConfig`, 9/9 pytest + 57/57 Android tests (`phase-9-backend-api`, commit `58ba14f`).
- **Phase 10:** Offline Malayalam ASR evaluation (`docs/OFFLINE_SPEECH_EVALUATION.md`), `RecognitionMode` + honest `SpeechModeRouter`, API 33+ `checkOfflineSupport()`/`requestOfflineModelDownload()`, and live Settings wiring (`phase-10-offline-speech`, commits `3c71a0d`, `2d8ae59`).
- **Phase 11:** `HistoryModels`, parameterized `SqliteHistoryRepository` (zero raw audio), live `HistoryScreen` (edit/copy/share/delete/clear-all), and live Settings privacy controls (`phase-11-history`, commit `93b2496`).
- **v2 Phases 1–4 (`v0.2.0`, branch `v2-smart-bilingual-suggestions`):**
  - Unified offline bilingual English + Manglish suggestion engine (`BilingualSuggestionEngine`, `BilingualDictionary`, `SuggestionModels`, `WordContextHelper`).
  - Atomic composing/word replacement (`TextInsertionGateway.replaceWordBeforeCursor`) + `onUpdateSelection` tracking + sensitive-field suppression.
  - Single horizontally scrollable suggestion strip beside persistent **Speak** button + explicit **Cancel** & **Stop** during voice mode.
  - Live **Bilingual suggestions** ON/OFF toggle in Settings (`AppPreferences`, `SettingsScreen`), version bumped to `0.2.0` (`versionCode 2`).
  - Full QA report in `docs/V2_SMART_KEYBOARD_QA_REPORT.md` (`71/71` unit tests pass, `lintVitalRelease` clean, `app-release-unsigned.apk` `6.4M`, `v0.2.0` Settings verified on `SM_M356B`).
- **v3 Phases 1–4 (TinyASR offline Malayalam, branch `v3-tinyasr-offline`):**
  - Verified Apache-2.0 licenses on `dkaraush/tinyasr` (`c2e03f2`) and `TelegramMessenger/TinyASR` (`ta-te-kn-ml.tzf.gz` + `silero_vad.onnx.gz`).
  - Cross-compiled `libtinyasr.a` + 16 KB page-aligned `libtinyasr_jni.so` (`arm64-v8a` `1.9 MB`, `x86_64` `2.3 MB`).
  - Implemented `TinyAsrSpeechEngine`, `TinyAsrModelManager` (HTTPS-only + pinned SHA-256 verification + atomic extract), Settings UI download/delete controls, and `SpeechModeRouter` wiring (no silent online fallback in `OFFLINE` mode).
  - Verified end-to-end on `SM_M356B` (Android 16 / API 36): `83/83` unit tests pass, airplane-mode offline voice-to-Manglish working cleanly (+44 MB PSS, zero crashes), and live spoken Malayalam confirmed accurate by owner (`docs/V3_TINYASR_OFFLINE_QA_REPORT.md`).

## Pending Features

- External production signing keystore setup (before Play Store distribution) and optional expansion of `tests/data/manglish_corpus.csv` / offline `ml-IN` pack verification.

## Files Created (Phases 12–15)

- `docs/FINAL_QA_SECURITY_REPORT.md`

## Files Modified (Phases 12–15)

- `app/src/main/java/com/manglishvoice/ui/settings/SettingsScreen.kt`
- `app/src/main/res/values/strings.xml`
- `PROJECT_STATUS.md`
- `docs/DEVELOPMENT_ROADMAP.md`
- `README.md`

## Build Status

- **PASS (Debug & Release):** `./gradlew testDebugUnitTest assembleDebug assembleRelease` succeeded in 24s (`lintVitalRelease` passed).
  - `app/build/outputs/apk/debug/app-debug.apk` (`9.5M`)
  - `app/build/outputs/apk/release/app-release-unsigned.apk` (`6.4M`)
- **PASS (Backend pytest):** `PYTHONPATH=backend python3 -m pytest backend/tests -v` — **9/9 pass**.
- **PASS (Android JVM unit tests):** **63/63 pass**.
- **PASS (Physical device — Samsung Galaxy M35 5G `SM_M356B`, Android 16 / API 36, Phase 8 regression verified):**
  - Debug APK installed (`Success`), `MainActivity` launched (PID `3840`), `ManglishInputMethod` bound (`mActive=true`, `mIsInputViewShown=true`), Speak/Stop + `NO_SPEECH_DETECTED` mic release verified with zero `AndroidRuntime:E` crashes.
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
- **Active branch chain:** `phase-11-history` (`93b2496`, pushed) → `phase-12-to-15-qa-release` (uncommitted).

## Release Readiness

- Release candidate `v0.1.0` verified (`app-release-unsigned.apk`, `6.4M`, `63/63` Android tests, `9/9` backend pytest, `lintVitalRelease` clean, security audit clean). Sign with an external release keystore before publishing.

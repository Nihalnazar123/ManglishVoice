# Project Status — Manglish Voice

**Last updated:** 2026-12-24  
**Current phase:** Phase 4 — Keyboard lifecycle & safe text insertion (**Completed on branch `phase-4-safe-insertion`**, ready for review/merge before Phase 5)

## Completed Features

- **Phase 0:** Environment inspection, toolchain compatibility matrix, architecture docs, roadmap, QA plan/test cases, security/privacy review, and release checklist (`phase-0`).
- **Phase 1:** Native Kotlin + Jetpack Compose project (`com.manglishvoice`), Gradle `8.11.1`, AGP `8.9.1`, Kotlin `2.0.21`, Material 3 theme, launcher icons, minimal `HomeScreen`, `AppConfig` + `AppConfigTest` (`phase-1`).
- **Phase 2:** Main UI & onboarding — bottom navigation (`Home`, `History`, `Settings`), live setup checklist, Enable Keyboard / Select Keyboard / Microphone Permission screens, Settings skeleton, History placeholder, `RECORD_AUDIO` permission, unit tests (merged via PR #1, tagged `phase-2`).
- **Phase 3:** Native Android keyboard — `ManglishInputMethod` (`InputMethodService`), `manglish_method.xml`, `KeyboardState`/`KeyboardLayout`, lightweight native View `ManglishKeyboardView`, light/dark palettes, repeat-on-hold Backspace, real mic permission handoff, unit tests (merged via PR #2 `623c137`, including `skills/`, `rules/`, `tests/`, and `docs/MASTER_AI_DEVELOPMENT_QA_PROMPT.md`).
- **Phase 4:**
  - `EditorSessionManager` & `EditorSession`: thread-safe incrementing editor session tracking with explicit invalidation across `onFinishInputView`, `onFinishInput`, `onWindowHidden`, and `onDestroy`.
  - `EditorClassifier`: pure Kotlin sensitive/password `EditorInfo.inputType` detection (`PASSWORD`, `VISIBLE_PASSWORD`, `WEB_PASSWORD`, `NUMBER_PASSWORD`) and `EditorAction` resolution (`NEWLINE`, `GO`, `SEARCH`, `SEND`, `NEXT`, `DONE`, `CUSTOM`, `NONE`) respecting `TYPE_TEXT_FLAG_MULTI_LINE` and `IME_FLAG_NO_ENTER_ACTION`.
  - `UnicodeTextHelper`: grapheme-cluster-safe backward deletion length calculation across ASCII, surrogate-pair emoji, ZWJ emoji sequences, and Malayalam combining vowel/virama/conjunct characters.
  - `TextInsertionGateway` + `EditorConnection`/`InputConnectionAdapter`: revalidates session ID and non-null connection immediately before editing, wraps edits in `beginBatchEdit()` / `endBatchEdit()` inside `try / finally`, handles exceptions safely, and never logs user text.
  - `ManglishInputMethod` updated with full lifecycle hooks, `commitVoiceText(sessionId, text)` for future Phase 5/7 integration, sensitive-field voice blocking, and explicit editor-action handling.
  - `ManglishKeyboardView.setVoiceEnabled(enabled)` dims/disables the **Speak** button and updates accessibility description in password/sensitive fields.
  - Updated Home status copy and added `kb_mic_disabled_sensitive` string.
  - Added 16 new JVM unit tests across 4 test classes (`EditorSessionManagerTest`, `EditorClassifierTest`, `UnicodeTextHelperTest`, `TextInsertionGatewayTest`).

## Pending Features

- Phases 5–15 (starting with **Phase 5 — Malayalam speech recognition**: `SpeechEngine` interface, `AndroidSpeechEngine` for `ml-IN`, start/stop/cancel/release, error handling).
- On-device/emulator verification of keyboard enable/select, typing, Enter actions, app/field switching, and password-field voice blocking (no AVD configured / no physical device attached).

## Files Created (Phase 4)

- `app/src/main/java/com/manglishvoice/keyboard/EditorSessionManager.kt`
- `app/src/main/java/com/manglishvoice/keyboard/EditorClassifier.kt`
- `app/src/main/java/com/manglishvoice/keyboard/UnicodeTextHelper.kt`
- `app/src/main/java/com/manglishvoice/keyboard/TextInsertionGateway.kt`
- `app/src/test/java/com/manglishvoice/keyboard/EditorSessionManagerTest.kt`
- `app/src/test/java/com/manglishvoice/keyboard/EditorClassifierTest.kt`
- `app/src/test/java/com/manglishvoice/keyboard/UnicodeTextHelperTest.kt`
- `app/src/test/java/com/manglishvoice/keyboard/TextInsertionGatewayTest.kt`

## Files Modified (Phase 4)

- `app/src/main/java/com/manglishvoice/keyboard/ManglishInputMethod.kt`
- `app/src/main/java/com/manglishvoice/keyboard/ManglishKeyboardView.kt`
- `app/src/main/res/values/strings.xml`
- `PROJECT_STATUS.md`
- `docs/DEVELOPMENT_ROADMAP.md`
- `README.md`

## Build Status

- **PASS:** `./gradlew assembleDebug testDebugUnitTest --offline` succeeded in 4s (41 actionable tasks: 14 executed, 27 up-to-date).
  - Output APK: `app/build/outputs/apk/debug/app-debug.apk` (9.5 MB)

## Test Status

- **PASS (JVM unit tests):** `testDebugUnitTest` — **28 tests, 0 failures, 0 errors, 0 skipped**:
  - `AppConfigTest` (2 tests)
  - `SetupStatusTest` (3 tests)
  - `AppDestinationTest` (1 test)
  - `SystemSetupHelperTest` (2 tests)
  - `KeyboardStateTest` (4 tests)
  - `EditorSessionManagerTest` (3 tests)
  - `EditorClassifierTest` (4 tests)
  - `UnicodeTextHelperTest` (4 tests)
  - `TextInsertionGatewayTest` (5 tests)
- **PASS (Android 16 / API 36 emulator `Manglish_API36`):**
  - Debug APK installed (`Success`) and `MainActivity` launched with zero `AndroidRuntime:E` crashes.
  - `ManglishInputMethod` registered with `BIND_INPUT_METHOD`, enabled, selected as active keyboard, and bound (`mActive=true mCurImeId=com.manglishvoice/.keyboard.ManglishInputMethod`).
  - Companion app Home UI verified: `Phase 4 · Safe Insertion Ready`, `2 of 3 steps complete` (`Enable keyboard: Done`, `Select keyboard: Done`).
  - Soft keyboard rendered inside Android Settings Search (`com.google.android.settings.intelligence`, `mIsInputViewShown=true`, `mViewsCreated=true`).
  - Live typing verified (`h`, `i` → `"hi"`) and Backspace verified (`"hi"` → `"h"`), zero crashes.
  - **Edge-to-edge gesture-bar inset fix verified:** Applied `WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.mandatorySystemGestures()` (with `navigation_bar_height` fallback) in `ManglishKeyboardView`; fresh Android 16 screenshot confirms the Spacebar row sits cleanly above the gesture pill with zero overlap.
- **Not Tested (device/emulator):** Third-party app password-field voice blocking UI check, multi-app rapid focus-switch stress test, Enter/Send/Search across chat apps, and Malayalam/ZWJ emoji live deletion in an editor have not yet been executed on device.

## Known Issues & Environment Notes

1. Emulator `Manglish_API36` (Android 16 / API 36, `google_apis_playstore/x86_64`) is now created and ready. An existing `Pixel_7` AVD was also found in `~/.android/avd`.
2. Note: in emulators with `hw.keyboard=yes`, run `adb shell settings put secure show_ime_with_hard_keyboard 1` so Android displays the soft keyboard.
3. Heavy dependencies (`Hilt`, `Room`, `DataStore`, `Retrofit/OkHttp`, `navigation-compose`) remain intentionally deferred until needed.

## Git Status & Workflow

- **Repository:** `https://github.com/Nihalnazar123/ManglishVoice` (SSH remote `origin`, default branch `main`).
- **Merged on `origin/main`:**
  - `phase-0` (`5386562`)
  - `phase-1` (`2177652`)
  - `phase-2` (`b4fc80b`, PR #1 merged)
  - `phase-3-keyboard` (`623c137`, PR #2 merged, includes `skills/`, `rules/`, `tests/`, and `docs/MASTER_AI_DEVELOPMENT_QA_PROMPT.md`)
- **Active branch:** `phase-4-safe-insertion` (branched from `phase-3-keyboard`).

## Next Phase

- **Phase 5 — Malayalam speech recognition** (pending user approval):
  - `SpeechEngine` provider-neutral interface + `AndroidSpeechEngine` (`ml-IN`).
  - Explicit states (`Idle`, `Listening`, `Processing`, `Error`), session token binding to `EditorSessionManager`, start/stop/cancel/release lifecycle.
  - Permission, recognizer availability, no-speech, timeout, and network-error handling.

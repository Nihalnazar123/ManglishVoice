# Project Status — Manglish Voice

**Last updated:** 2026-12-24  
**Current phase:** Phase 3 — Native Android keyboard (**Completed on branch `phase-3-keyboard`**, PR ready for review/merge before Phase 4)

## Completed Features

- **Phase 0:** Environment inspection, toolchain compatibility matrix, architecture docs, roadmap, QA plan/test cases, security/privacy review, and release checklist (`phase-0`).
- **Phase 1:** Native Kotlin + Jetpack Compose project (`com.manglishvoice`), Gradle `8.11.1`, AGP `8.9.1`, Kotlin `2.0.21`, Material 3 theme, launcher icons, minimal `HomeScreen`, `AppConfig` + `AppConfigTest` (`phase-1`).
- **Phase 2:** Main UI & onboarding — bottom navigation (`Home`, `History`, `Settings`), live setup checklist, Enable Keyboard / Select Keyboard / Microphone Permission screens, Settings skeleton, History placeholder, `RECORD_AUDIO` permission, unit tests (merged via PR #1, tagged `phase-2`).
- **Phase 3:**
  - `ManglishInputMethod` extending `InputMethodService`, registered in `AndroidManifest.xml` with `android.permission.BIND_INPUT_METHOD` and `res/xml/manglish_method.xml` subtypes (`en_US` Manglish keyboard, `ml_IN` voice).
  - Pure Kotlin `KeyboardState` & `KeyboardLayout` (ALPHA / SYMBOLS toggle, Shift OFF/ON/LOCKED with single-shot auto-release).
  - Lightweight native Android View `ManglishKeyboardView` (no Compose overhead inside IME) with toolbar, teal **Speak** microphone pill button, QWERTY & symbols rows, repeat-on-hold Backspace, Space, comma/period, and Enter/editor action handling.
  - Light and dark mode keyboard palettes matching the app's teal theme (`values/colors.xml`, `values-night/colors.xml`), selector drawables, and vector icons (`ic_backspace`, `ic_shift`, `ic_enter`).
  - Real mic permission handoff: tapping **Speak** without `RECORD_AUDIO` launches `MainActivity` with `EXTRA_OPEN_MIC_PERMISSION`; with permission granted it honestly reports that voice input arrives in Phase 5.
  - Updated Home/onboarding copy to reflect that the system IME is now registered.
  - Unit tests in `KeyboardStateTest`.

## Pending Features

- Phases 4–15 (starting with **Phase 4 — Safe text insertion & lifecycle**: editor session tracking, stale-result guard, null `InputConnection` safety, editor actions, sensitive-field blocking, Unicode grapheme backspace).
- On-device/emulator keyboard enable/typing/switch verification (no AVD created yet / no physical device attached).

## Files Created (Phase 3)

- `app/src/main/java/com/manglishvoice/keyboard/KeyboardState.kt`
- `app/src/main/java/com/manglishvoice/keyboard/ManglishKeyboardView.kt`
- `app/src/main/java/com/manglishvoice/keyboard/ManglishInputMethod.kt`
- `app/src/main/res/xml/manglish_method.xml`
- `app/src/main/res/values-night/colors.xml`
- `app/src/main/res/drawable/keyboard_key_bg.xml`
- `app/src/main/res/drawable/keyboard_key_special_bg.xml`
- `app/src/main/res/drawable/keyboard_key_mic_bg.xml`
- `app/src/main/res/drawable/ic_backspace.xml`
- `app/src/main/res/drawable/ic_shift.xml`
- `app/src/main/res/drawable/ic_enter.xml`
- `app/src/test/java/com/manglishvoice/keyboard/KeyboardStateTest.kt`

## Files Modified (Phase 3)

- `app/src/main/AndroidManifest.xml` (registered `ManglishInputMethod` with `BIND_INPUT_METHOD`)
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values/strings.xml` (keyboard strings + escaped `\?123` + updated IME-registered onboarding notes)
- `PROJECT_STATUS.md`
- `docs/DEVELOPMENT_ROADMAP.md`
- `README.md`

## Build Status

- **PASS:** `./gradlew assembleDebug testDebugUnitTest` succeeded in 3s (41 actionable tasks: 17 executed, 24 up-to-date).
  - Output APK: `app/build/outputs/apk/debug/app-debug.apk` (9.5 MB)
- **Fixed during Phase 3 build:** Escaped leading `?` in `kb_key_symbols` (`\?123`) so AAPT2 does not treat it as an attribute reference.

## Test Status

- **PASS (JVM unit tests):** `testDebugUnitTest` — **12 tests, 0 failures, 0 errors, 0 skipped**:
  - `AppConfigTest` (2 tests)
  - `SetupStatusTest` (3 tests)
  - `AppDestinationTest` (1 test)
  - `SystemSetupHelperTest` (2 tests)
  - `KeyboardStateTest` (4 tests)
- **Not Tested (device/emulator):** Enabling/selecting the keyboard, typing into apps, repeat-backspace, and mic-button permission launch have not been tested on a physical device/emulator yet.
- Mandatory QA matrix in `docs/TEST_CASES.md` remains `Not Tested`.

## Known Issues & Environment Notes

1. No AVD is currently configured in `~/.android/avd` (only `android-36/google_apis_playstore/x86_64` system image is present).
2. Heavy dependencies (`Hilt`, `Room`, `DataStore`, `Retrofit/OkHttp`, `navigation-compose`) are intentionally deferred/avoided until needed.

## Git Status & Workflow

- **Repository:** `https://github.com/Nihalnazar123/ManglishVoice` (public, SSH remote `origin`, default branch `main`).
- **Completed tags & commits on `main`:**
  - `phase-0` (`5386562`) — Phase 0 planning docs and `.gitignore`.
  - `phase-1` (`2177652`) — Phase 1 Android project setup.
  - `phase-2` (`b4fc80b`) — Phase 2 main UI & onboarding (PR #1 merged).
- **Active branch:** `phase-3-keyboard` (Phase 3 complete; pushing and opening PR #2 into `main`, then tagging `phase-3` on merge).
- **Per-phase convention:**
  - Create a branch for each phase (`phase-<n>-<slug>`) from `main`.
  - Commit logically with conventional commit messages.
  - Push the phase branch and open a Pull Request into `main`.
  - After verification and merge into `main`, tag the merge commit as `phase-<n>` and push tags.

## Next Phase

- **Phase 4 — Safe text insertion & lifecycle** (pending user approval):
  - Editor session tracking (`onStartInput` / `onStartInputView` / `onFinishInput` / `onFinishInputView`).
  - Stale-result guard and null `InputConnection` safety inside `try/finally` batch edits.
  - Sensitive/password `EditorInfo.inputType` detection and voice disabling.
  - Unicode/grapheme-safe backspace helper with unit tests.

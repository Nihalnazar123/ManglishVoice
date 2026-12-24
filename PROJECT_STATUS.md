# Project Status — Manglish Voice

**Last updated:** 2026-12-24  
**Current phase:** Phase 2 — Main UI & Onboarding (**Completed on branch `phase-2-onboarding`**, awaiting user approval/push/PR before Phase 3)

## Completed Features

- **Phase 0:** Environment inspection, toolchain compatibility matrix, architecture docs, roadmap, QA plan/test cases, security/privacy review, and release checklist.
- **Phase 1:** Native Kotlin + Jetpack Compose project (`com.manglishvoice`), Gradle `8.11.1` wrapper, AGP `8.9.1`, Kotlin `2.0.21`, Material 3 theme, launcher icons, minimal `HomeScreen`, `AppConfig` + `AppConfigTest`, planned directory structure.
- **Phase 2:**
  - Type-safe Compose navigation (`MainTab`: Home, History, Settings; `SetupStep`: Enable Keyboard, Select Keyboard, Microphone Permission) with Material 3 `NavigationBar` and proper back-handling (guided flow steps backward; direct entry from Home/Settings returns straight to the caller).
  - Upgraded `HomeScreen` with live setup checklist (`x / 3 steps complete`), refresh button, core transliteration examples (`നാളെ ഞാൻ ഓഫീസിൽ വരും` → `Naale njan office-il varum`, `നിങ്ങൾ എവിടെയാണ്?` → `Ningal evideyaanu?`), and honest current build-scope card.
  - `EnableKeyboardScreen` launching `Settings.ACTION_INPUT_METHOD_SETTINGS` with live `InputMethodManager.enabledInputMethodList` detection and honest Phase 3 IME note.
  - `SelectKeyboardScreen` launching `InputMethodManager.showInputMethodPicker()` with live `Settings.Secure.DEFAULT_INPUT_METHOD` detection refreshing on both `ON_RESUME` and window-focus regain.
  - `MicPermissionScreen` explaining privacy commitments, requesting `RECORD_AUDIO` from `MainActivity` (via `ActivityResultContracts.RequestPermission`), handling permanent denial with an `Open app settings` fallback, and supporting `MainActivity.EXTRA_OPEN_MIC_PERMISSION` for future IME redirection.
  - `SettingsScreen` skeleton linking live setup items and displaying planned preferences honestly disabled with target phase tags (`Phase 8`, `Phase 9`, `Phase 11`), privacy summary, and app metadata.
  - `HistoryScreen` placeholder empty state for Phase 11 Room storage.
  - Vector drawables (`ic_keyboard.xml`, `ic_mic.xml`, `ic_history.xml`) avoiding heavy icon-pack dependencies.
  - Unit tests for `SetupStatus`, `SetupStep` navigation, and `SystemSetupHelper` IME matching.

## Pending Features

- Phases 3–15 (starting with **Phase 3 — Native Android keyboard** / `InputMethodService`).
- On-device/emulator UI & permission flow verification (no AVD created yet / no physical device attached in this environment).

## Files Created (Phase 2)

- `app/src/main/java/com/manglishvoice/domain/model/SetupStatus.kt`
- `app/src/main/java/com/manglishvoice/ui/navigation/AppDestination.kt`
- `app/src/main/java/com/manglishvoice/ui/setup/SystemSetupHelper.kt`
- `app/src/main/java/com/manglishvoice/ui/setup/SetupScreens.kt`
- `app/src/main/java/com/manglishvoice/ui/history/HistoryScreen.kt`
- `app/src/main/java/com/manglishvoice/ui/settings/SettingsScreen.kt`
- `app/src/main/java/com/manglishvoice/ui/ManglishVoiceApp.kt`
- `app/src/main/res/drawable/ic_keyboard.xml`
- `app/src/main/res/drawable/ic_mic.xml`
- `app/src/main/res/drawable/ic_history.xml`
- `app/src/test/java/com/manglishvoice/domain/model/SetupStatusTest.kt`
- `app/src/test/java/com/manglishvoice/ui/navigation/AppDestinationTest.kt`
- `app/src/test/java/com/manglishvoice/ui/setup/SystemSetupHelperTest.kt`

## Files Modified (Phase 2)

- `app/src/main/AndroidManifest.xml` (added `android.permission.RECORD_AUDIO` only)
- `app/src/main/java/com/manglishvoice/MainActivity.kt`
- `app/src/main/java/com/manglishvoice/ui/home/HomeScreen.kt`
- `app/src/main/res/values/strings.xml`
- `PROJECT_STATUS.md`
- `docs/DEVELOPMENT_ROADMAP.md`
- `README.md`

## Build Status

- **PASS:** `./gradlew assembleDebug testDebugUnitTest` succeeded in 7s (41 actionable tasks: 20 executed, 21 up-to-date).
  - Output APK: `app/build/outputs/apk/debug/app-debug.apk` (9.5 MB)
- **PASS:** Gradle `8.11.1` on OpenJDK `17.0.21.1`.

## Test Status

- **PASS (JVM unit tests):** `testDebugUnitTest` — **8 tests, 0 failures, 0 errors, 0 skipped**:
  - `AppConfigTest` (2 tests)
  - `SetupStatusTest` (3 tests)
  - `AppDestinationTest` (1 test)
  - `SystemSetupHelperTest` (2 tests)
- **Not Tested (device/emulator):** Launching `MainActivity`, system settings/picker intents, and runtime `RECORD_AUDIO` prompt have not been executed on a device/emulator yet.
- Mandatory QA matrix in `docs/TEST_CASES.md` remains `Not Tested`.

## Known Issues & Environment Notes

1. Local Git credentials for `git push` are not yet configured on this host, so pushing `main`, tags (`phase-0`, `phase-1`), and `phase-2-onboarding` requires user Git credential setup (SSH or HTTPS PAT).
2. No AVD is currently configured in `~/.android/avd` (only `android-36/google_apis_playstore/x86_64` system image is present).
3. Heavy dependencies (`Hilt`, `Room`, `DataStore`, `Retrofit/OkHttp`, `navigation-compose`) are intentionally deferred/avoided until needed.

## Git Status & Workflow

- **Repository:** `https://github.com/Nihalnazar123/ManglishVoice` (public, remote `origin`, default branch `main`).
- **Ignore rules:** `.kotlin/` added to `.gitignore`.
- **Completed tags & commits on `main`:**
  - `phase-0` (`5386562`) — Phase 0 planning docs and `.gitignore`.
  - `phase-1` (`2177652`) — Phase 1 Android project setup, scaffolding, and updated status/roadmap docs.
- **Active branch:** `phase-2-onboarding` (Phase 2 complete; ready to push and open PR into `main`, then tag `phase-2`).
- **Per-phase convention:**
  - Create a branch for each phase (e.g., `phase-2-onboarding`) from `main`.
  - Commit logically with conventional commit messages.
  - Push the phase branch and open a Pull Request into `main`.
  - After verification and merge into `main`, tag the merge commit as `phase-<n>` and push tags (`git push origin main --tags`).

## Next Phase

- **Phase 3 — Native Android keyboard** (pending user approval):
  - `ManglishInputMethod` (`InputMethodService`), manifest service declaration (`BIND_INPUT_METHOD`), `res/xml/manglish_method.xml`.
  - Lightweight native View QWERTY layout, microphone placeholder button, backspace/space/enter keys.

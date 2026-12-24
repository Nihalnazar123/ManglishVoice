# Project Status — Manglish Voice

**Last updated:** 2026-12-24  
**Current phase:** Phase 1 — Android Project Setup (**Completed**, awaiting user approval to start Phase 2)

## Completed Features

- **Phase 0:** Environment inspection, toolchain compatibility matrix, architecture docs, roadmap, QA plan/test cases, security/privacy review, and release checklist.
- **Phase 1:**
  - Created native Kotlin + Jetpack Compose Android project with package name `com.manglishvoice`.
  - Configured Gradle `8.11.1` wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`), version catalog (`gradle/libs.versions.toml`), AGP `8.9.1`, Kotlin `2.0.21` + Compose Compiler plugin `2.0.21`, `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, Java `17`.
  - Added Material 3 Compose theme (`Color.kt`, `Type.kt`, `Theme.kt`), adaptive launcher icon resources, minimal `AndroidManifest.xml` (no extra permissions yet; `android:allowBackup="false"`), and a minimal Phase 1 `HomeScreen` showing the transliteration example (`നാളെ ഞാൻ ഓഫീസിൽ വരും` → `Naale njan office-il varum`).
  - Created the planned directory structure (`ui/`, `domain/`, `data/`, `speech/`, `transliteration/`, `keyboard/`, `history/`, `backend/`) using `.gitkeep` for upcoming phases without fake placeholder implementations.
  - Added `AppConfig` and unit test `AppConfigTest`.

## Pending Features

- Phases 2–15 (starting with main app UI and onboarding in Phase 2).
- On-device/emulator launch verification of the Phase 1 Home screen (no AVD created yet / no physical device attached in this environment).

## Files Created (Phase 1)

- `.gitignore`
- `local.properties` (gitignored, points to `/home/desktop-08/Android/Sdk`)
- `settings.gradle.kts`
- `build.gradle.kts`
- `gradle.properties`
- `gradle/libs.versions.toml`
- `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, `gradle/wrapper/gradle-wrapper.properties`
- `app/build.gradle.kts`
- `app/proguard-rules.pro`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values/themes.xml`
- `app/src/main/res/drawable/ic_launcher_foreground.xml`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`
- `app/src/main/java/com/manglishvoice/AppConfig.kt`
- `app/src/main/java/com/manglishvoice/MainActivity.kt`
- `app/src/main/java/com/manglishvoice/ui/theme/Color.kt`
- `app/src/main/java/com/manglishvoice/ui/theme/Type.kt`
- `app/src/main/java/com/manglishvoice/ui/theme/Theme.kt`
- `app/src/main/java/com/manglishvoice/ui/home/HomeScreen.kt`
- `app/src/test/java/com/manglishvoice/AppConfigTest.kt`
- `.gitkeep` markers for upcoming package directories under `app/src/main/java/com/manglishvoice/` and `backend/`

## Files Modified

- `PROJECT_STATUS.md`
- `docs/DEVELOPMENT_ROADMAP.md`
- `README.md`

## Build Status

- **PASS:** `assembleDebug` succeeded in 47s (41 actionable tasks).
  - Output APK: `app/build/outputs/apk/debug/app-debug.apk` (9.1 MB)
- **PASS:** `./gradlew --version` verified Gradle `8.11.1` on OpenJDK `17.0.21.1`.
- **Minor build note:** `:app:stripDebugDebugSymbols` reported it could not strip `libandroidx.graphics.path.so` and packaged it as-is (standard non-fatal Compose/AGP behavior).

## Test Status

- **PASS (JVM unit tests):** `testDebugUnitTest` — `AppConfigTest` (2 tests, 0 failures, 0 errors, 0 skipped).
- **Not Tested (device/emulator):** Launching `MainActivity` on an emulator or physical device has not been executed yet because no AVD exists and no physical device was checked/attached.
- Mandatory QA matrix in `docs/TEST_CASES.md` remains `Not Tested`.

## Known Issues & Environment Notes

1. `gradlew` wrapper generation required `--no-validate-url` due to remote distribution URL check failure during `:wrapper` task (resolved; wrapper runs cleanly).
2. No AVD is currently configured in `~/.android/avd` (only `android-36/google_apis_playstore/x86_64` system image is present), so UI launch testing must be done either after creating an AVD or by installing `app-debug.apk` on a physical Android device.
3. Heavy dependencies (`Hilt`, `Room`, `DataStore`, `Retrofit/OkHttp`) are intentionally deferred until the phases that actually use them.

## Git Status & Workflow

- **Repository:** `https://github.com/Nihalnazar123/ManglishVoice` (public, remote `origin`, default branch `main`).
- **Ignore rules:** Added `.kotlin/` to `.gitignore` so compiler session files are not tracked.
- **Completed tags & commits:**
  - `phase-0` (`5386562`) — Phase 0 planning docs and `.gitignore`.
  - `phase-1` (`2177652`) — Phase 1 Android project setup, scaffolding, and updated status/roadmap docs.
- **Per-phase convention:**
  - Create a branch for each phase (e.g., `phase-2-onboarding`) from `main`.
  - Commit logically with conventional commit messages (e.g., `feat: complete phase 2 main ui and onboarding`).
  - Push the phase branch and open a Pull Request into `main`.
  - After verification and merge into `main`, tag the merge commit as `phase-<n>` (e.g., `phase-2`) and push tags (`git push origin main --tags`).

## Next Phase

- **Phase 2 — Main UI and onboarding** (pending user approval):
  - Navigation + Home screen upgrades.
  - Enable keyboard screen (with button opening Android input-method settings).
  - Select keyboard screen (with button opening system keyboard picker).
  - Microphone permission screen (explaining why `RECORD_AUDIO` is requested via `MainActivity`).
  - Settings screen skeleton & History screen placeholder state.

# Final QA & Security Report — Manglish Voice (Phases 12–15)

**Date:** 2026-12-30  
**Branch:** `phase-12-to-15-qa-release`  
**Version:** `0.1.0` (`versionCode 1`)

## 1. Automated Test Summary

| Suite | Command | Total | Pass | Fail | Skipped |
|---|---|---:|---:|---:|---:|
| Android JVM Unit Tests | `./gradlew testDebugUnitTest --offline` | 63 | 63 | 0 | 0 |
| Python Backend (`pytest`) | `PYTHONPATH=backend python3 -m pytest backend/tests -v` | 9 | 9 | 0 | 0 |
| Release Lint Vital | `./gradlew lintVitalRelease` | — | PASS | 0 | 0 |

### Artifacts Built
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (`9.5M`)
- Release APK (unsigned): `app/build/outputs/apk/release/app-release-unsigned.apk` (`6.4M`)

## 2. Security & Privacy Audit

| Check | Status | Notes |
|---|---|---|
| Hardcoded API keys / secrets in APK | **PASS** | Grep scan clean; backend uses `MANGLISH_API_KEY` env var only |
| Private message / audio logging | **PASS** | Zero `Log.*` or `println` calls in `app/src/main` and `backend/app` |
| Cleartext HTTP endpoints | **PASS** | Zero `http://` URLs; `RemoteApiConfig.isValid()` enforces `https://` |
| Backup exposure | **PASS** | `android:allowBackup="false"` in `AndroidManifest.xml` |
| Least-privilege permissions | **PASS** | Only `RECORD_AUDIO` declared; `INTERNET` intentionally omitted until remote API mode is enabled |
| Password / sensitive field blocking | **PASS** | `EditorClassifier` + `ManglishKeyboardView.setVoiceEnabled(false)` disable voice capture on password/PIN fields |
| Offline-only privacy guarantee | **PASS** | `SpeechModeRouter` never silently falls back to online when `OFFLINE` mode is selected |
| Local history data minimization | **PASS** | `SqliteHistoryRepository` stores text only (zero raw audio); user can disable or clear anytime |
| Exported components | **PASS** | Only `MainActivity` (launcher) and `ManglishInputMethod` (`BIND_INPUT_METHOD` protected) |

## 3. Real-Device & Emulator Verification

- **Emulator (`Manglish_API36`, Android 16 / API 36):** Phases 2–4 verified (`Home`, `History`, `Settings`, `Mic Permission`, IME enable/select/bind, typing `hi` → backspace `h`, `Shift`+`a`+`?123`+`1` → `A1`, `Speak` without permission launching onboarding, API 36 gesture-bar bottom inset fix).
- **Physical device (`Samsung Galaxy M35 5G / SM_M356B`, Android 16 / API 36):**
  - Dark-mode & light-mode keyboard rendering with 3-button nav clearance: **PASS**
  - Live `ml-IN` speech recognition (`Speak` → `Listening (ml-IN)…` → `Stop` → mic released): **PASS**
  - End-to-end spoken Malayalam → Manglish direct insertion: **PASS** (owner-verified accurate overall)
  - Airplane-mode offline error UI (`Network unavailable for speech`): **PASS**
  - `NO_SPEECH_DETECTED` recovery & keyboard-hide mic release: **PASS**
  - Live **Settings** controls (`Automatic Manglish correction` toggle, `Recognition mode` radio dialog, `Save conversion history`, `Clear history`) + persistence across `am force-stop`: **PASS**
  - Zero `AndroidRuntime:E` crashes across all tested sessions.
- **Physical device #2 (`Xiaomi 2412DPC0AI / A64P99YHNJX4V47P`, Android 17 / API 37, `1220x2712`):**
  - APK install & launch (`PID 31384`, `v0.1.0 · Release Candidate`): **PASS**
  - `Home` (`3 of 3 steps complete`), `History`, `Settings` (zero placeholder badges, all controls live): **PASS**
  - Light-mode keyboard rendering inside Xiaomi Settings Search with clean gesture-bar + IME switcher clearance: **PASS**
  - Live `ml-IN` speech recognition (`Speak` → `Listening (ml-IN)…` + crimson `Stop` → `NO_SPEECH_DETECTED` recovery + mic released): **PASS**
  - Confirmed same OS offline baseline: `SodaSpeechRecognizer: Failed to get language pack of required locale: error 12` (online `GoogleTTSRecognitionService` works).
  - Zero `AndroidRuntime:E` crashes.

## 4. Known Limitations (Honest Release Notes)

1. **Offline Malayalam language pack:** On `SM_M356B`, Google's SODA `ml-IN` offline pack is not preinstalled (`error 12`). Users must download it via system Speech Services settings before `OFFLINE` mode will work; `Manglish Voice` never falsely claims offline support or silently falls back online.
2. **Release signing:** `app-release-unsigned.apk` is built and verified cleanly, while a production upload keystore is intentionally **not** committed to the repository and must be configured externally before Play Store / distribution release.
3. **Rule-based transliteration/correction tuning:** Some colloquial words and loanwords may still benefit from expanding `tests/data/manglish_corpus.csv` and `ConservativeManglishCorrector`.
4. **Full `lintDebug`:** `androidTest` lint dependencies were not cached for offline mode; release `lintVitalRelease` passed cleanly with zero fatal errors.

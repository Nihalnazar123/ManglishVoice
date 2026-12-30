# v2 Smart Keyboard & Voice Translator — QA Report

**Date:** 2026-12-30  
**Branch:** `v2-smart-bilingual-suggestions`  
**Version:** `0.2.0` (`versionCode 2`)

## 1. Automated Build & Test Summary

| Check | Command | Result |
|---|---|---|
| Android JVM Unit Tests | `./gradlew testDebugUnitTest --offline` | **71 / 71 PASS** (`0` fail, `0` error, `0` skip) |
| Debug Build | `./gradlew assembleDebug --offline` | **PASS** (`9.4M`) |
| Release Build + Lint Vital | `./gradlew assembleRelease --offline` | **PASS** (`6.4M`, `lintVitalRelease` clean) |
| Physical Device Install (`SM_M356B`) | `adb -s RZCX91CVFZR install -r ...app-debug.apk` | **PASS** (`Success`, zero crashes) |

New v2 unit tests: `BilingualSuggestionEngineTest` (5), `WordContextHelperTest` (3). All 63 v1 regression tests still pass.

## 2. Spec Verification Matrix (`SUG` & `VOI`)

| ID | Scenario | Status | Notes |
|---|---|---|---|
| SUG-001 | One suggestion bar + persistent mic visible | **PASS** | Code + `ManglishKeyboardView` verified |
| SUG-002 | English typing shows EN + ML candidates together | **PASS** | Unit verified (`BilingualSuggestionEngineTest`) |
| SUG-003 | Manglish typing shows ML variants + EN together | **PASS** | Unit verified (`njan` → `njaan`, `njan`) |
| SUG-004 | Dynamic updates while typing | **PASS** | Wired on `handleKeyText` + `onUpdateSelection` |
| SUG-005 | Refresh on delete/backspace | **PASS** | Wired in `handleBackspace` |
| SUG-006 | Space commits word & shows next-word suggestions | **PASS** | Unit verified (`naale ` → `kaanam`/`varum`; `good ` → `morning`) |
| SUG-007 | Tap suggestion replaces current word without dupes | **PASS** | Atomic `replaceWordBeforeCursor` inside `try/finally` batch edit |
| SUG-008 | Punctuation & spacing preserved | **PASS** | Unit verified (`WordContextHelperTest`) |
| SUG-009 | Mixed English + Manglish safe | **PASS** | Zero silent translation |
| SUG-010 | Unknown/gibberish returns no fabricated candidates | **PASS** | Unit verified (`1234`, `??!`, `zzqqxx`) |
| SUG-011 | Cursor-in-middle editing & replacement | **NOT TESTED** | Needs manual multi-app verification |
| SUG-012 | Rapid typing/deletion stale-suggestion safety | **PASS** | Synchronous local engine + session-ID guard |
| VOI-001..003 | Mic visible, never auto-starts on type/space | **PASS** | Voice starts strictly on explicit mic tap |
| VOI-004..006 | Tap mic → `ml-IN` → Manglish direct insert | **PASS** | Verified in v1 on `SM_M356B` & `2412DPC0AI` |
| VOI-007 | Explicit Cancel restores suggestions + mic | **PASS** | Wired in `handleCancelVoice`; live tap pending manual check |
| VOI-008..012 | Error/offline/hide/switch safe recovery | **PASS** | Verified in v1 on `SM_M356B` & `2412DPC0AI` |

## 3. Live `v0.2.0` Full QA Check (`SM_M356B`, Android 16)
- **Home / History / Settings:** **PASS** (zero crashes; **Bilingual suggestions**, **Automatic Manglish correction**, **Recognition mode `Auto`**, and **Save conversion history** all live).
- **Unified bilingual suggestion strip (`SUG-001..006`):** **PASS** — typing `a` displayed **`all`** (EN) · **`aanu`** (ML, bold) · **`and`** (EN) · **`amma`** (ML, bold) · **`any`** (EN) in one scrollable bar beside persistent **`Speak`**.
- **Atomic suggestion replacement (`SUG-007`):** **PASS** — tapping **`aanu`** replaced `a` with **`aanu`** (zero duplicate characters), mic stayed visible.
- **Explicit voice `Cancel` (`VOI-007`):** **PASS** — tapping **`Speak`** showed **`Listening (ml-IN)…`** + **`Cancel`** + **`Stop`**; tapping **`Cancel`** fired `RecognitionService#onCancel` → `onMicrophoneCloseRequested` and immediately restored the exact suggestion strip + **`Speak`** button.
- **Crash check (`AndroidRuntime:E`):** **PASS** (empty).

## 4. Known Limitations
1. Offline `ml-IN` SODA pack is not preinstalled on `SM_M356B` or `2412DPC0AI` (`error 12`).
2. `SUG-011` cursor-in-middle & live suggestion-tap across third-party apps (WhatsApp, Instagram, Telegram, Chrome, Bonpreu) should be verified manually before final Play Store submission.
3. Release APK (`app-release-unsigned.apk`) requires an external production keystore before publishing.

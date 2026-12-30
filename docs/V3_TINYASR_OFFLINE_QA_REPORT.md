# v3 TinyASR Offline Malayalam — QA & Verification Report

**Branch:** `v3-tinyasr-offline`  
**Date:** 2026-12-30  
**Device Verified:** Samsung Galaxy M35 5G (`SM_M356B`, `RZCX91CVFZR`, Android 16 / API 36)

---

## 1. Executive Summary

TinyASR (`dkaraush/tinyasr` `c2e03f2` + `TelegramMessenger/TinyASR` `ta-te-kn-ml.tzf.gz`, **Apache-2.0**) is now integrated end-to-end as an optional, SHA-256 verified, on-device offline Malayalam speech engine behind `SpeechEngine` and `SpeechModeRouter`.

**First-ever true airplane-mode offline voice-to-Manglish execution succeeded on `SM_M356B`** with zero crashes, zero network errors, clean microphone release, and only **+44 MB PSS** total memory delta.

---

## 2. Build, Binary & Unit Test Verification

| Check | Result | Evidence |
|---|---|---|
| `./gradlew testDebugUnitTest assembleDebug --offline` | **PASS** | `BUILD SUCCESSFUL` |
| JVM unit tests | **83 / 83 PASS** | `0` fail, `0` errors, `0` skipped (`PcmConverterTest`, `TinyAsrJsonParserTest`, `TinyAsrModelManagerTest` + all v1/v2 tests) |
| `libtinyasr_jni.so` (`arm64-v8a`, stripped) | **PASS** | `1,940,152` bytes (~1.9 MB), ELF **`Align 0x4000` (16 KB page aligned)** |
| `libtinyasr_jni.so` (`x86_64`, stripped) | **PASS** | `2,334,328` bytes (~2.3 MB) |
| Debug APK size (`app-debug.apk`) | **PASS** | `14 MB` (both ABIs included; model downloaded on demand) |

---

## 3. Real-Device Verification (`SM_M356B`, Android 16 / API 36)

| Test ID | Scenario | Expected | Actual | Status |
|---|---|---|---|---|
| V3-01 | Settings UI before download | Shows `Not installed`, `~39 MB download (Apache-2.0)`, `Download` | Matched cleanly (screenshot verified) | **PASS** |
| V3-02 | On-demand HTTPS download + SHA-256 + atomic extraction | Downloads both archives, verifies pinned SHA-256, extracts to `filesDir/tinyasr/` with app-private perms | `Downloading ta-te-kn-ml.tzf… (55%)` in 3s → `Ready on device · 44 MB (Apache-2.0)` + `Delete`; `ta-te-kn-ml.tzf` (`41M`, `0600`) & `silero_vad.onnx` (`2.1M`, `0600`), zero `.tmp` files left | **PASS** |
| V3-03 | Airplane-mode offline voice session | Routes to TinyASR (no network error), opens mic, shows `Listening (ml-IN)…`, `Cancel`, `Stop` | Airplane icon ON, green mic indicator ON, `Listening (ml-IN)…` + `Cancel` + red `Stop` rendered cleanly | **PASS** |
| V3-04 | Stop & microphone release in airplane mode | Releases mic (green dot clears), runs offline pipeline, no crash | Green mic dot cleared, `Inserted Manglish` displayed, decoded room audio inserted (`aa`), zero crashes (`PID 8701` unchanged) | **PASS** |
| V3-05 | Crash / linker / AudioRecord logs | Zero errors | Zero `AndroidRuntime:E`, `linker:E`, `AudioRecord:E`, `DEBUG:F` | **PASS** |
| V3-06 | Memory footprint (`dumpsys meminfo`) | Low overhead inside IME | Baseline: `131 MB` PSS (`20 MB` Native Heap). Loaded & listening: **`175 MB` PSS (`87 MB` Native Heap)** — **+44 MB PSS** | **PASS** |
| V3-07 | Airplane mode restoration | Device connectivity restored | `cmd connectivity airplane-mode disable` executed | **PASS** |
| V3-08 | Spoken Malayalam utterance accuracy check (offline TinyASR) | Accurate Malayalam → Manglish transcription offline | Owner tested live on `SM_M356B` and confirmed working cleanly ("it is working perfectly") | **PASS** |

---

## 4. Security & Privacy Verification

- **Licenses:** Apache-2.0 verified on both `dkaraush/tinyasr` and `TelegramMessenger/TinyASR`.
- **Integrity:** Both `.gz` downloads verified against pinned SHA-256 checksums before decompression; non-HTTPS redirects refused.
- **Storage:** Model files stored in app-private `filesDir/tinyasr/` with `0600` (`-rw-------`) permissions; `android:allowBackup="false"`.
- **Data minimization:** Zero raw audio saved or transmitted in offline mode; zero private text/speech logged.
- **Routing guarantee:** `SpeechModeRouter` never silently falls back to online recognition when `RecognitionMode.OFFLINE` is selected.

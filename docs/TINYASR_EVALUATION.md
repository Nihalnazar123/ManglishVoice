# TinyASR Offline Malayalam Integration — Phase 1 Verification

**Branch:** `v3-tinyasr-offline`  
**Date:** 2026-12-30  
**Phase:** v3 Phase 1 — License, C API, Model Pack & Toolchain Verification  
**Status:** Complete (ready for Phase 2 JNI & `TinyAsrSpeechEngine` implementation)

---

## 1. Skills & Rules Applied

- `skills/speech/SPEECH_RECOGNITION_SKILL.md`
- `skills/architecture/ARCHITECTURE_SKILL.md`
- `rules/development/DEVELOPMENT_RULES.md`
- `rules/security/PRIVACY_RULES.md`
- `rules/security/SECURITY_RULES.md`

---

## 2. Upstream License Verification

Both upstream repositories were queried directly on 2026-12-30:

| Repository | URL | Verified Licence | Evidence |
|---|---|---|---|
| **Core library (`dkaraush/tinyasr`)** | `https://github.com/dkaraush/tinyasr` | **Apache-2.0** | GitHub API `license.spdx_id: "Apache-2.0"`, `LICENSE` header verified (`Apache License, Version 2.0, January 2004`). Last pushed `2026-12-29T14:22:20Z`. |
| **Model weights (`TelegramMessenger/TinyASR`)** | `https://huggingface.co/TelegramMessenger/TinyASR` | **Apache-2.0** | Hugging Face API tag `license:apache-2.0`, `LICENSE` header verified (`Apache License, Version 2.0, January 2004`). |

> Both code and model weights are Apache-2.0 licensed, suitable for bundling or on-demand download inside Manglish Voice (include attribution/NOTICE as required by Apache-2.0).

---

## 3. Malayalam Model Pack & Required Runtime Files

From `dkaraush/tinyasr/models` and `TelegramMessenger/TinyASR`:

| File | Compressed Size | SHA-256 (`x-linked-etag`) | Required? | Notes |
|---|---:|---|---|---|
| `models/ta-te-kn-ml.tzf.gz` | `38,749,394` bytes (~36.95 MiB) | `650a602c38c3472f0edc7aed79419fa059dc1b8887dc2e49e2333503add04853` | **Yes** | Dravidian multilingual INT4 Zipformer pack (`ta`, `te`, `kn`, `ml`). Must be decompressed to `.tzf` for `tinyasr_load_file`. |
| `models/silero_vad.onnx.gz` | `1,936,861` bytes (~1.85 MiB) | *(verify on download)* | **Yes** | Silero VAD v5/v6 required by `tinyasr_load_file`. |
| `models/tinypar.tpar.gz` | `714,848` bytes (~0.68 MiB) | — | Optional | Paragraph/line-break formatter; not needed for short voice typing. |
| `models/tinylid.bin.gz` | `3,878,012` bytes (~3.70 MiB) | — | Optional | Spoken language ID; not needed because Manglish Voice passes explicit `"ml"`. |

---

## 4. C API (`include/tinyasr.h`) & Dependency Audit

- **`Cargo.toml`:** `edition = "2024"`, `license = "Apache-2.0"`, **`[dependencies]` is completely empty** (zero third-party Rust crates).
- **Crate type:** `["rlib", "staticlib"]` with feature `c-api`.
- **Key C API calls (version 10):**
  - `tinyasr_load_file(asr_path, vad_path, err, err_len)` — streams `.tzf` directly from disk so the raw file buffer is not duplicated in RAM.
  - `tinyasr_set_threads(m, threads)` — controls thread parallelism.
  - `tinyasr_session_new(m, "ml", clock, beam, low_cpu, err, err_len)` — single-language streaming session (`"ml"` explicitly required; no auto-guess).
  - `tinyasr_session_push(s, pcm_f32_16khz, n)` — accepts mono 16 kHz `float` PCM in `[-1, 1]`; returns UTF-8 JSON events (`partial`, `commit`, `eou`).
  - `tinyasr_session_finish(s)` / `tinyasr_session_free(s)` / `tinyasr_free(m)`.
  - `tinyasr_session_set_context(...)` — optional context biasing from contact/chat hints (do **not** feed private editor contents without explicit privacy review).
- **Privacy & safety notes:**
  - All audio stays 100% on-device; zero raw audio persisted or transmitted.
  - `tinyasr_load_file` validates model files on load and returns `NULL` with a reason string on corruption/version mismatch instead of crashing.
  - Verify downloaded `.tzf.gz` SHA-256 before decompressing and loading.

---

## 5. Local Native Build Toolchain (Installed & Verified)

| Tool | Version / Path | Status |
|---|---|---|
| **Rust (`rustc`)** | `1.101.0 (4fe83d837 2026-12-22)` (`~/.cargo/bin/rustc`) | Installed (satisfies Rust 2024 edition) |
| **Cargo** | `1.101.0 (6b5fa4792 2026-12-16)` (`~/.cargo/bin/cargo`) | Installed |
| **Rust Android targets** | `aarch64-linux-android`, `x86_64-linux-android` | Installed |
| **Android `cmdline-tools`** | `12.0` (`~/Android/Sdk/cmdline-tools/latest`) | Installed |
| **Android NDK** | `27.2.12479018` (`aarch64-linux-android26-clang`, `x86_64-linux-android26-clang` verified) | Installed |
| **Android CMake** | `3.22.1-g37088a8` (`~/Android/Sdk/cmake/3.22.1/bin/cmake`) | Installed |

---

## 6. Next Phase Plan (Phase 2 — Native JNI & `TinyAsrSpeechEngine`)

1. Cross-compile `dkaraush/tinyasr` (`--features c-api --release`) to `libtinyasr.a` for `aarch64-linux-android` and `x86_64-linux-android`.
2. Add minimal C++/CMake JNI bridge (`app/src/main/cpp/tinyasr_jni.cpp`) exposing load/session/push/finish/free.
3. Add `TinyAsrSpeechEngine.kt` implementing `SpeechEngine` with `AudioRecord` (16 kHz mono PCM → float) and `SpeechSessionGuard`.
4. Add unit tests for JSON event parsing, PCM conversion, and session lifecycle/cancellation.

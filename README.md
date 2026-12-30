# Manglish Voice

**Manglish Voice** is a native Android system-wide keyboard (`InputMethodService`) built with Kotlin and Jetpack Compose that converts spoken Malayalam (`ml-IN`) into **Manglish** (Malayalam written in English/Roman letters) and inserts it directly into the active text field.

> **Core rule:** Transliteration, **not** translation.  
> Example: `നാളെ ഞാൻ ഓഫീസിൽ വരും` → `Naale njan office-il varum`

## Current Status

- **Phase:** **v2.0 Smart Keyboard (`v0.2.0`)** — All 4 phases complete on branch `v2-smart-bilingual-suggestions`
- **Implementation:** Unified English + Manglish suggestion strip, persistent mic with **Cancel/Stop**, live Settings toggle, `71/71` Android unit tests + `9/9` FastAPI pytest tests pass, `lintVitalRelease` clean. See [V2_SMART_KEYBOARD_QA_REPORT.md](docs/V2_SMART_KEYBOARD_QA_REPORT.md).
- See [PROJECT_STATUS.md](PROJECT_STATUS.md) for live progress tracking.

## Planned Architecture

- **Language & UI:** Kotlin, Jetpack Compose (companion app), native Android Views (keyboard IME)
- **Keyboard:** Android `InputMethodService`
- **Architecture:** MVVM + Clean Architecture, Hilt, Room, DataStore, Retrofit + OkHttp
- **Processing pipeline:** `Audio → Speech Recognition → Malayalam Text → Transliteration → Optional Conservative Correction → Safe Text Insertion`
- **Optional backend:** Python + FastAPI (Phase 9)

## Documentation Index

- [Master AI Development & QA Prompt](docs/MASTER_AI_DEVELOPMENT_QA_PROMPT.md)
- [Product Requirements](docs/PRODUCT_REQUIREMENTS.md)
- [Technical Architecture](docs/TECHNICAL_ARCHITECTURE.md)
- [Development Roadmap](docs/DEVELOPMENT_ROADMAP.md)
- [QA Test Plan](docs/QA_TEST_PLAN.md)
- [Test Cases](docs/TEST_CASES.md)
- [Security & Privacy Review](docs/SECURITY_PRIVACY_REVIEW.md)
- [Release Checklist](docs/RELEASE_CHECKLIST.md)
- [Project Status](PROJECT_STATUS.md)

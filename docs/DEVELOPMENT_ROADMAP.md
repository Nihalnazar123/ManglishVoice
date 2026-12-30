# Development Roadmap — Manglish Voice

Development proceeds strictly one phase at a time. Each phase is built on a dedicated branch (`phase-<n>-<slug>`), verified, recorded in `PROJECT_STATUS.md`, merged into `main` via Pull Request, and tagged (`phase-<n>`) before starting the next.

| Phase | Name | Key Deliverables | Status |
|---|---|---|---|
| **0** | Project discovery & technical planning | Env inspection, SDK/Gradle compatibility, architecture, docs, `PROJECT_STATUS.md` | **Done** |
| **1** | Android project setup | Kotlin + Compose project (`com.manglishvoice`), Gradle config, folder structure, buildable Home screen | **Done** (APK built & unit tests passed; device launch pending) |
| **2** | Main UI & onboarding | Home, enable keyboard, select keyboard, mic permission flow, settings, history placeholder | **Done** (`phase-2`, PR #1 merged) |
| **3** | Native Android keyboard | `InputMethodService`, manifest, `manglish_method.xml`, QWERTY layout, mic placeholder, backspace/space/enter | **Done** (PR #2 merged `623c137`; device launch pending) |
| **4** | Safe text insertion & lifecycle | Editor session tracking, stale-result guard, null `InputConnection`, editor actions, sensitive-field blocking, Unicode backspace | **Done** (`phase-4-safe-insertion` `879db0d`; 28/28 tests + API 36 nav inset verified) |
| **5** | Malayalam speech recognition | `SpeechEngine` interface, `AndroidSpeechEngine` (`ml-IN`), start/stop/cancel/release, error handling | **Done** (PR #3 merged `c977e2a`; live SM_M356B verified incl. airplane-mode UI) |
| **6** | Malayalam-to-Manglish transliteration | Rule-based transliterator (vowels, consonants, signs, chillus, conjuncts, punctuation, mixed English) + unit tests | **Done** (`phase-6-transliteration` `3b41cbb`; 44/44 tests + SM_M356B regression pass) |
| **7** | End-to-end voice-to-Manglish | Mic → Recognition → Stop → Transliteration → Direct insertion (no confirmation, no duplicates) | **Done** (`phase-7-end-to-end` `9071328`; 48/48 tests + live SM_M356B voice verified) |
| **8** | Automatic Manglish correction | `ManglishCorrector` interface, opt-in/out setting, conservative rules, fallback to raw transliteration | **Done** (`phase-8-correction` `7764089`; 55/55 tests + 70-entry corpus) |
| **9** | Online backend & API integration | FastAPI `POST /v1/manglish/convert`, validation, timeouts, HTTPS, tests, no secrets in APK | **Done** (`phase-9-backend-api`; 57/57 Android + 9/9 FastAPI pytest pass) |
| **10** | Offline Malayalam speech recognition | Model evaluation (Vosk/Whisper etc.), license/size/perf check, offline impl if feasible, airplane-mode testing | **Done with documented limitation** (`phase-10-offline-speech` `2d8ae59`; API 33+ check/download + live Settings) |
| **11** | History, editing, copy & share | Local DB, history list, edit, copy, share, clear history, disable toggle (no raw audio) | **Done** (`phase-11-history` `93b2496`; SQLite + 63/63 tests + SM_M356B verified) |
| **12** | Settings & privacy controls | Correction toggle, mode selector (honest offline behavior), history controls, model status, privacy info | **Done** (`phase-12-to-15-qa-release`; zero placeholder badges, live persistence verified) |
| **13** | Reliability, accessibility & performance | App switching, rotation, network drops, long speech, memory, battery, a11y | **Done** (dead code cleaned, `lintVitalRelease` clean, lifecycle verified on API 36) |
| **14** | Complete QA & security testing | Full test execution with Pass/Fail/Blocked/Not Tested statuses, security/privacy checks | **Done** (`docs/FINAL_QA_SECURITY_REPORT.md`; 63/63 Android + 9/9 backend + security scan clean) |
| **15** | Release preparation | Versioning, permission review, privacy policy, signing, release APK/AAB, smoke test | **Done with limitation** (`app-release-unsigned.apk` `6.4M` built; external keystore needed for signing) |

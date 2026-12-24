# QA Test Plan — Manglish Voice

## 1. Objective

Validate that **Manglish Voice** reliably converts spoken Malayalam (`ml-IN`) into accurate Manglish (transliteration, not translation) and inserts it directly into the active input field without leaks, crashes, duplicate text, or wrong-field insertion.

## 2. Test Status Definitions

- **Pass:** Executed and matched expected result on target device/environment.
- **Fail:** Executed and diverged from expected result (bug logged).
- **Blocked:** Cannot execute due to prerequisite, environment, or platform limitation.
- **Not Tested:** Not yet executed.

## 3. Test Environments

- **Unit tests (JVM):** Transliteration, correction fallback, pipeline, session guards, backend API.
- **Instrumented / Emulator tests:** App UI, onboarding navigation, IME enable/select flow, Room history, DataStore settings.
- **Physical Android devices (mandatory before release):** Real `ml-IN` speech recognition, WhatsApp/Instagram/Telegram/Gmail IME behavior, airplane-mode offline mode, battery/memory, mic lifecycle.

## 4. Test Categories

1. Keyboard enablement, selection, and basic typing.
2. Microphone permission flow from both app and keyboard.
3. Malayalam speech recognition (`ml-IN`) online and offline behavior.
4. Transliteration accuracy (vowels, chillus, conjuncts, long vowels, punctuation, mixed English).
5. Conservative correction (on/off, dialect preservation, fallback on failure).
6. Direct insertion safety (session switching, double Stop, null `InputConnection`, editor actions).
7. Sensitive/password field blocking.
8. Network interruptions, timeouts, and offline-only strictness.
9. History management (edit, copy, share, disable, clear).
10. Privacy & security (no raw audio persistence, no chat logs, no APK secrets, HTTPS only).
11. Accessibility, screen rotation, long speech, and performance.

See [TEST_CASES.md](TEST_CASES.md) for the tracked scenario matrix.

# Product Requirements Document — Manglish Voice

## 1. Objective

Build a native Android system-wide keyboard application that converts spoken Malayalam (`ml-IN`) into Manglish (Malayalam written in Roman/English characters) and inserts the result directly into the active input field.

**Strict requirement:** Perform **transliteration, not translation**. Preserve the original Malayalam meaning, tone, informal language, regional dialects, proper names, and embedded English words.

| Spoken Malayalam | Expected Manglish |
|---|---|
| `നാളെ ഞാൻ ഓഫീസിൽ വരും` | `Naale njan office-il varum` |
| `നിങ്ങൾ എവിടെയാണ്?` | `Ningal evideyaanu?` |

## 2. Platform Scope

- **Platform:** Android only (native Kotlin)
- **Package name:** `com.manglishvoice`
- **Companion app UI:** Jetpack Compose
- **System keyboard:** Android `InputMethodService`
- **Target apps:** WhatsApp, Instagram, Telegram, Gmail, and other standard text-input apps

## 3. Primary User Flow (P0)

1. User opens a supported app (e.g., WhatsApp) and focuses a text field.
2. User selects **Manglish Voice** as the active keyboard.
3. User taps the **Microphone** button.
4. User speaks in Malayalam.
5. User taps **Stop**.
6. App recognises Malayalam speech (`ml-IN`).
7. App transliterates Malayalam Unicode text into Manglish.
8. If enabled, app applies conservative automatic Manglish correction.
9. App inserts the final Manglish text directly into the **same active input field** via `InputConnection.commitText()`.
10. User continues typing or sends the message.

### Non-Negotiable Flow Constraints

- No manual copy/paste.
- No confirmation screen before insertion.
- No clipboard automation for primary insertion.
- No duplicate insertion (e.g., double-tapping Stop).
- No insertion into a different/stale input field if focus or app changes.
- No voice capture on password or sensitive fields.

## 4. Functional Requirements

### Speech Recognition
- Locale: `ml-IN`.
- Manual Start/Stop control.
- Clear visual status indicators (idle, listening, processing, error).
- Proper error handling (no speech, network failure, mic unavailable, permission denied).
- Support online and offline modes where technically feasible, with honest reporting when offline `ml-IN` is unavailable.

### Transliteration & Correction
- Deterministic Malayalam-to-Manglish transliteration supporting vowels, consonants, vowel signs, chillus, conjuncts, long vowels, punctuation, and mixed English/Malayalam.
- Optional **automatic conservative correction** (enabled by user preference):
  - Fix common spelling and spacing issues.
  - Preserve informal speech, dialects, names, and English words.
  - Do not formally rewrite or guess when confidence is low.
  - Fall back to raw transliteration if correction fails.

### Secondary Features (P1/P2)
- Onboarding flow (enable keyboard, select keyboard, grant microphone permission via main `Activity`).
- Conversion history (Room) with edit, copy, share, disable-history toggle, and clear-all action.
- Settings: correction on/off, recognition mode (`Auto` / `Online` / `Offline`), history on/off, model status, privacy notice.
- Possible future enhancement: floating microphone overlay (out of scope until core keyboard is production-solid).

## 5. Non-Functional Requirements

- **Privacy:** No raw audio stored by default; no private chat logging; no API secrets in APK; HTTPS for online calls; explicit notice for online processing; never silently fall back to online when user selects offline-only.
- **Reliability:** Safe lifecycle handling across app switches, editor changes, screen rotation, and network drops.
- **Compatibility:** Graceful handling of third-party keyboard restrictions and sensitive fields.
- **Accessibility & Performance:** Responsive keyboard rendering, clear button labels/content descriptions, low memory and battery overhead.

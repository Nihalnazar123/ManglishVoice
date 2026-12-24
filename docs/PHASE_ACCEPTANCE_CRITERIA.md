# Phase Acceptance Criteria

Use these as initial gates; refine them with the owner in Phase 0. A phase is not complete merely because code exists.

## 0 — Discovery
Confirmed scope, user journey, supported Android baseline, risks, dependencies, unresolved decisions and test strategy documented.

## 1 — Project setup
Project opens in Android Studio; debug build succeeds; lint/test baseline is recorded; dependency and SDK configuration documented.

## 2 — Main UI
Onboarding and core screens render; navigation and permission explanation are usable; Compose UI tests cover key states.

## 3 — Keyboard service
IME is declared correctly, appears in Android input-method settings, can be enabled/selected by the user and renders in a test editor.

## 4 — Safe insertion
Text insertion works in supported editors; focus changes do not receive stale output; sensitive fields do not offer voice; editor actions and Unicode deletion are handled.

## 5 — Speech recognition
Explicit start/stop works with `ml-IN` where available; permission/error/no-speech states are handled; actual Malayalam output is evaluated on target devices.

## 6 — Transliteration
A documented mapping produces reviewed Manglish output for a representative Malayalam corpus; unit tests cover Unicode edge cases; no English translation occurs.

## 7 — End-to-end
A spoken Malayalam utterance becomes Manglish and is inserted into the active supported text field without clipboard/confirmation steps; cancellation and failure paths are safe.

## 8 — Correction
Correction is optional, conservative, validated and meaning-preserving; uncertain/failing correction falls back to raw transliteration.

## 9 — Backend (if approved)
API contract, authentication, TLS, secret handling, rate limits, privacy/data flow and failure fallback are tested. If not needed, document as deferred/not applicable.

## 10 — Offline (if approved)
A specific Malayalam-capable model is verified in airplane mode on target devices; accuracy, licence, package size, latency, memory and battery are documented. Otherwise mark blocked/deferred; do not claim offline support.

## 11 — History/edit/share
History lifecycle, editing, copy/share and deletion work as specified; persistence and privacy tests pass.

## 12 — Settings/privacy
Settings persist; history/correction controls work; online processing and permission explanations are clear; clear-history behaviour is verified.

## 13 — Hardening
Lifecycle, accessibility, performance, compatibility, interruption and recovery tests meet agreed thresholds.

## 14 — Full QA
Requirement traceability, functional/regression/exploratory/security results are recorded; critical/high defects are resolved or accepted.

## 15 — Release
Release build and signing verified; disclosures, store material, known limitations, release notes and support/rollback plan are ready.

# Manglish Voice — AI Skills & Rules Pack

This pack gives an AI coding assistant project-specific skills and mandatory rules for building and testing **Manglish Voice**, an Android application and system keyboard that converts spoken Malayalam into Manglish (Malayalam written in Roman/English letters).

## Product boundary
- Android only; native Kotlin application.
- Jetpack Compose for the main application UI.
- Native Android `InputMethodService` for the system keyboard.
- Speech output must remain Malayalam language content, transliterated into Roman letters. **Do not translate Malayalam into English.**
- Primary flow: choose keyboard in a supported text field → tap microphone → speak Malayalam → stop → recognize Malayalam → transliterate → optionally correct Manglish → insert into the active field using `InputConnection.commitText()`.
- No copy/paste and no confirmation screen in the primary flow.
- Optional editing, copy/share, conversion history, settings and AI correction are secondary features.
- Online and offline modes are goals, not assumed capabilities. Do not claim offline Malayalam recognition until a suitable model is verified on real devices.

## How the AI must use this pack
1. Inspect the repository and existing project before changing anything.
2. Read `docs/PHASE_SKILL_RULE_MATRIX.md` and the relevant skill/rule files before starting each phase.
3. Follow `rules/general/WORKFLOW_RULES.md` throughout the project. Other files add specialist requirements.
4. Work on one phase at a time. Do not silently skip phases or build the whole application in one pass.
5. Create/update tests alongside implementation. Do not postpone QA until the end.
6. Never invent test results, device results, API behaviour, model support, or build status.
7. Keep `PROJECT_STATUS.md`, test evidence and known limitations current.
8. Ask before destructive changes, paid service adoption, uploading user data, adding analytics, or changing product requirements.

## Suggested repository placement
Copy `skills/`, `rules/`, and `docs/` into the project root. Merge carefully if folders already exist; do not overwrite existing user files without approval.

## Start prompt
Use `docs/MASTER_AI_DEVELOPMENT_QA_PROMPT.md` as the system/project instruction for the coding AI. Then ask it to inspect the project and begin the current phase only.

## Status vocabulary
- **PASS** — acceptance criteria verified with recorded evidence.
- **FAIL** — a criterion was tested and failed.
- **BLOCKED** — cannot be tested due to a dependency, access, environment or build issue.
- **NOT TESTED** — no valid execution/evidence exists yet.
- **PARTIAL** — some criteria pass and others remain open; list each separately.

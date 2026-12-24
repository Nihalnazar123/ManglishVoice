# Skill: QA & Test Engineering

## Test levels
- Unit: transliteration, correction policy, state transitions, validation and use cases.
- Integration: repositories, speech adapters, API contracts and insertion gateway.
- Instrumentation/UI: Compose screens, IME service, lifecycle and editor interaction.
- Manual exploratory: real third-party apps, OEM keyboard behaviour, language/accent variation and accessibility.

## Test design
Use positive, negative, boundary, state-transition, compatibility, interruption and recovery scenarios. Maintain traceability from requirement → acceptance criterion → test → result/defect.

## Evidence and reporting
Record build variant, app version/commit, device model, Android version/API level, steps, expected/actual result, logs/screenshots where safe, and test status. Redact personal text/audio. Distinguish NOT TESTED from PASS. File defects with reproducible steps, frequency, severity, environment and evidence.

## Regression
After a fix, run the focused test, relevant integration tests and impacted regression set. Do not close a defect based only on code inspection.

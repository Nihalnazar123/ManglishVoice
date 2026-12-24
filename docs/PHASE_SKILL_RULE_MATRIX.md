# Phase-to-Skill / Rule Matrix

Read the general workflow rules for every phase, plus the specialist files below.

| Phase | Development skills | Mandatory rules | QA focus |
|---|---|---|---|
| 0 Discovery | architecture, testing | workflow, documentation | requirements, risks, acceptance criteria |
| 1 Project setup | android, kotlin, architecture | development, coding, android | clean build, configuration, dependency checks |
| 2 Main UI/onboarding | android, kotlin, ui-ux | development, coding, privacy | navigation, accessibility, screen states |
| 3 Keyboard service | android, kotlin | android, development, security | IME enable/select, supported editors, lifecycle |
| 4 Safe insertion | android, kotlin, testing | android, coding, testing, privacy | focus changes, null connection, Unicode, editor actions |
| 5 Speech recognition | speech, android, security | android, testing, privacy | ml-IN, permission, no speech, errors, device support |
| 6 Transliteration | transliteration, kotlin, testing | coding, testing | Malayalam signs, conjuncts, punctuation, dialect cases |
| 7 End-to-end flow | speech, transliteration, android, testing | workflow, android, testing | voice-to-field end-to-end and regressions |
| 8 Correction | ai-correction, transliteration, security | privacy, testing, security | meaning preservation, dialect, no unwanted translation |
| 9 Backend/API (optional) | backend, security, testing | security, privacy, coding | auth, TLS, rate limits, failure handling |
| 10 Offline recognition | speech, android | android, testing, privacy | airplane mode, model/licence, latency, memory, accuracy |
| 11 History/edit/share | database, android, ui-ux | privacy, testing, coding | persistence, clear history, editing, share intents |
| 12 Settings/privacy | android, ui-ux, security | privacy, security, documentation | preferences, consent, data controls |
| 13 Hardening | android, ui-ux, testing | android, testing, security | lifecycle, battery, accessibility, compatibility |
| 14 Full QA | testing, security | testing, security, privacy | functional, regression, exploratory, security |
| 15 Release | android, security, testing | release, documentation, privacy | release build, signing, store assets, final regression |

If a listed skill or rule does not exist, report it. Do not invent a claim that it was read. Ask before adding major new scope.

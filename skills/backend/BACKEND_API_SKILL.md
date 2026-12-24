# Skill: Optional Backend & API Engineering

Use a backend only where it provides clear value (e.g. AI correction or cloud recognition). Python/FastAPI is a candidate, not a mandatory choice.

- Keep provider secrets and privileged credentials on the server; never embed them in the APK or source control.
- Use HTTPS/TLS, authentication where needed, least privilege, request validation, rate limits, quotas and abuse protection.
- Define versioned request/response schemas, error codes, timeouts and retry policy. Avoid retrying non-idempotent work blindly.
- Minimize transmitted text/audio and retention. Document data flow and provider subprocessors.
- Do not log user speech, recognized text, tokens or request bodies containing private content.
- Handle offline state, server errors, malformed responses, expired credentials and cancellation.
- Add unit/API integration tests and contract tests. Use mock credentials and test environments; never commit real secrets.

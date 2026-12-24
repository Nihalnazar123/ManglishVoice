# Skill: Android Security & Privacy

- Use Android permission best practices and request microphone access only when needed, with a clear explanation.
- Do not expose voice capture in password/sensitive editor fields.
- Do not collect audio/text in analytics or logs. Redact diagnostics.
- Keep API keys server-side; protect tokens and use TLS. Avoid insecure storage and exported components without a need.
- Validate intents, deep links, network responses and model output. Apply least privilege.
- Explain online processing, retention and history behaviour. Provide controls to disable/clear history and disable optional correction.
- Review Android backup policy for sensitive history/preferences. Consider app lock/encryption only if threat model and requirements justify it.
- Test permission revocation, network inspection in an authorized test environment, cleartext traffic policy, exported components and sensitive-field handling.

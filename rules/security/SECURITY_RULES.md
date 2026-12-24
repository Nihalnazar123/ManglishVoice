# Mandatory Rule: Security

- Never commit API keys, passwords, signing keys, tokens or private certificates.
- Never put privileged provider secrets in the Android application package.
- Use TLS for network traffic; do not disable certificate validation to make tests pass.
- Validate inputs and outputs; apply authentication, authorization and rate limits to backend endpoints.
- Review exported components, intent handling, storage, backups and dependency vulnerabilities.
- Do not log sensitive content. Use synthetic test data.
- Test sensitive-field restrictions and permission revocation.
- Report security findings responsibly and do not test systems without authorization.

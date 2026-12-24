# Mandatory Rule: Release Readiness

Do not recommend release until:
- Release build compiles reproducibly and signing/configuration are verified.
- Critical/high defects are resolved or explicitly accepted by the owner.
- Functional, regression, compatibility, privacy and security checks have results.
- Microphone permission, sensitive-field restrictions, online disclosure and history controls are verified.
- Keyboard setup instructions and known limitations are documented.
- App/package identifiers, versioning, icons, store listing, privacy disclosures and support contact are reviewed.
- No secrets or debug-only configuration are present in the release artifact.
- Offline capability is claimed only for tested models/devices and documented constraints.
- Rollback/support plan and release notes are prepared.

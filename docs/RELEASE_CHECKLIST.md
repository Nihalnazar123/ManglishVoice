# Release Checklist — Manglish Voice

To be completed during **Phase 15 — Release Preparation**:

- [ ] `versionCode` and `versionName` configured.
- [ ] Package name verified as `com.manglishvoice`.
- [ ] Minimal Android permissions reviewed (`AndroidManifest.xml`).
- [ ] No API keys, tokens, or debug endpoints present in APK/AAB.
- [ ] Cleartext HTTP traffic disabled in release network security config.
- [ ] Logging of speech/text payloads stripped in release builds.
- [ ] R8/ProGuard rules verified for Compose, Hilt, Room, Retrofit, and IME service.
- [ ] Privacy policy drafted and accurate for shipped online/offline modes and history storage.
- [ ] Offline-only mode verified to never silently call online endpoints.
- [ ] Password/sensitive field voice-capture blocking verified on real device.
- [ ] End-to-end physical device smoke test passed (WhatsApp, Gmail, Telegram, Instagram).
- [ ] Release signing configured securely outside version control.
- [ ] Release APK / AAB generated and verified.
- [ ] All mandatory QA scenarios in [TEST_CASES.md](TEST_CASES.md) marked Pass (or accepted limitations documented).

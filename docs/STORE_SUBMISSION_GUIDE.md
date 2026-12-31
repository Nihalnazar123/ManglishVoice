# Store Submission Guide — Manglish Voice v0.5.1

Use this guide to publish **Manglish Voice** on free Android app stores and distribution platforms.

## Shared App Information
| Field | Value |
|---|---|
| Display Name | `Manglish Voice` |
| Package ID | `com.manglishvoice` |
| Version Name | `0.5.1` |
| Version Code | `7` |
| Min Android SDK | `26` (Android 8.0+) |
| Target Android SDK | `35` (Android 15) |
| License | `Apache-2.0` |
| Source Code | `https://github.com/Nihalnazar123/ManglishVoice` |
| Release URL | `https://github.com/Nihalnazar123/ManglishVoice/releases/tag/v0.5.1` |
| APK Asset | `ManglishVoice-v0.5.1-signed-release.apk` (`12,183,859` bytes) |
| APK SHA-256 | `4fcc6c6fcfe3d029e8bc391b82dfa43e9db028633f562bbac9adfd03204b830f` |
| Signer Cert SHA-256 | `e3dede872571cde96c7fbf65abbb2891332db370905e373e96e04b4ddca6eb87` |
| Store Icon | `fastlane/metadata/android/en-US/images/icon.png` (`512x512` PNG) |
| Fastlane Metadata | `fastlane/metadata/android/en-US/` |

> **Third-party licenses:** TinyASR (`Apache-2.0`), English dictionary `dwyl/english-words` (`The Unlicense / Public Domain`). No proprietary Google Play Services or tracking SDKs are included.

---

## 1. IzzyOnDroid (Fastest free open-source store)
1. Ensure this branch (`LICENSE` + `fastlane/metadata/android/en-US/`) is merged into `main`.
2. Open a new issue at **https://codeberg.org/IzzyOnDroid/repodata/issues** (verified active — click **New Issue** after signing in to Codeberg) using the template below:

```markdown
- [x] The app is available under an OSI-approved open-source license (Apache-2.0).
- [x] The app is free of charge and contains no ads or trackers.
- [x] Prebuilt APKs are published on GitHub Releases.

### App Details
- **Name:** Manglish Voice
- **Package ID:** `com.manglishvoice`
- **Source Code:** https://github.com/Nihalnazar123/ManglishVoice
- **License:** Apache-2.0
- **Releases:** https://github.com/Nihalnazar123/ManglishVoice/releases
- **Latest APK:** https://github.com/Nihalnazar123/ManglishVoice/releases/download/v0.5.1/ManglishVoice-v0.5.1-signed-release.apk
- **Category:** Writing / Keyboard
- **Metadata:** Available in repo at `fastlane/metadata/android/en-US/`

### Description
Malayalam-to-Manglish voice keyboard with English code-switching preservation, unified English + Manglish suggestions (370k offline Unlicense dictionary), optional offline TinyASR Malayalam speech recognition (Apache-2.0), and automatic input-type-aware keyboard layouts.
```

---

## 2. F-Droid (Largest free open-source store)
1. Ensure `LICENSE` and `fastlane/metadata/android/en-US/` are merged into `main`.
2. Submit an RFP issue at **https://gitlab.com/fdroid/rfp/-/issues/new** (or open a merge request in **https://gitlab.com/fdroid/fdroiddata**).
3. Include these build notes so F-Droid maintainers can build from source:
   - Pure AndroidX + Jetpack Compose + Kotlin (no proprietary GMS/Firebase dependencies).
   - Native library `libtinyasr_jni.so` is built from Apache-2.0 source (`dkaraush/tinyasr` pinned at `c2e03f2`) using `scripts/build_tinyasr_android.sh` (Rust + Android NDK `27.2.12479018`).
   - English dictionary asset (`app/src/main/assets/en_words.bin`) is sourced from `dwyl/english-words` (The Unlicense).
   - Optional TinyASR Malayalam model pack is downloaded by the user inside the app (verified via SHA-256).

---

## 3. Amazon Appstore (Free $0 Developer Account)
1. Sign up/sign in at **https://developer.amazon.com/apps-and-games**.
2. Click **Add a New App → Android**.
3. Fill in:
   - **Title:** `Manglish Voice`
   - **Category:** Utilities / Keyboard (or Productivity)
   - **Short Description:** Copy from `fastlane/metadata/android/en-US/short_description.txt`
   - **Full Description:** Copy from `fastlane/metadata/android/en-US/full_description.txt`
   - **Icon:** Upload `fastlane/metadata/android/en-US/images/icon.png` (`512x512`)
   - **Screenshots:** Upload 3–5 phone screenshots showing QWERTY keyboard, bilingual suggestions, voice waveform overlay, numeric/phone layout, and companion app.
   - **APK:** Upload `ManglishVoice-v0.5.1-signed-release.apk`
   - **Privacy Policy:** State clearly that typing/passwords are never collected or uploaded; voice recognition runs locally (TinyASR) or via the Android system recognizer only when the user taps the mic.

---

## 4. Uptodown & APKPure (Free Third-Party APK Stores)
- **Uptodown Developers:** **https://developers.uptodown.com/**
- **APKPure Developer Console:** **https://developer.apkpure.com/**

Use the exact same details as Amazon Appstore above:
- Signed APK: `ManglishVoice-v0.5.1-signed-release.apk`
- Icon: `fastlane/metadata/android/en-US/images/icon.png`
- Short & Full Descriptions: `fastlane/metadata/android/en-US/`
- Release Notes: `fastlane/metadata/android/en-US/changelogs/7.txt`

---

## 5. Firebase App Distribution (Optional — Private Beta Testers)
Only needed if you want to invite private testers by email separately from public GitHub Releases:
1. Create a free Firebase project at **https://console.firebase.google.com/**.
2. Add an Android app with package ID `com.manglishvoice`.
3. Open **App Distribution** → upload `ManglishVoice-v0.5.1-signed-release.apk` → add tester emails/groups.

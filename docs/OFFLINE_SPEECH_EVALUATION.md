# Offline Malayalam Speech Recognition Evaluation (Phase 10)

**Last updated:** 2026-12-30  
**Status:** Evaluated — **No offline Malayalam model is bundled or claimed verified yet.**

## 1. Real-Device Baseline Finding (`SM_M356B`, Android 16 / API 36)

During Phase 5 testing on the connected **Samsung Galaxy M35 5G (`RZCX91CVFZR`)**:
- Online recognition via `com.google.android.tts` (`GoogleTTSRecognitionService`) **worked** for `ml-IN`.
- On-device recognition logged:
  ```text
  SodaSpeechRecognizer: Failed to get language pack of required locale: error 12
  ```
- In airplane mode, recognition failed cleanly with `net::ERR_INTERNET_DISCONNECTED` and the UI displayed `Network unavailable for speech`.

## 2. Candidate Evaluation Matrix

| Candidate | Licence | Malayalam (`ml-IN`) Support | Approx. Model Size | APK Impact | Verdict |
|---|---|---|---|---|---|
| **Android On-Device `SpeechRecognizer` (API 31+)** | Platform | Device/pack dependent | OS-managed | 0 MB | Preferred zero-bloat option when the user installs Google's `ml-IN` pack. Not preinstalled on `SM_M356B`. |
| **Vosk** | Apache 2.0 | Limited / small community packs | ~50–150 MB | Medium (downloadable) | Needs real-world WER benchmark before committing. |
| **Whisper (`whisper.cpp` quantized)** | MIT | Good in `small` / `medium`; weaker in `tiny`/`base` | ~180 MB – 1.5 GB | High (must be optional download) | Best open offline candidate if optional model download & RAM budget are approved. |
| **IndicConformer / AI4Bharat IndicWhisper** | Check per checkpoint | Strong Malayalam ASR | ~250 MB – 1 GB+ | High / server-better | Strong candidate for optional backend GPU hosting or future on-device ONNX conversion. |
| **TinyASR (`dkaraush/tinyasr` + `TelegramMessenger/TinyASR`)** | **Apache 2.0** (verified) | Malayalam (`ml`) in `ta-te-kn-ml.tzf.gz` | ~37 MiB + ~1.9 MiB VAD | Low (optional download) | **Selected for v3 offline evaluation.** See [TINYASR_EVALUATION.md](TINYASR_EVALUATION.md). |

## 3. Product & Privacy Enforcement

Implemented in `RecognitionMode.kt` and `SpeechModeRouter.kt`:
- Modes: `AUTO`, `ONLINE`, `OFFLINE`.
- **No silent online fallback:** When the user selects `OFFLINE`, if no verified offline model or `ml-IN` language pack is installed, the router returns `RouteDecision.Blocked(...)` instead of sending audio to the network.
- **Honest UI policy:** Offline Malayalam support will only be advertised as active on devices where `OfflineAvailability.Available` is verified in airplane mode.

## 4. Recommended Next Steps (Deferred Until Approved)

1. Test downloading Google's offline Malayalam (`ml-IN`) language pack on `SM_M356B` and re-run airplane-mode speech test.
2. If device-independent offline ASR is required, prototype an optional downloadable `whisper.cpp` (`small` quantized) engine behind `SpeechEngine` and benchmark memory, latency, and WER on real Malayalam utterances.

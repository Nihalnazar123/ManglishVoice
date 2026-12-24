# Skill: Malayalam Speech Recognition

## Scope
Recognize Malayalam speech and return Malayalam-script text as the intermediate result. Recognition is not transliteration and not translation.

## Implementation guidance
- Start by evaluating Android `SpeechRecognizer` with locale `ml-IN`; check device/provider availability and on-device support at runtime.
- Treat provider support and quality as device-dependent. Do not assume locale availability means reliable Malayalam recognition.
- Define a provider-neutral interface with start, stop, cancel and structured callbacks/states.
- Handle permission denied, recognizer unavailable, audio busy, no speech, partial results, final results, timeout, network failure and service destruction.
- Prevent duplicate callbacks and stale results. Associate each session with an ID/generation token.
- Provide visible recording/listening/stopping/error states and an explicit stop/cancel action.
- If evaluating `AudioRecord`, Vosk, Whisper or cloud providers, document exact model/provider version, licence, size, language support, latency, memory and privacy implications.
- Do not store raw audio unless a separately approved feature requires it and the user has clear control.

## Test data
Create consented Malayalam test utterances covering common words, sentence lengths, accents/dialects, background noise, code-switching, numbers and punctuation. Record expected transcripts and measure word/character error rates where feasible.

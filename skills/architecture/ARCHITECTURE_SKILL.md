# Skill: Application Architecture

## Recommended boundaries
- Presentation: Compose screens, keyboard view state and ViewModels.
- Domain: use cases and domain models for recognition, transliteration, correction and insertion decisions.
- Data/platform: Android speech adapters, API clients, Room/DataStore repositories and platform IME integration.

## Core interfaces to consider
- `SpeechRecognizer` / `SpeechRecognitionDataSource`
- `Transliterator`
- `ManglishCorrector` (optional, user-controlled)
- `HistoryRepository`
- `KeyboardInsertionGateway`

Keep these interfaces small and independently testable. Do not over-engineer a small feature. Use dependency inversion where it enables provider substitution or reliable tests. Define data flow, ownership, cancellation and error contracts before implementation. Avoid circular dependencies and UI code in domain logic.

# Skill: Kotlin Engineering

- Prefer immutable data, small cohesive classes, sealed result/state types and explicit interfaces.
- Use structured concurrency; tie jobs to an appropriate lifecycle and cancel them when work is no longer relevant.
- Use `suspend` functions and `Flow` for asynchronous operations where suitable; do not block the main thread.
- Make errors explicit (sealed error types or `Result` where appropriate); avoid swallowing exceptions.
- Keep platform APIs behind adapters to make business logic unit-testable.
- Avoid global mutable state, `GlobalScope`, unnecessary singletons and unsafe casts.
- Use dependency injection consistently; do not mix multiple DI patterns without a reason.
- Add KDoc for non-obvious public interfaces and document important threading/lifecycle assumptions.
- Run formatting, lint, unit tests and compile checks available in the project.

# Mandatory Rule: Code Review & Maintainability

- Prefer small, cohesive, single-purpose classes and functions.
- Use descriptive names and explicit types at public boundaries.
- Avoid duplicated business logic, unexplained constants, dead code and broad catch-all exception handling.
- Do not suppress compiler/lint warnings without documenting the reason.
- Keep secrets, user text and audio out of logs and crash breadcrumbs.
- Review nullability, threading, cancellation, lifecycle, resource cleanup and Unicode handling.
- Add comments for non-obvious decisions, not line-by-line narration.
- Run formatter, lint, compile and relevant tests before declaring completion.

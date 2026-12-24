# Skill: Local Data & Persistence

- Use Room for structured conversion history if history is approved; use DataStore for preferences.
- Define retention, ordering, pagination, migration and clear-history behaviour before implementation.
- Store only what the feature needs. Do not store raw audio by default.
- Consider whether history should be disabled by default or explicitly enabled; obtain product/privacy approval.
- Use parameterized queries/Room APIs, safe migrations and background dispatchers.
- Test insert/read/update/delete, empty state, large history, migration, process recreation and clear-all.
- Ensure user-visible delete/clear actions actually remove the relevant local records. Do not log content.

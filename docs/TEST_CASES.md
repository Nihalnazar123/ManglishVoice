# Test Cases — Manglish Voice

| ID | Scenario | Expected Result | Phase | Status |
|---|---|---|---|---|
| TC-01 | Enable Manglish Voice | Keyboard appears in Android keyboard settings | 3 | Not Tested |
| TC-02 | Select keyboard | Manglish Voice opens in supported text fields | 3 | Not Tested |
| TC-03 | Microphone permission granted | Recording can start from keyboard | 5 | Not Tested |
| TC-04 | Microphone permission denied | Useful explanation is shown; no crash; routes to app settings/permission | 5 | Not Tested |
| TC-05 | Speak Malayalam (`നാളെ ഞാൻ ഓഫീസിൽ വരും`) | Malayalam Unicode recognition result is produced | 5 | Not Tested |
| TC-06 | Tap Stop | Recognition finishes cleanly and enters processing | 5/7 | Not Tested |
| TC-07 | Transliteration | Malayalam becomes Manglish (`Naale njan office-il varum`), not English translation | 6 | Not Tested |
| TC-08 | Correction enabled | Conservative correction improves spelling/spacing without altering meaning/dialect | 8 | Not Tested |
| TC-09 | Correction disabled | Raw transliteration is inserted unchanged | 8 | Not Tested |
| TC-10 | Correction fails/times out | Falls back cleanly to raw transliteration | 8/9 | Not Tested |
| TC-11 | Direct insertion | Text appears automatically in active field (no copy/paste, no confirmation dialog) | 7 | Not Tested |
| TC-12 | Change app/field during recording | Old result is NOT inserted into the new field | 4/7 | Not Tested |
| TC-13 | Double Stop tap | No duplicate text insertion | 7 | Not Tested |
| TC-14 | Network unavailable (Auto/Online) | Clear error or honest offline fallback message | 5/10/12 | Not Tested |
| TC-15 | Network unavailable (Offline-only) | Never silently uses online processing | 12 | Not Tested |
| TC-16 | Password / sensitive field | Voice capture is unavailable/disabled | 4 | Not Tested |
| TC-17 | Clear history | All stored conversion history is removed | 11 | Not Tested |
| TC-18 | History disabled | New conversions are not persisted | 11/12 | Not Tested |
| TC-19 | Unicode-safe backspace | Surrogate pairs / Malayalam characters delete cleanly without corruption | 4 | Not Tested |
| TC-20 | Screen rotation during recording | Lifecycle handled safely; no crash or stale insertion | 13 | Not Tested |

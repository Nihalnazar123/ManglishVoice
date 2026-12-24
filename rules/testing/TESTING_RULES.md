# Mandatory Rule: QA Evidence & Defect Management

- Every requirement must have observable acceptance criteria and linked test coverage.
- Test happy path, negative path, boundary values, interruption, recovery and regression.
- Record environment, app build/commit, device/API, preconditions, steps, expected and actual results.
- Use PASS only after execution with evidence; otherwise use NOT TESTED or BLOCKED.
- A test failure is not automatically a product defect until environment/test-data issues are considered; document diagnosis.
- Defects must include title, module, environment, preconditions, reproducible steps, expected/actual, frequency, severity/priority and safe evidence.
- Verify fixes on the relevant build/device and run impacted regression.
- Never place real personal speech, private messages, tokens or credentials in reports.

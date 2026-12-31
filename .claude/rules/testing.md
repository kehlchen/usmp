# Testing Rules

- Test logic, persistence, API integration, and error paths separately.
- Use temporary isolated databases.
- Add regression tests for fixed bugs.
- Never write tests that only assert non-null or merely execute code without meaningful outcome assertions.
- Real server behavior requires Paper integration tests; do not claim a mock-only test proves Paper event semantics.

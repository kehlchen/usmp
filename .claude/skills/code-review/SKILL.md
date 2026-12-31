---
name: code-review
description: Use to review a diff for correctness, regressions, security, threading, persistence, and architecture.
---


# Code review checklist

Review the diff, not just the author's summary.

- Functional correctness and edge cases.
- Main-thread/async safety and race conditions.
- Database transactions, idempotency, and crash recovery.
- Item duplication/loss and inventory click paths.
- Permission checks at service boundary.
- Module cleanup and dependency handling.
- Configuration validation and backwards compatibility.
- Public Paper API correctness and deprecations.
- Performance: no world scans/per-tick work/unbounded tasks.
- Localization and user-facing message handling.
- Tests with real assertions; identify missing integration tests.
- Documentation and migrations.

Classify findings as Critical / High / Medium / Low. Do not rewrite code while reviewing unless asked.

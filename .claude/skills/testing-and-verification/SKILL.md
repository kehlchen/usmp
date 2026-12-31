---
name: testing-and-verification
description: Use after implementing a feature, fixing a bug, or before committing/releasing. It defines test selection and verification reporting.
---


# Verification workflow

1. Identify changed code and affected modules.
2. Run focused unit tests first.
3. Run repository/database tests if persistence is touched.
4. Run Paper integration tests for event, inventory, world, player, entity, scheduler, chunk, or plugin lifecycle behavior.
5. Run `./gradlew check`.
6. Inspect logs and test reports, do not rely only on exit status if tests were skipped.
7. If a test cannot run (e.g. no integration server), record it as unverified, not passed.
8. Report exact commands, passed/failed/skipped counts, and remaining risks.

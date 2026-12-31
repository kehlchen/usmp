# Performance and Security Audit

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Audit for main-thread I/O, unsafe async Bukkit access, world scans, per-tick loops, unbounded queues, listener leaks, item duplication/loss, spoofing, race conditions, SQL injection, permission gaps, admin bypass, secret goal leaks, web auth and crash recovery. Report severity/evidence/reproduction. Fix only agreed scope with regression tests.

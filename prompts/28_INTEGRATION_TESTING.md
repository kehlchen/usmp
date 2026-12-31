# Real Paper Integration Test Harness

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Design a real Paper server test harness matched to `paperApiVersion` and Java. Isolated temp worlds/db, automated download/start/stop, readiness checks, plugin install, deterministic test bridge, logs/timeouts and CI strategy. Check current compatibility before selecting MockBukkit or other tools. Distinguish unit and integration test tasks; do not claim mocks prove server semantics.

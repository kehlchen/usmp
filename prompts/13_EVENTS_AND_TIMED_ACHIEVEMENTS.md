# Timed Events and Region-bound Achievements

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement restart-safe scheduled events with timezone, start/end, recurrence, immutable instance ID, optional region, objectives, participant tracking and rewards. Missed/failed personal attempts are archived for that instance and may retry next instance. No permanent chapter gates depend on attendance. Test DST, boundaries, restart recovery, region edges and duplicate callbacks.

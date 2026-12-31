# Central AFK and Sleep System

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement central AFK service based on meaningful activity, configurable timeout, manual status, AFK tab suffix and shared active-player state. Sleep percentage counts active non-AFK players only. Reuse activity state for scaling and optional playtime exclusion. Test false positives, state resets, join/quit and sleep quorum.

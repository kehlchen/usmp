# Configurable Ender Dragon Challenge

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement optional multi-phase Dragon Challenge via public Paper API first. Configure health, phases, telegraphed abilities and crystal behavior. Track qualified participants and integrate with Goal/Achievement events. Do not use NMS/reflection by default; document limitations and alternatives. Test encounter lifecycle and progress on real Paper server.

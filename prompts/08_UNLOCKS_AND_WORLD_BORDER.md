# Unlock Engine and Dynamic World Border

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement declarative unlock adapters (dimension, craft, use, equip, trade, interact, mechanics). Never delete previously owned items. Add per-world center/diameter, monotonic expansion, goal-type increments, recurring opt-in, idempotency, persistence and history. Validate all relevant item acquisition/use paths. Test on Paper.

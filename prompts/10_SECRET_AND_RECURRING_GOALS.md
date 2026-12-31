# Secret Goal Pools and Recurring Goals

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement per-chapter random secret pools with persisted draws without replacement, pool version, hidden-until-discovered state and configurable refill/count. Implement recurring goals with unique immutable instances, intervals, cooldowns, history, contributor records and optional border expansion. Inject clock and random source for deterministic tests.

# Goal Engine and State Machine

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement Major (all mandatory), Minor (N-of-M), Optional (non-blocking), Secret (pool-drawn), Recurring (unique instances). Support automatic/manual/hybrid/event detection contracts, stable IDs, states, submissions, categories, prerequisite logic and idempotent transactional completion. Add graph/config validation and pure unit tests.

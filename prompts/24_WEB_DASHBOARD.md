# Optional Web Dashboard and API

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Design optional Web API separated from plugin DB. Public read-only: chapter/goals/tree/border/history/events/museum/stats. Admin authenticated least-privilege: goal editing, approvals, chapter/unlock/event/module administration. Add versioning, validation, rate limits, audit, idempotency, hidden secret protection, TLS/deployment docs. Plugin works without dashboard. Do not expose DB directly.

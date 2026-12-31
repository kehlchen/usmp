# NoAdmin and Audit Logging

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement survival/admin mode separation, least-privilege permissions and durable audit for gamemode, teleports, item grants, inventory inspection/modification, world edits, bypass, force-completion, approvals and economy adjustments. Optional admin players may be excluded from progress/leaderboards. Bypass default deny and always audited. Never claim perfect prevention.

# Release and Long-term Maintenance

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Create release workflow with versioning, changelog, compatibility matrix, schema/config migrations, backup/restore, rollback, release candidate, previous-version upgrade tests and deprecation policy. Never reset player/progression data. Do not publish/push without explicit approval.

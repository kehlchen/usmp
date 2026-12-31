# Permissions, Localization and Config Quality

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Standardize `ultimatesmp.*` permissions, least privilege, service-level checks, localized Adventure messages, config schema/default/validation and migrations. Invalid configs must produce actionable errors, not silent resets. Update docs/examples and add tests for permissions, locale fallback and migration.

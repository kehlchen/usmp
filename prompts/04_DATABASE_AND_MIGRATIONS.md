# Database Abstraction and Migrations

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement SQLite default plus optional MySQL/MariaDB abstraction, repositories, transactions, bounded async DB execution, versioned migrations, UTC timestamps, prepared statements, idempotency keys, backups and restore. Avoid designing every future table now. Test fresh DB, upgrade, failure rollback, restart, concurrency, backup and restore.

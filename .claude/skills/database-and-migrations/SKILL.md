---
name: database-and-migrations
description: Use when designing schemas, repositories, SQL transactions, data migrations, backups, or recovery.
---


# Database development rules

- Keep domain services independent from SQL and vendor-specific details.
- SQLite is default; MySQL/MariaDB are supported through a deliberate dialect/compatibility layer.
- Use prepared statements, explicit transaction boundaries, schema versioning, and migrations.
- Use UUIDs and stable domain IDs; use UTC timestamps.
- Add unique constraints/idempotency keys for grants, donations, payment, completion effects, and event instances.
- Never block the Paper main thread.
- Test fresh install, upgrade from previous schema, rollback/failure, restart, and duplicate delivery.
- Backup before destructive migrations; never silently drop user data.

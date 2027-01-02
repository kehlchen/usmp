# Technical Architecture – Initial Target

## Architectural shape

Start with a modular monolith packaged as one Paper plugin JAR. Runtime modules are isolated by interfaces/lifecycle and may be split into Gradle subprojects only when useful. Do not introduce multiple JAR/classloader/plugin dependencies without a concrete reason.

Suggested packages:

```text
dev.kehlchen.ultimatesmp
  bootstrap/       plugin entry point and composition root
  api/             stable module contracts and public events
  core/            module registry, services, permissions, commands, config
  persistence/     repositories, transactions, migrations
  progression/     chapters, goal graph, approvals, unlocks
  activity/        AFK and active-player service
  modules/         museum, tree, events, death, essentials, etc.
  integrations/    CoreProtect and optional integrations
  web/             optional API boundary
  common/          IDs, clocks, result types, utilities
```

## Module lifecycle

Each runtime module declares:
- stable ID and version
- required/optional module dependencies
- config schema/defaults
- `load`, `enable`, `disable`, and `unload` semantics
- services/events it publishes/subscribes to
- cleanup ownership (listeners, tasks, commands, GUI sessions, resources)

Activation must validate dependencies before registering anything. Failure must roll back partial registration. Disable must be idempotent and must not delete data.

## Service/event architecture

- Use constructor injection/composition root, not service-locator access everywhere.
- Modules consume narrow interfaces.
- Events are immutable records where possible.
- Event handlers must not perform blocking I/O.
- Publish domain events after durable state transitions.

## Threading

- Paper/Bukkit object access is generally main-thread-affine unless explicitly documented otherwise.
- Do DB/file/network operations on a bounded executor.
- Capture immutable data on the main thread before async persistence.
- Return to the main thread for world/player/entity/inventory changes.
- Avoid unbounded executor queues and per-player/per-tick task proliferation.

## Persistence

- SQLite default, MySQL/MariaDB optional.
- Repository interfaces separate domain from SQL.
- Schema migrations are ordered and versioned.
- Use prepared statements and explicit transactions.
- Store timestamps as UTC epoch/Instant.
- Use stable string IDs and UUIDs.
- Add unique constraints/idempotency keys for achievements, payments, donations, and completion effects.

Implemented infrastructure (package `persistence`, see [PERSISTENCE.md](PERSISTENCE.md)): domain code
uses `Database` and repository interfaces; a bounded executor runs all SQL; the persistence module is
enabled only once the database is ready ([ADR 0008](decisions/0008-persistence-lifecycle.md)).
Backup and restore do not exist yet.

## Managed datapack resources

Some features require versioned Minecraft datapack content (for example, the redesigned advancement tree). Treat these as managed world resources, not arbitrary plugin-owned files:

- Keep generated datapacks under a stable plugin-owned name and version.
- Record ownership and hashes so updates/removal never overwrite or delete another datapack.
- Validate the exact Minecraft pack format and all definitions before activation.
- Back up the previous managed pack before updates and preserve rollback data.
- Use the supported server datapack lifecycle; require a restart when live reload is not verified.
- Preserve unrelated datapacks and third-party namespaces.

## Commands and GUIs

- Central command registration abstraction.
- Permission checks in command/service layer; GUIs are not security boundaries.
- Inventory GUIs must validate click type, holder/session identity, slot, and current player state.
- Prevent shift-click, drag, number-key, offhand, double-click, and creative-mode duplication paths where relevant.
- Close/open GUI sessions cleanly on module disable and player quit.

## Testing layers

1. Pure unit tests for domain rules.
2. Repository/integration tests against temporary SQLite and supported MySQL test service.
3. Paper integration tests on an actual compatible Paper server.
4. Manual multiplayer acceptance tests for high-risk edge cases.

## Architecture decision records

Record decisions with context, decision, alternatives, consequences, and date in `docs/decisions/`.

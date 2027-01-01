# Ultimate SMP – Project Context

> Context snapshot: 2027-01-01. Keep this concise and update it when architecture or implementation status materially changes. The source code, tests, feature checklist, and implementation status remain authoritative.

## 1. Product in one paragraph

Ultimate SMP is a modular Paper plugin for long-lived survival worlds. Its main progression is community-wide and chapter-based (Overworld, Nether, End, Quality of Life). It also includes independent personal and optional systems. The repository is both the plugin codebase and its development workspace: specifications, prompts, agent configuration, Paper documentation tooling, CI, and dashboard prototypes live alongside the plugin.

## 2. Technology

| Area | Current repository configuration |
|---|---|
| Language | Java 25 |
| Server API | Paper; target/API settings live in `gradle.properties` |
| Build | Gradle Kotlin DSL, Gradle wrapper |
| Base package | `dev.kehlchen.ultimatesmp` |
| Group | `dev.kehlchen` |
| Storage target | SQLite default; MySQL/MariaDB optional (not yet implemented in this snapshot) |
| Tests | Unit tests, harness tests, optional real Paper integration tests |
| Web | Static repository dashboard and static in-plugin dashboard preview; backend APIs are not implemented |

Never infer runtime compatibility from a dependency coordinate alone. Check current build files and run the relevant server integration tests.

## 3. Architecture

The intended shape is a **modular monolith** distributed as one Paper plugin JAR. Runtime modules communicate through narrow interfaces, lifecycle-managed services, and domain events. Do not introduce multiple plugin JARs, classloaders, or a parallel module system without a concrete requirement and an ADR.

Intended package boundaries (verify actual tree before editing):

- `bootstrap/`: plugin entry point and composition root.
- `api/`: stable module contracts and public events.
- `core/`: module registry, services, events, permissions, commands, config.
- `persistence/`: repositories, transactions, migrations.
- `progression/`: chapters, Goals, approvals, unlocks.
- `activity/`: AFK and active-player service.
- `modules/`: museum, tree, events, death protection, essentials, etc.
- `integrations/`: optional external integrations.
- `web/`: optional web API boundary.
- `common/`: IDs, clocks, result types, utilities.

Existing core concepts documented/implemented include the plugin bootstrap, module descriptors and lifecycle, dependency validation and startup ordering, lifecycle rollback/cleanup, service registry, typed domain event contracts/dispatcher, and opt-in tracked-lock deadlock diagnostics. Verify exact class names and current state before relying on them.

### Lifecycle and service rules

- Dependencies are validated before module activation.
- Activation failures must roll back registrations/resources.
- Disable must be idempotent and must not delete persisted data.
- Modules own their listeners, tasks, commands, services, subscriptions, GUI sessions, and resources.
- Use constructor injection and the existing module service registry; avoid static global managers.
- Publish domain events only after durable state transitions.
- Make duplicate event delivery and recovery idempotent where relevant.

## 4. Threading rules

- Never block the Paper main thread with database, filesystem, HTTP, or expensive work.
- Capture immutable player/world data on the correct server thread before asynchronous work.
- Do not access Bukkit/Paper player, world, entity, or inventory objects asynchronously unless the exact API explicitly permits it.
- Return to the correct server thread for world/player/entity/inventory changes.
- Use bounded executors and queues; avoid unbounded task creation and per-tick scans.
- The opt-in deadlock detector only observes explicitly instrumented tracked locks; it does not automatically detect all JVM locks or intrinsic monitors.

## 5. Product-domain boundaries

Two progression systems must remain separate:

1. **Community Goals:** shared server projects, chapter progression, contributors, Progress Tree, and configured world-border expansion.
2. **Minecraft Advancements:** personal vanilla-style milestones per player UUID. They grant normal Minecraft XP points only, once per advancement completion.

An advancement does not complete a Goal, and a Goal does not complete an advancement unless a specific integration is explicitly designed.

Other important constraints:

- Community progression is shared; new players inherit already unlocked chapters.
- Museum physical donations transfer the item; registration-only entries do not.
- Death Protection is not Keep Inventory and must not add automatic `/back`.
- PvP between players is allowed only when both have PvP enabled.
- AFK state is centralized and reused by related systems.
- Kits are optional and disabled by default.
- Terralith is optional, manual-install only, a Paper datapack (not a mod JAR), and unsafe to remove after world generation.

See `AGENTS.md` for the full domain invariants.

## 6. Implementation snapshot

As of the referenced implementation status:

- Workspace scaffold and Gradle/Paper plugin bootstrap exist.
- Core module lifecycle foundation exists, including descriptors, dependency validation, deterministic startup, rollback, shutdown, diagnostics, and tests.
- CORE-03 service registry and domain event foundations exist; durable transition integration, idempotent consumers, optional integration isolation, and external API versioning remain open.
- Persistence/database layer is not implemented.
- Commands, GUIs, full configuration loader, progression engine, and gameplay modules are not implemented.
- Real Paper integration harness exists, but a successful run against a real Paper server is not yet evidenced in the status document.
- Repository Pages dashboard under `dashboard/` is a static project-status dashboard, not the in-plugin community dashboard.
- `src/main/resources/web-dashboard/` is a static frontend preview using mock data. Public/admin APIs, auth, runtime hosting, and real data integration are not implemented.

Always re-check [IMPLEMENTATION_STATUS.md](IMPLEMENTATION_STATUS.md) and the feature checklist before claiming any item is complete. This summary can lag behind active branches and newly merged work.

## 7. Key documents

| Need | Source of truth |
|---|---|
| Mandatory engineering/domain rules | `AGENTS.md`, `CLAUDE.md` |
| Current implementation evidence | `docs/IMPLEMENTATION_STATUS.md` |
| Detailed acceptance criteria | `docs/FEATURE_CHECKLIST.md` |
| Intended architecture | `docs/TECHNICAL_ARCHITECTURE.md` |
| Security and abuse cases | `docs/SECURITY_MODEL.md` |
| Config target design | `docs/CONFIGURATION_DESIGN.md` |
| Test layers and commands | `docs/TEST_STRATEGY.md` |
| Small agent tasks | `docs/AGENT_TASKS.md` |
| Planned implementation prompts | `prompts/README.md`, `prompts/` |
| Architectural decisions | `docs/decisions/` |

## 8. Build and test commands

From the repository root, use the wrapper when available:

```bash
./gradlew test
./gradlew harnessTest
./gradlew check
./gradlew clean check build
```

The real Paper integration task is documented in `docs/TEST_STRATEGY.md`; it requires a compatible runtime and explicit EULA acceptance. Do not report harness tests as real Paper integration tests.

## 9. Working agreement for coding agents

For a normal bounded task:

1. Read `WORKSPACE.md`, this context, and mandatory agent rules.
2. Check Git status and current branch before editing.
3. Read the relevant feature acceptance criteria and implementation status.
4. Inspect the affected code, its direct dependencies, and corresponding tests. Do not recursively audit unrelated packages.
5. Write a short plan and keep changes within scope.
6. Add tests for success, failure, lifecycle, concurrency, and security paths as applicable.
7. Run focused tests, then `./gradlew check` (and build when relevant).
8. Review the diff and update implementation status, checklist, docs, and this context only when materially changed.
9. Never claim unrun tests passed. Never push, merge, or release without explicit approval.

### When a broader analysis is justified

Perform a wider repository audit only when the task changes a cross-cutting contract (module lifecycle, persistence architecture, threading model, public API, security boundary, build system), when the context is demonstrably stale, or when the user explicitly requests a full audit. Record durable findings so later tasks can reuse them.

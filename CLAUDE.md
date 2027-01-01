# Ultimate SMP – Claude Code Instructions

@AGENTS.md

## Workspace context

- Start with `WORKSPACE.md` and `docs/PROJECT_CONTEXT.md` for the repository map and compact architecture/status snapshot.
- Treat the context snapshot as navigation, not proof. Verify relevant implementation and tests before changing code.
- Do not perform a full repository audit for every bounded task. Inspect the assigned feature, its direct dependencies, relevant tests, and required documentation only.
- Expand analysis when a cross-cutting contract is affected, the summary is stale or contradictory, or the user explicitly requests a full audit.
- Do not reread all architecture documents or launch all specialist agents by default. Load domain documents and skills on demand.
- After material architectural or implementation changes, update the context snapshot concisely. Keep detailed progress and acceptance evidence in `docs/IMPLEMENTATION_STATUS.md` and `docs/FEATURE_CHECKLIST.md`.

## Project identity

Ultimate SMP is a modular Paper plugin focused on long-lived survival worlds. The main progression is community-wide and follows four chapters: Overworld, Nether, End, and Quality of Life. The plugin also contains optional independent modules.

## Non-negotiable rules

1. Read the relevant docs and skill before implementing; do not indiscriminately read every document.
2. Do not implement multiple unrelated modules in one task.
3. Do not invent Paper API classes, methods, event names, or signatures. Verify them in local Paper Javadocs / Paper Docs MCP or official Paper documentation.
4. Prefer public Paper API. Avoid NMS, CraftBukkit internals, reflection, and version-specific hacks unless the task explicitly approves them and documents why.
5. Keep runtime modules isolated behind stable APIs and lifecycle contracts.
6. Persist all important state. A restart, crash, module disable, or server upgrade must not silently erase progress.
7. Never block the Minecraft main thread with database, filesystem, HTTP, or expensive computation.
8. Never access Bukkit/Paper world, entity, inventory, or player state asynchronously unless the API explicitly allows it. Use safe snapshots and schedule main-thread work.
9. Every behavior change needs tests. Unit tests alone are insufficient for important Paper event/inventory/entity behavior; add real Paper integration coverage.
10. Update documentation, configuration examples, and migration notes with implementation changes.
11. Run the relevant tests and `./gradlew check` before declaring work complete.
12. Use small Conventional Commits after a completed, verified unit of work. Never push, publish, or create a release without explicit user approval.
13. Never claim a feature is complete if it is only a stub, TODO, or untested mock.

## Project defaults

- Java toolchain: 25.
- Paper API version: configured in `gradle.properties` (`paperApiVersion`).
- Group: `dev.kehlchen`.
- Base package: `dev.kehlchen.ultimatesmp`.
- Gradle Kotlin DSL.
- SQLite is the default storage backend; MySQL/MariaDB are optional.
- Messages should support localization; do not hardcode user-facing text in business logic.

## Workflow

For each task:
1. Inspect `git status`, relevant code, docs, and tests.
2. State the bounded implementation plan and acceptance criteria.
3. Verify external APIs and compatibility assumptions.
4. Implement the smallest complete vertical slice.
5. Add unit, integration, and regression tests as appropriate.
6. Run formatting/static checks, tests, and build.
7. Review the diff for accidental changes, unsafe threading, data-loss risks, and missing docs.
8. Update `docs/IMPLEMENTATION_STATUS.md` and the relevant checklist.
9. Commit only after checks pass. Do not push.

## Git discipline

- Use Conventional Commits: `feat:`, `fix:`, `test:`, `docs:`, `refactor:`, `chore:`.
- Do not amend or rewrite existing commits unless asked.
- Never use destructive Git commands without explicit approval.
- Do not commit credentials, server data, world files, local config, logs, or generated Javadocs.

## Definition of done

A feature is done only when implementation, validation, tests, documentation, configuration examples, integration behavior, and relevant migration/backward-compatibility considerations are covered. Report exact commands run and test outcomes.

## Domain skills

- Use `goal-system-design` for shared community Goals, chapters, and contributor attribution.
- Use `minecraft-advancement-design` for personal Minecraft advancements and XP-point rewards.
- Read ADR 0005 before changing vanilla advancement replacement or its datapack lifecycle.

## Managed third-party content

- Read `docs/integrations/MANAGED_DEPENDENCIES.md` and use the `managed-dependencies` skill for all external plugin/datapack work.
- The default external-content policy is manual. Metadata searches/checks may run, but every artifact download, install, or update requires explicit administrator action and confirmation.
- Distinguish Paper plugin JARs, world datapacks, resource packs and Gradle libraries. They have different installation and lifecycle rules.
- Terralith is a datapack on Paper. Resolve only its datapack artifact for the exact Minecraft version; never install its Fabric/Forge/NeoForge mod JAR.
- Never hot-load or hot-unload plugin JARs. Stage them and require a controlled restart.
- Require explicit owner approval for new external projects and risky updates. Verify provider SHA-512 and validate downloads/archives before installation.
- Terralith is optional, never required, and must never be auto-downloaded or auto-installed, including from a built-in manifest or scheduled task.
- Terralith must display a prominent world-generation warning and must not offer unsafe removal after world generation.

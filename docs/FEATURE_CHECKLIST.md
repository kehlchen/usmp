# Ultimate SMP – Complete Feature Checklist

This document is the feature-by-feature implementation and acceptance checklist for Ultimate SMP. It translates the product specification, module catalog, architecture decisions, and implementation prompts into individually reviewable deliverables.

It is intentionally more detailed than the roadmap. Use it to plan implementation, track progress, review pull requests, test releases, and verify claims made in Modrinth and CurseForge descriptions.

## How to use this checklist

- Every feature has a stable ID. Keep IDs stable when wording or implementation changes.
- A feature is complete only when its required behavior exists, its acceptance criteria are tested, and its documentation/configuration is current.
- Do not tick a box because a class, command, GUI, config option, or placeholder exists. The behavior must work end to end.
- For optional modules, either implement and test the feature or explicitly mark it N/A in the release scope with an explanation. An unchecked optional feature is not included.
- Update this checklist and docs/IMPLEMENTATION_STATUS.md in the same implementation task.
- Add a test reference, implementation reference, and notes for every completed feature. A release must have evidence for every advertised feature.
- Requirements that are not fully specified are marked **SPEC REQUIRED**. Do not invent product behavior; write and approve a dedicated design before implementing them.

### Status legend

| Mark | Meaning |
|---|---|
| [ ] | Not implemented or not yet verified |
| [x] | Implemented and verified against its acceptance criteria |
| [~] | Partially implemented; not release-complete |
| [N/A] | Intentionally excluded from this release, with a reason |

**Current status snapshot (2026-12-31):** the repository is still an early development scaffold. The Core module lifecycle and part of CORE-03 have implementation and unit-test evidence; runtime deadlock diagnostics and a static dashboard frontend have also been added. Persistence, gameplay modules, web APIs, authentication, real Paper integration, and release acceptance remain incomplete. See the implementation notes under CORE-02, CORE-03, and WEB-03. Do not interpret a partial implementation as a release-ready feature.

---

# 1. Platform foundation and plugin core

## CORE-01 – Paper plugin bootstrap and descriptor

**Purpose:** Provide a valid, predictable Paper plugin entry point and package.

Acceptance criteria:
- [ ] The plugin loads on every Paper/Minecraft version advertised by the release.
- [ ] The plugin descriptor has the correct name, version, main class, API compatibility, and author metadata.
- [ ] Startup and shutdown initialize and dispose of owned resources in a deterministic order.
- [ ] Startup failures identify the failing subsystem and do not leave partially registered services or listeners.
- [ ] No planned feature is reported as enabled when its implementation is absent.
- [ ] The plugin version, Gradle version, descriptor version, changelog, and release artifact version agree.
- [ ] A real Paper server test verifies enable, normal operation, disable, and restart.

## CORE-02 – Modular runtime and module lifecycle

**Purpose:** Package the plugin as a modular monolith whose features can be enabled or disabled independently without requiring separate plugin JARs.

Acceptance criteria:
- [x] Every module has a stable ID, descriptor, version, configuration, and declared dependencies.
- [x] Modules declare required and optional dependencies explicitly.
- [x] Missing dependencies, duplicate IDs, and dependency cycles are rejected before activation.
- [x] Startup order is deterministic and respects the dependency graph.
- [x] Module activation either succeeds completely or rolls back all registrations it made.
- [x] Disable and unload are idempotent.
- [x] Disable cleans up listeners, tasks, commands, services, GUI sessions, executors, and other owned resources.
- [ ] Disabling a module never deletes its persisted data. (Persistence is not implemented yet.)
- [x] Modules can be re-enabled without duplicate listeners, commands, tasks, or registrations.
- [x] Diagnostics show each module's state, dependencies, and activation error.
- [x] Tests cover missing dependencies, cycles, failed activation, rollback, cleanup, and re-enable.

**Implementation evidence (2026-12-31):** Core Foundation was merged in PR #6; CORE-03 lifecycle/service cleanup and concurrency hardening followed in PRs #7 and #15. Unit-test evidence is recorded in docs/IMPLEMENTATION_STATUS.md. This is the framework foundation, not a complete Paper-integrated feature runtime. The real Paper enable/disable/restart acceptance test is still outstanding.

## CORE-03 – Service registry, domain events, and module API

**Purpose:** Keep feature modules decoupled through narrow service interfaces and typed events.

Acceptance criteria:
- [x] Modules communicate through explicit interfaces and immutable domain events where practical.
- [ ] Domain rules do not depend directly on Bukkit/Paper objects or SQL. (No domain feature modules exist yet to verify this boundary end to end.)
- [x] Services have clear ownership and lifecycle.
- [ ] Events are published only after the relevant durable state transition succeeds. (Persistence/domain transaction integration is not implemented.)
- [ ] Event handling is safe against duplicate delivery where a retry or recovery path exists. (Idempotent domain consumers are not implemented.)
- [ ] Optional integrations do not become mandatory dependencies for unrelated modules. (No real feature integrations to verify yet.)
- [ ] Public module/API contracts are documented and versioned where external consumers need them.
- [x] Tests verify event ordering, failure handling, and dispatcher/lifecycle concurrency behavior.

**Implementation evidence (2026-12-31):** The type-safe service registry, module-owned registrations, immutable domain-event contracts, deterministic synchronous dispatcher, lifecycle guards, and concurrency protections were merged in PRs #7 and #15. Remaining acceptance gaps are listed in docs/IMPLEMENTATION_STATUS.md.

**Runtime deadlock diagnostics (PR #16):** An opt-in DeadlockDetector and TrackedLock wrapper track explicitly instrumented lock waits/ownership/releases and report detected wait-for cycles. Tests cover constructed deadlocks, contention/reentrancy, disabled mode, and reporter failures. This is diagnostic infrastructure only: raw ReentrantLocks, intrinsic monitors, and third-party locks are not automatically instrumented. The PR records CI validation as pending; do not treat this as proof that all runtime locks are covered.

## CORE-04 – Command framework and permission enforcement

**Purpose:** Provide consistent commands and enforce permissions in the service layer.

Acceptance criteria:
- [ ] Commands have consistent registration, argument parsing, usage, completion, and error messages.
- [ ] Player-only commands reject console use with a useful message; console-capable commands work in headless mode.
- [ ] Permission checks occur in the command and service layers, not only in GUI visibility.
- [ ] Permissions follow a documented ultimatesmp.* namespace and least-privilege model.
- [ ] Administrative bypass permissions are denied by default unless explicitly granted.
- [ ] Tab completion and errors do not reveal hidden Goals, hidden advancements, private data, or unauthorized options.
- [ ] Every privileged state change is audited where required.
- [ ] Tests cover allowed, denied, console, offline-player, malformed-input, and unauthorized GUI/service access.

## CORE-05 – Persistence and database abstraction

**Purpose:** Persist player data and community progression safely across restarts and upgrades.

Acceptance criteria:
- [x] SQLite is supported as the default storage backend.
- [x] MySQL/MariaDB can be selected through a documented storage abstraction.
- [ ] Domain services use repositories rather than depending directly on SQL.
- [x] SQL operations use prepared statements and explicit transactions.
- [ ] Database and file I/O never block the Paper main thread.
- [x] Async work uses bounded executors/queues and has defined failure behavior.
- [x] Schema migrations are ordered, versioned, repeatable where safe, and tested.
- [ ] Stored timestamps use UTC instants; display uses the configured timezone.
- [ ] Stable UUIDs and namespaced IDs are used for durable identities.
- [ ] Critical operations use unique constraints, transaction keys, or another idempotency strategy.
- [x] A fresh database can be initialized without manual SQL changes.
- [x] Existing data survives restart, plugin upgrades, and module disable/re-enable.
- [ ] Failed migrations roll back safely and produce actionable diagnostics.
- [ ] Backup and restore work on a copied database and are tested before release.

Open (see [PERSISTENCE.md](PERSISTENCE.md)): no domain services, durable identities or critical
operations exist yet to satisfy the repository, UUID and idempotency criteria; timestamp display is
not implemented; shutdown may wait for the database ([ADR 0008](decisions/0008-persistence-lifecycle.md));
MySQL/MariaDB cannot roll back DDL; **backup and restore are not implemented**.

## CORE-06 – Configuration schema, validation, and migration

**Purpose:** Make configuration predictable, safe, and maintainable.

Acceptance criteria:
- [ ] Every module documents all configuration keys, types, defaults, and dependencies.
- [ ] Configuration is parsed into validated typed models separate from runtime state.
- [ ] Missing optional values receive documented defaults.
- [ ] Invalid values produce actionable errors with file/key context.
- [ ] Invalid configuration is not silently replaced with defaults if that could destroy operator intent or data.
- [ ] Configuration schema versions and migrations are supported where changes require them.
- [ ] Reload validates the full candidate configuration before applying it.
- [ ] A failed reload leaves the last known-good runtime configuration active.
- [ ] Sensitive values are not printed in logs or exposed in public status output.
- [ ] Example configurations are kept synchronized with the implementation.
- [ ] Tests cover defaults, invalid values, migrations, reload success, and reload rollback.

## CORE-07 – Localization and message formatting

**Purpose:** Make player-facing text translatable and consistent.

Acceptance criteria:
- [ ] Player-facing messages, menus, toasts, errors, and help text use localization keys.
- [ ] A default locale is always available.
- [ ] Missing translations fall back predictably to the default locale.
- [ ] Formatting supports Adventure components and documented MiniMessage usage.
- [ ] Untrusted player text is escaped or sanitized before formatted rendering.
- [ ] User-configurable text cannot inject unintended formatting or interactive actions.
- [ ] Tests cover locale selection, fallback, missing keys, and unsafe formatted input.

## CORE-08 – In-game and console setup wizard

**Purpose:** Let an administrator configure the plugin without hand-editing every file.

Acceptance criteria:
- [ ] One setup/configuration service powers both the Paper inventory GUI and the console setup flow.
- [ ] Setup covers storage selection, module selection, module dependencies, progression options, worlds, borders, and configured spawn/tree locations.
- [ ] Setup provides sensible presets without silently enabling optional systems.
- [ ] Operators can review a summary before writing configuration.
- [ ] Configuration is validated before it is saved.
- [ ] Existing configuration is backed up before replacement.
- [ ] Writes are atomic or recoverable after interruption.
- [ ] Re-running setup does not delete player data, Goal history, or existing database records.
- [ ] Console setup supports flags and interactive prompts.
- [ ] Console setup also works in a headless/non-interactive environment.
- [ ] GUI click, drag, shift-click, number-key, offhand, close, and reconnect paths are validated.
- [ ] Tests cover GUI and console parity, invalid input, backup, rerun, and interruption.

## CORE-09 – Diagnostics and health reporting

**Purpose:** Make it possible to understand why a feature is unavailable or unhealthy.

Acceptance criteria:
- [ ] An authorized administrator can view plugin version, storage state, module state, dependency state, and relevant integration state.
- [ ] Diagnostics distinguish disabled, unavailable, degraded, failed, and healthy states.
- [ ] Errors include actionable context but never expose secrets, database credentials, or unsafe stack traces to players.
- [ ] Health checks do not run expensive blocking work on the server thread.
- [ ] Debug logging is configurable and does not reveal hidden player-facing content.
- [ ] Tests cover missing optional integrations and degraded storage/service states.

---

# 2. Community Goals and shared progression

Community Goals are the shared SMP system. They control community projects, chapter gates, contributor attribution, the Progress Tree, community history, and configured world-border progression. They are not Minecraft's personal advancement tree.

## GOAL-01 – Goal definitions and identity

**Purpose:** Represent community projects and milestones as stable, data-driven definitions.

Acceptance criteria:
- [ ] Every Goal has a stable unique ID and a validated definition.
- [ ] Definitions contain a title, description, category/type, objective, prerequisites, completion policy, and visibility rules as applicable.
- [ ] Definitions can declare automatic, manual, hybrid, or event-based completion detection.
- [ ] Definitions can declare whether completion affects chapters, unlocks, the Progress Tree, history, contributor achievements, or world borders.
- [ ] Effects are opt-in/configured; completing a Goal does not trigger unrelated effects by assumption.
- [ ] Duplicate IDs, missing references, invalid thresholds, and dependency cycles are rejected.
- [ ] A failed definition reload does not partially replace the active Goal set.
- [ ] Definition changes are versioned and do not silently erase completion history.
- [ ] Tests cover valid/invalid definitions and reload rollback.

## GOAL-02 – Goal types

**Purpose:** Support distinct policies for mandatory, threshold-based, optional, hidden, and repeating community work.

Acceptance criteria:
- [ ] **Major Goals:** required community milestones; configured Major Goals marked as required must be completed before the relevant chapter can complete.
- [ ] **Minor Goals:** grouped objectives with a configurable N-of-M or equivalent required-completion threshold.
- [ ] **Optional Goals:** can be completed and recorded but do not block chapter completion by default.
- [ ] **Secret Goals:** remain hidden until their configured discovery condition; hidden details do not leak through player-facing interfaces.
- [ ] **Recurring Goals:** create a new immutable instance for each recurrence and preserve previous instances, completion records, and contributor history.
- [ ] A rejected manual submission is not silently treated as permanent failure of the underlying Goal.
- [ ] Goal type rules are tested independently and in chapter evaluation.

## GOAL-03 – Goal state machine

**Purpose:** Prevent ambiguous or invalid transitions in a Goal's lifecycle.

Acceptance criteria:
- [ ] The state model supports the required lifecycle states, including LOCKED, AVAILABLE, ACTIVE, PENDING_APPROVAL, COMPLETED, and ARCHIVED.
- [ ] Submission/review outcomes distinguish a rejected attempt from a permanently failed Goal.
- [ ] Recurring/event instances can use an EXPIRED state without deleting their history.
- [ ] Only valid transitions are allowed.
- [ ] Completion is idempotent: duplicate event delivery cannot complete or reward the same Goal instance twice.
- [ ] State transitions record timestamps and the responsible player/system/reviewer where relevant.
- [ ] Administrative forced changes are permission-protected and audited.
- [ ] Tests cover valid transitions, invalid transitions, retries, and duplicate completion.

## GOAL-04 – Prerequisite graph and completion rules

**Purpose:** Support meaningful branching community progression.

Acceptance criteria:
- [ ] Goals can depend on other Goals and/or configured chapter state.
- [ ] Prerequisites support ALL, ANY, N_OF_M, and configured thresholds where appropriate.
- [ ] Goal prerequisites are distinct from chapter completion rules and visual tree state.
- [ ] The graph validator rejects cycles and missing node references.
- [ ] Optional and Secret Goals do not block chapter completion unless explicitly configured.
- [ ] A rejected submission does not permanently close a Goal unless a policy explicitly says so.
- [ ] Goal availability is recalculated when relevant prerequisites change.
- [ ] Tests cover branching, converging paths, thresholds, missing nodes, cycles, and optional content.

## GOAL-05 – Goal detection methods

**Purpose:** Allow Goals to be completed automatically, manually, or through a combination of evidence.

Acceptance criteria:
- [ ] Automatic detection uses documented event/condition adapters.
- [ ] Manual Goals allow a player or project lead to submit evidence for review.
- [ ] Hybrid Goals can combine automatic counters with manual verification.
- [ ] Event-based Goals can be linked to a specific immutable event instance.
- [ ] Detection methods are explicit in each Goal definition.
- [ ] Duplicate events and retries do not duplicate progress or completion effects.
- [ ] Cancelled/failed actions do not count unless the Goal rule explicitly defines otherwise.
- [ ] Tests cover all configured detection types and idempotency.

## GOAL-06 – Goal submissions, review, and publication

**Purpose:** Make manual community projects accountable and reviewable.

Acceptance criteria:
- [ ] Players can submit a Goal with required evidence or context.
- [ ] Submissions have a durable pending/reviewed/rejected/completed record.
- [ ] Review actions require a dedicated permission.
- [ ] Submitters cannot approve their own submissions by default.
- [ ] Review decisions record reviewer, timestamp, decision, and optional explanation.
- [ ] Admin-created Goals require publication/review approval by default unless explicitly configured otherwise.
- [ ] Rejected submissions can be corrected and resubmitted under the configured policy.
- [ ] Public and player-facing views do not reveal reviewer-only notes or private evidence.
- [ ] Tests cover unauthorized review, self-approval denial, duplicate submission, resubmission, and audit history.

## GOAL-07 – Dynamic Goal scaling

**Purpose:** Let selected Goals scale to a reasonable active community size without changing their target unexpectedly mid-task.

Acceptance criteria:
- [ ] A Goal may declare a supported scaling policy or remain fixed.
- [ ] Scaling uses documented inputs such as active-player windows and minimum qualifying playtime.
- [ ] Configuration supports an active-player measurement window and minimum account playtime threshold.
- [ ] The resolved target and the inputs used to calculate it are stored when the Goal instance activates.
- [ ] The target remains frozen for that instance; later population changes do not silently change the target.
- [ ] A new recurring instance may calculate a new target using current configured inputs.
- [ ] Tests cover empty population, minimum thresholds, changing population, frozen targets, and recurrence.

## GOAL-08 – Shared Goal progress and new-player inheritance

**Purpose:** Make community progression genuinely shared.

Acceptance criteria:
- [ ] Community Goal completion is stored at the server/community scope.
- [ ] New players see the current completed Goals and chapter state.
- [ ] New players do not need to repeat already completed Major Goals to unlock the current chapter.
- [ ] Inheriting shared progress does not grant contributor credit for work performed before the player joined.
- [ ] Player-specific contribution records remain separate from shared Goal state.
- [ ] Tests cover new joins before and after Goal/chapter completion.

## GOAL-09 – Community history

**Purpose:** Preserve important milestones as a durable record of the server's story.

Acceptance criteria:
- [ ] Goal starts, submissions, approvals, completions, recurring instances, chapter unlocks, configured border changes, and relevant admin corrections are recorded.
- [ ] Records include stable IDs, timestamps, actors, and enough context to explain the transition.
- [ ] History survives restart and supported upgrades.
- [ ] Public history hides private evidence and undiscovered Secret Goal details.
- [ ] Administrative corrections append an audit record rather than silently rewriting history.
- [ ] History can be queried by authorized in-game interfaces and the optional public API.
- [ ] Tests cover persistence, visibility filtering, and event replay.

## CHAPTER-01 – Chapter progression

**Purpose:** Organize the long-term shared SMP journey into distinct stages.

Acceptance criteria:
- [ ] **Chapter I – Overworld** is the largest chapter and covers the start of the civilization, spawn/settlements, infrastructure, farms, storage, villages, raids, structures, biomes, archaeology, collections, and major community builds.
- [ ] **Chapter II – Nether** becomes available after configured Overworld Mastery completion.
- [ ] Nether objectives can cover portals/travel infrastructure, Nether biomes, fortresses, bastions, farms, Piglin trading/resource supply, Ancient Debris/Netherite, and a Nether community project.
- [ ] **Chapter III – End** becomes available after configured Nether Mastery completion.
- [ ] End objectives can cover Stronghold preparation, a community Dragon encounter, gateways, outer islands, End Cities, Elytra, Shulkers, Chorus, End farms, and an Endgame collection/project.
- [ ] **Chapter IV – Quality of Life** is an independent optional branch; it can be configured to unlock after End or progress independently.
- [ ] Chapter completion is calculated from configured community Goal requirements, not personal Minecraft advancements.
- [ ] Optional/Secret Goals do not block chapter completion unless explicitly configured.
- [ ] New players inherit the currently unlocked chapter state.
- [ ] Tests cover all chapter gates, optional branch settings, and newcomer inheritance.

## CHAPTER-02 – Chapter presentation and progress queries

**Purpose:** Make shared progression understandable to players.

Acceptance criteria:
- [ ] Players can inspect current chapter, completed Goals, available Goals, and remaining configured requirements.
- [ ] The interface distinguishes locked, available, active, pending-review, completed, and hidden content.
- [ ] Requirement counts explain N-of-M rules rather than displaying only a percentage.
- [ ] Hidden Goal information is filtered before it reaches the UI or public API.
- [ ] Progress queries do not require expensive full-world scans.
- [ ] Tests cover permission and visibility filtering.

## CONTRIB-01 – Contributor attribution

**Purpose:** Credit the players who actually contributed to a shared Goal.

Acceptance criteria:
- [ ] Automatic Goals can collect qualifying contribution evidence.
- [ ] Manual/build Goals allow reviewer-verified contributor attribution.
- [ ] Contribution policies can define meaningful participation/minimum contribution requirements.
- [ ] Offline contributors can still receive credit when their evidence is valid.
- [ ] Players who were merely online are not automatically credited.
- [ ] New players do not receive retroactive contributor credit when inheriting shared progress.
- [ ] Contribution records are durable and linked to the Goal instance.
- [ ] Manual changes are permission-protected and audited.
- [ ] Tests cover qualifying/non-qualifying players, offline users, duplicates, and reviewer edits.

## CONTRIB-02 – Goal-related personal achievements

**Purpose:** Recognize a player's contribution to a community milestone without confusing it with Minecraft advancements.

Acceptance criteria:
- [ ] Community Goal achievements are granted only to qualifying contributors under the configured policy.
- [ ] A shared Goal completion does not give every online player a personal achievement by default.
- [ ] Grants are idempotent and include the source Goal/instance.
- [ ] These achievements/rewards remain separate from the vanilla-style Minecraft advancement system.
- [ ] Tests cover duplicate completion, offline contributors, and restart recovery.

## UNLOCK-01 – Declarative unlock engine

**Purpose:** Let community progression unlock configured mechanics, dimensions, crafting, or convenience features.

Acceptance criteria:
- [ ] Unlock definitions have stable IDs, prerequisites, and target adapters.
- [ ] Supported adapter families include dimension access, crafting, item use/acquisition, equipping, trading, interacting, and configured mechanics.
- [ ] Each adapter documents exactly which actions are blocked or enabled.
- [ ] Previously owned items are never silently deleted when an unlock policy changes.
- [ ] All relevant acquisition/use paths are considered so an unlock cannot be trivially bypassed through alternate actions.
- [ ] Unlock state is durable and queryable.
- [ ] Personal Minecraft advancements do not unlock community mechanics unless a separate explicit integration is configured.
- [ ] Tests cover each implemented adapter, alternate acquisition/use paths, persistence, and reload.

## BORDER-01 – Per-world world-border progression

**Purpose:** Let eligible community milestones expand the playable area.

Acceptance criteria:
- [ ] Each configured world/dimension has an independent border configuration.
- [ ] Each border has a configured center and initial diameter.
- [ ] Expansion amounts can differ by configured Goal type/category.
- [ ] Only explicitly eligible Goal completions trigger expansion.
- [ ] Recurring Goals must explicitly opt in to border expansion.
- [ ] Expansion is monotonic; normal progression never shrinks the border.
- [ ] Border center remains stable unless an administrator explicitly changes it.
- [ ] Expansion is persisted and idempotent after duplicate events/restarts.
- [ ] Players can see the new border state and relevant milestone history.
- [ ] Tests cover dimensions, increments, center preservation, monotonicity, recurrence, restart, and duplicate completion.

## TREE-01 – Community Progress Tree monument

**Purpose:** Turn shared progression into a visible monument at spawn.

Acceptance criteria:
- [ ] The monument is optional and can be disabled without affecting Goals.
- [ ] It uses curated, versioned block blueprints and defined stages.
- [ ] Roots/foundation, trunk/major milestones, branches/categories, leaves/minor progress, special fruit/secret content, and chapter decorations can represent configured progression.
- [ ] An administrator defines the anchor and protected placement bounds.
- [ ] Blueprints are validated before placement.
- [ ] Administrators can preview a stage before it is applied.
- [ ] Block placement is performed in bounded batches.
- [ ] Rollback is possible for a failed or rejected stage.
- [ ] Arbitrary unbounded world generation is prohibited.
- [ ] Interacting with the monument opens a progress GUI.
- [ ] The visual state is derived from durable Goal state and can be rebuilt after restart.
- [ ] Tests cover bounds, invalid blueprints, preview, placement limits, rollback, and rebuild.

---

# 3. Redesigned vanilla Minecraft advancements

This is a separate, personal Minecraft system. It replaces the default vanilla advancement experience and awards vanilla XP points only. It does not replace community Goals.

## ADV-01 – Vanilla advancement coverage and replacement

**Purpose:** Replace the vanilla advancement content rather than showing two competing trees.

Acceptance criteria:
- [ ] All intended vanilla advancement IDs/tabs are inventoried.
- [ ] Each vanilla advancement is explicitly replaced, mapped to a redesigned equivalent, or intentionally omitted.
- [ ] A coverage matrix proves that no unintended default vanilla tab/content remains.
- [ ] Replacement uses a versioned plugin-managed datapack, not iterator mutation or deprecated UnsafeValues removal methods.
- [ ] Vanilla recipe unlocks remain functional when player-facing vanilla advancement content is replaced or hidden.
- [ ] Disabling the module removes only plugin-owned overrides and restores vanilla advancement behavior.
- [ ] Duplicate toasts and duplicate progress from old vanilla definitions are prevented.
- [ ] Vanilla recipes, structures, mobs, dimensions, statistics, and gameplay mechanics remain intact.
- [ ] Unrelated third-party plugin/datapack advancement namespaces follow a documented allow-list/preservation policy.
- [ ] Behavior is verified on the exact supported Paper and client versions.
- [ ] No claim of complete replacement is made until a real client test confirms it.

## ADV-02 – Advancement tree and definitions

**Purpose:** Provide a curated, familiar Minecraft advancement tree.

Acceptance criteria:
- [ ] Definitions are data-driven and maintainable outside the Java source.
- [ ] Each advancement has a stable namespaced ID.
- [ ] Parent/child relationships are supported and validated.
- [ ] Definitions include title, description, icon, category/tab, and ordering metadata.
- [ ] Frame types include TASK, GOAL, and CHALLENGE.
- [ ] Toast and chat announcement behavior is configurable.
- [ ] Hidden status is supported.
- [ ] Definitions can be localized.
- [ ] Definition format preserves vanilla-like criteria and requirements semantics.
- [ ] Duplicate IDs, missing parents, cycles, invalid icons, and invalid metadata are rejected.

## ADV-03 – Advancement criteria and triggers

**Purpose:** Award progress based on meaningful player actions without polling every tick.

Acceptance criteria:
- [ ] Event-driven triggers cover relevant player lifecycle/statistics, block, item, entity, exploration, combat, farming, and husbandry actions.
- [ ] Supported examples include first join, playtime milestones, death/statistics, place/break/interact blocks, obtain/craft/smelt/consume/use/enchant/repair items, kill/breed/tame/leash/trade/ride/interact with entities, biome/dimension/structure visits, travel distance, fishing, and crop/resource collection.
- [ ] Trigger parameters and predicates are typed and validated.
- [ ] Canceled events do not count unless explicitly documented.
- [ ] Player-caused actions are distinguished from environmental or plugin-caused changes.
- [ ] Counter and unique-set criteria are supported where required.
- [ ] Current inventory possession is not treated as proof of a historical obtain/craft event.
- [ ] No per-tick full-player/entity/world scan is used.
- [ ] Tests cover each implemented trigger family and edge cases.

## ADV-04 – Advancement requirements and partial progress

**Purpose:** Support multi-step goals within a personal advancement.

Acceptance criteria:
- [ ] An advancement can contain one or more criteria.
- [ ] Requirements support vanilla-like ALL/ANY groupings.
- [ ] Partial progress is visible where appropriate.
- [ ] Criteria progress is isolated per player UUID.
- [ ] Parent advancement completion does not falsely complete children.
- [ ] Missing or impossible requirement combinations are rejected during validation.
- [ ] Tests cover each supported requirement combination and progress transition.

## ADV-05 – Personal advancement persistence and definition updates

**Purpose:** Preserve a player's progress even if the server restarts or advancement definitions change.

Acceptance criteria:
- [ ] Progress is stored by player UUID and advancement ID.
- [ ] Partial criteria progress and completion survive restart.
- [ ] Definitions and player progress use versioned persistence/migrations.
- [ ] Module disable/re-enable and plugin reload do not erase progress.
- [ ] Removed definitions preserve earned history and are archived/hidden predictably.
- [ ] Compatible criterion IDs preserve progress across updates.
- [ ] Incompatible criterion changes require an explicit migration.
- [ ] Newly added advancements do not auto-complete based on guessed history.
- [ ] Tests cover restart, migration, removed/changed definitions, and multiple players.

## ADV-06 – XP-point-only reward

**Purpose:** Reward personal advancement completion using normal Minecraft XP points and nothing else.

Acceptance criteria:
- [ ] Each advancement can define an optional non-negative integer XP-point reward; the default is zero.
- [ ] XP is granted through the normal Minecraft player experience system.
- [ ] XP is awarded once per player per advancement.
- [ ] A durable grant journal/marker and recovery protocol prevent duplicate or lost XP across crashes between player XP persistence and plugin-ledger updates; fault-injection tests cover each crash boundary.
- [ ] Reconnects, restarts, duplicate events, reloads, or replay cannot award XP twice.
- [ ] Definition changes do not repay an already claimed reward.
- [ ] No item, money, rank, permission, command, cosmetic, skill point, custom level, or other reward is attached to a Minecraft advancement.
- [ ] The system does not add a separate player-level or advancement-level system.
- [ ] The normal vanilla XP bar may cross vanilla level thresholds; this is ordinary Minecraft XP behavior, not a custom level reward.
- [ ] Tests verify exact XP amounts, zero-XP rewards, and exactly-once behavior.

## ADV-07 – Hidden advancement privacy

**Purpose:** Keep undiscovered advancements genuinely secret.

Acceptance criteria:
- [ ] Hidden title, description, icon, criteria, and XP reward are concealed before discovery.
- [ ] Hidden content is not leaked through tabs, GUI, toast, chat, commands, tab completion, logs visible to players, or APIs.
- [ ] Discovery reveals only the information allowed by the definition.
- [ ] Debug logging does not leak hidden content to players.
- [ ] Tests cover every player-facing surface and public query.

## ADV-08 – Advancement player experience

**Purpose:** Preserve the recognizable Minecraft advancement experience.

Acceptance criteria:
- [ ] The native advancement screen is backed by the redesigned definitions, or a clearly documented custom view is used where native replacement is not technically possible.
- [ ] The /advancements command opens the intended player-facing view.
- [ ] Tabs/categories and parent/child navigation are clear.
- [ ] Frames visually distinguish task, goal, and challenge advancements.
- [ ] Completion toasts and chat notices follow per-definition and global settings.
- [ ] Toast/chat spam is rate-limited where required.
- [ ] Criterion progress and XP-point reward are shown only when visible.
- [ ] All text is localizable.
- [ ] Tests cover GUI navigation, visibility, notification settings, and reconnect behavior.

## ADV-09 – Advancement administration and reload

**Purpose:** Let administrators maintain definitions safely.

Acceptance criteria:
- [ ] Administrators can validate definitions without activating them.
- [ ] Administrators can preview definitions and player-facing visibility.
- [ ] Reload is atomic: invalid definitions leave the previous working set active.
- [ ] The configured definition directory and reload behavior are documented.
- [ ] XP multiplier, if implemented, defaults to 1.0 and cannot create negative rewards.
- [ ] Toast/chat defaults and third-party namespace policy are configurable.
- [ ] Any reset/regrant operation requires dedicated permissions, confirmation, and audit history.
- [ ] Tests cover invalid reload, preview, permissions, and idempotent reward state.

## ADV-10 – Advancement compatibility and integration proof

**Purpose:** Prove that vanilla replacement works on the actual server/client combination.

Acceptance criteria:
- [ ] The exact Paper/Minecraft version is recorded.
- [ ] A real Paper server and real Minecraft client verify the replacement screen and content.
- [ ] Vanilla gameplay still works normally.
- [ ] Third-party advancement compatibility follows the documented policy.
- [ ] Restart, reconnect, resource reload, and plugin reload behavior are tested.
- [ ] Datapack installation, upgrade, disable, rollback, recipe unlocks, and third-party namespace preservation are verified on the target Paper/client version.
- [ ] If full replacement is not possible with supported APIs, limitations and the chosen alternative are documented accurately.

---

# 4. Museum, starter support, and death recovery

## MUSEUM-01 – Museum collections and catalog

**Purpose:** Maintain configurable community collections and discovery goals.

Acceptance criteria:
- [ ] Administrators can define collections, categories, entries, quantities, and metadata.
- [ ] Entries use stable IDs and validated item definitions.
- [ ] The tracker shows global and personal completion, missing entries, donor information, and accepted counts.
- [ ] Rewards are configurable and recorded idempotently.
- [ ] Custom item identity uses plugin-owned persistent metadata where relevant, not display name/lore alone.
- [ ] Collection progress survives restart and definition updates.
- [ ] Tests cover definitions, completion, visibility, persistence, and reward deduplication.

## MUSEUM-02 – Physical donation intake

**Purpose:** Accept actual items into museum custody.

Acceptance criteria:
- [ ] A registered intake location accepts only configured valid items.
- [ ] Accepted items transfer into museum custody/storage.
- [ ] Donor identity, item type, amount, and timestamp are recorded.
- [ ] A failed or interrupted transaction cannot lose or duplicate an item.
- [ ] Full storage, invalid items, partial stack acceptance, and disabled intake are handled.
- [ ] Registered hoppers/automation paths are supported only when explicitly configured.
- [ ] GUI and inventory paths prevent shift-click/drag/number-key/offhand duplication.
- [ ] Tests cover restart during donation, full storage, automation, and race conditions.

## MUSEUM-03 – Registration-only discovery

**Purpose:** Record that a player discovered/owns an item without taking it from their inventory.

Acceptance criteria:
- [ ] Registration verifies the configured item.
- [ ] Registration never removes or transfers the player's item.
- [ ] Repeated registration is deduplicated.
- [ ] Donor/discoverer and timestamp are stored.
- [ ] Invalid, spoofed, or renamed items do not bypass identity validation.
- [ ] Tests prove the inventory remains unchanged on success and failure.

## STARTER-01 – Community-funded starter crate

**Purpose:** Let established players contribute actual supplies for new players.

Acceptance criteria:
- [ ] The starter crate is a recurring community supply Goal.
- [ ] Players can donate eligible items.
- [ ] Stock and shortage status can be inspected.
- [ ] Donor, item, amount, recipient, and claim time are recorded.
- [ ] New players can claim according to configurable eligibility rules.
- [ ] Duplicate claims are prevented across reconnects and restarts.
- [ ] Claims are atomic and recover safely from partial failure.
- [ ] Package contents respect current community unlock restrictions.
- [ ] The plugin does not generate free progression gear by default.
- [ ] Tests cover donations, shortages, claim races, repeat claims, and restart.

## DEATH-01 – Persistent death cache

**Purpose:** Protect a player's death drops without removing the need to recover them.

Acceptance criteria:
- [ ] This is not Keep Inventory.
- [ ] There is no automatic /back teleport; the player must return to the recovery location.
- [ ] Each death creates a separate identifiable cache/record.
- [ ] The cache protects drops from normal despawn, fire, lava, explosions, void loss, chunk unload, and server restart according to the configured policy.
- [ ] Durable snapshots/records are stored and reconciled with in-world entities.
- [ ] Multiple deaths by one player do not overwrite or mix caches.
- [ ] Pickup/claim permissions, expiry, ownership, and admin recovery are configurable and documented.
- [ ] Disconnect, chunk unload, restart, cache expiry, and concurrent pickup paths do not duplicate or lose items.
- [ ] An authorized recovery action is audited.
- [ ] Real Paper integration tests cover death, entity removal, restart, and recovery.

---

# 5. Player activity, sleep, world rules, and PvP

## ACTIVITY-01 – Central AFK detection

**Purpose:** Provide one source of truth for player activity.

Acceptance criteria:
- [ ] Meaningful activity resets the AFK timer; merely being connected does not.
- [ ] The timeout is configurable.
- [ ] Manual AFK status is supported if enabled.
- [ ] Join, quit, reconnect, world change, and activity transitions update state correctly.
- [ ] The player's tab-list name can show a configurable AFK suffix.
- [ ] AFK state is exposed as a service for other modules.
- [ ] Optional playtime/statistics policies can exclude AFK time.
- [ ] Tests cover false positives, state resets, manual changes, and reconnects.

## SLEEP-01 – Active-player sleep percentage

**Purpose:** Calculate sleep requirements using active players rather than idle connections.

Acceptance criteria:
- [ ] The configured sleep percentage is based on active non-AFK players.
- [ ] AFK players do not increase the sleep quorum.
- [ ] The calculation updates when players join, quit, become AFK, or become active.
- [ ] Empty-server and rounding behavior are defined.
- [ ] The normal sleep mechanic remains predictable.
- [ ] Tests cover quorum calculations, rounding, AFK transitions, and player-count changes.

## WORLDRULE-01 – Mob griefing and Creeper block damage

**Purpose:** Protect the server's builds while preserving configurable combat behavior.

Acceptance criteria:
- [ ] Mob griefing is disabled by the requested default.
- [ ] Creeper block damage is disabled by the requested default.
- [ ] Creeper damage to players may remain enabled.
- [ ] The two Creeper behaviors are controlled independently.
- [ ] Rules are configurable per supported world where appropriate.
- [ ] Tests verify both block protection and player damage behavior.

## WORLDRULE-02 – Other explosion, fire, and entity grief rules

**Purpose:** Make destructive world behavior configurable rather than hard-coded.

Acceptance criteria:
- [ ] Enderman block pickup is separately configurable.
- [ ] Ghast block damage is separately configurable.
- [ ] Wither block damage/behavior is separately configurable.
- [ ] TNT and other explosion block damage are configurable.
- [ ] Fire spread and related fire damage rules are configurable.
- [ ] Defaults are documented and match the product configuration.
- [ ] Unrelated entity damage and normal game behavior are not accidentally disabled.
- [ ] Tests cover each implemented rule on a real Paper server.

## COREPROTECT-01 – Optional CoreProtect integration

**Purpose:** Integrate with CoreProtect when installed without reimplementing its functionality.

Acceptance criteria:
- [ ] CoreProtect is detected as an optional dependency.
- [ ] The plugin uses supported CoreProtect API contracts only.
- [ ] Missing CoreProtect does not prevent Ultimate SMP from loading.
- [ ] Integration-dependent actions degrade gracefully and explain unavailable functionality.
- [ ] No CoreProtect implementation is copied/reimplemented inside Ultimate SMP.
- [ ] Compatibility is tested against the advertised CoreProtect version(s).

## PVP-01 – Mutual PvP consent

**Purpose:** Allow player combat only when both participants have enabled PvP.

Acceptance criteria:
- [ ] Each player can enable or disable personal PvP consent.
- [ ] Player-versus-player damage is permitted only when both source and target have PvP enabled.
- [ ] State changes can be locked or blocked during combat according to configured combat-tag rules.
- [ ] Projectile ownership resolves to the actual responsible player.
- [ ] Pets, indirect damage, TNT, potions, and delayed damage follow a documented source/target policy.
- [ ] Environmental damage remains normal.
- [ ] PvP consent is persisted and survives restart.
- [ ] The system does not treat non-player damage as player PvP.
- [ ] Tests cover direct, projectile, pet, potion, TNT, delayed, and environmental damage.

---

# 6. Messaging, personal notebook, and utility commands

## MSG-01 – Private message command

**Purpose:** Let players send a private message to another player.

Acceptance criteria:
- [ ] /msg sends a private message to the selected online player.
- [ ] Sender and recipient are clearly identified.
- [ ] Invalid, offline, self-target, and unauthorized cases are handled.
- [ ] Private messages are not broadcast to unrelated players.
- [ ] Formatting and user-provided text are safely handled.
- [ ] Tests cover sender/recipient feedback and invalid targets.

## MSG-02 – Reply command

**Purpose:** Let a player quickly answer the last private-message conversation.

Acceptance criteria:
- [ ] /r and /reply target the last valid private-message partner according to a documented conversation policy.
- [ ] The reply target is updated correctly for both sent and received messages.
- [ ] Offline or invalid reply targets produce a useful message.
- [ ] Per-player reply state is isolated.
- [ ] Tests cover alternating conversations, offline users, and reconnects.

## MSG-03 – Ignore list (optional)

**Purpose:** Allow players to suppress private contact from selected players.

Acceptance criteria:
- [ ] Ignore is disabled by default unless the operator enables it.
- [ ] A player can add/remove entries and inspect their list.
- [ ] Ignored messages follow a documented sender/recipient feedback policy.
- [ ] Ignore state persists across restart.
- [ ] Staff/system messages and moderation policy are handled explicitly.
- [ ] Tests cover add/remove, persistence, and message filtering.

## NOTEBOOK-01 – Personal persistent notebook

**Purpose:** Give each player a private notebook that survives death and server restarts.

Acceptance criteria:
- [ ] Each player has a private notebook associated with their UUID.
- [ ] The notebook can be opened through a command and, where implemented, a book item.
- [ ] Pages can be created, edited, and navigated.
- [ ] Notes can contain useful text and coordinates.
- [ ] Changes are persisted and survive death, reconnect, and restart.
- [ ] A player can restore/retrieve their notebook through the supported command.
- [ ] Another player cannot read or edit the notebook without explicit authorization.
- [ ] Copying the notebook item cannot duplicate or overwrite canonical notebook data.
- [ ] Concurrent/stale edits do not silently overwrite newer content.
- [ ] Tests cover privacy, persistence, restoration, and duplication paths.

## QOL-01 – Homes

**Purpose:** Let players save personal locations for later travel.

Acceptance criteria:
- [ ] Players can create, list, rename, and delete homes according to configured limits.
- [ ] Each home stores world, coordinates, orientation, and owner UUID.
- [ ] Teleportation validates destination world and safe/allowed location.
- [ ] Permission/unlock limits are enforced in the service layer.
- [ ] Data persists across restart and world unload/reload.
- [ ] Tests cover limits, invalid worlds, deletion, and access control.

## QOL-02 – TPA requests

**Purpose:** Let one player request teleportation to another player.

Acceptance criteria:
- [ ] A player can send a teleport request to an online target.
- [ ] The target can accept or deny the request.
- [ ] Requests expire after a configured timeout.
- [ ] Duplicate, self, offline-target, and conflicting requests are handled.
- [ ] Teleport occurs only after valid acceptance and policy checks.
- [ ] Permission/unlock restrictions are enforced.
- [ ] Tests cover expiry, denial, disconnect, and acceptance.

## QOL-03 – TPHere requests

**Purpose:** Let a player request that another player teleport to them.

Acceptance criteria:
- [ ] A player can request another online player to teleport to the requester.
- [ ] The target must accept unless an explicit permission policy says otherwise.
- [ ] Request expiry, denial, conflict, and disconnect behavior match TPA.
- [ ] Teleport policy and unlock restrictions are enforced.
- [ ] Tests cover direction correctness and unauthorized use.

## QOL-04 – Server warps

**Purpose:** Provide administrator-defined shared teleport destinations.

Acceptance criteria:
- [ ] Authorized administrators can create, edit, and delete server warps.
- [ ] Players can list and use warps they are allowed to access.
- [ ] Warp destination world and location are validated.
- [ ] World unload/missing destination is handled safely.
- [ ] Permissions and chapter unlocks can restrict individual warps.
- [ ] Tests cover permissions, missing worlds, and persistence.

## QOL-05 – Random teleport (RTP)

**Purpose:** Move a player to a valid random location under configured safety rules.

Acceptance criteria:
- [ ] RTP uses configured world, radius/bounds, and attempt limits.
- [ ] Candidate locations are checked for safety and allowed terrain.
- [ ] Teleport search is bounded and does not perform an unbounded main-thread scan.
- [ ] Dimension/chapter/unlock policies are enforced.
- [ ] Failure to find a safe location returns a clear message without moving the player.
- [ ] Tests cover unsafe terrain, bounds, timeouts, and no-result behavior.

## QOL-06 – Trash utility

**Purpose:** Give players a controlled way to discard unwanted items.

Acceptance criteria:
- [ ] The trash interface is clearly identified as destructive.
- [ ] Items are discarded only after intentional user action.
- [ ] GUI drag, shift-click, number-key, offhand, and close paths cannot duplicate items.
- [ ] Any confirmation policy is configurable or documented.
- [ ] Tests cover item disposal and all relevant inventory interactions.

## QOL-07 – Ender chest utility

**Purpose:** Provide an optional command/access route to the player's ender chest.

Acceptance criteria:
- [ ] Access is permission- and unlock-controlled.
- [ ] Players can open only their own ender chest unless an explicit staff permission allows otherwise.
- [ ] Inventory events and close/save behavior are handled safely.
- [ ] Tests cover ownership and permissions.

## QOL-08 – Workbench utility

**Purpose:** Provide an optional portable crafting interface.

Acceptance criteria:
- [ ] Access is permission- and unlock-controlled.
- [ ] The interface follows normal crafting rules.
- [ ] Inventory interactions cannot duplicate or lose items.
- [ ] Tests cover crafting, close, drag, and shift-click paths.

## QOL-09 – Anvil utility

**Purpose:** Provide an optional portable anvil interface.

Acceptance criteria:
- [ ] Access is permission- and unlock-controlled.
- [ ] Normal anvil costs and item rules are preserved.
- [ ] No bypass of configured item/unlock restrictions is possible.
- [ ] Tests cover output, close, invalid inputs, and permissions.

## QOL-10 – Hat utility

**Purpose:** Allow an eligible player to use an item as a cosmetic head item.

Acceptance criteria:
- [ ] Access is permission- and unlock-controlled.
- [ ] The feature does not destroy or duplicate the original item.
- [ ] Invalid armor/item states are handled.
- [ ] Cosmetic use does not grant unintended combat/stat advantages.
- [ ] Tests cover equip/restore and inventory edge cases.

## QOL-11 – Inventory sorting

**Purpose:** Sort supported player inventories consistently.

Acceptance criteria:
- [ ] Sorting scope is explicit (player inventory, supported containers, or both).
- [ ] Items with metadata and custom identity are preserved.
- [ ] Locked/custom items are not deleted or corrupted.
- [ ] Sorting is permission/unlock-controlled.
- [ ] Tests verify deterministic sorting and metadata preservation.

## QOL-12 – Player warps

**Purpose:** Let eligible players publish their own shared travel locations.

Acceptance criteria:
- [ ] Players can create, edit, publish/unpublish, and delete their own warps.
- [ ] Ownership is associated with player UUID.
- [ ] Limits and costs, if any, are configurable and documented.
- [ ] Other players can list/use only published warps they are permitted to access.
- [ ] Moderation and deletion actions are audited.
- [ ] Tests cover ownership, limits, visibility, and permissions.

## QOL-13 – Kits (optional, disabled by default)

**Purpose:** Provide explicitly configured kits without bypassing server progression.

Acceptance criteria:
- [ ] Kits are disabled by default.
- [ ] Every kit is explicitly configured with contents, cooldown, and eligibility.
- [ ] Kit claims are persisted and duplicate-safe.
- [ ] Kits cannot bypass current community unlock restrictions.
- [ ] Kits do not silently grant progression gear or economy value outside the configured policy.
- [ ] Tests cover cooldown, restart, unlock restrictions, and duplicate claims.

---

# 7. Statistics, economy, trading, teams, and cosmetics

## STATS-01 – Lifetime statistics

**Purpose:** Give players a durable personal profile.

Acceptance criteria:
- [ ] Lifetime statistics cover the configured categories such as playtime, blocks, combat, resources, structures, raids, Goals, contributions, museum entries, events, and economy.
- [ ] Only implemented and supported statistics are shown.
- [ ] AFK inclusion/exclusion follows the configured policy.
- [ ] Updates are event-driven or safely aggregated, not based on unbounded scans.
- [ ] Duplicate event delivery does not double-count where idempotency is required.
- [ ] Statistics persist across restarts and supported migrations.
- [ ] Tests cover category aggregation, exclusions, and duplicate events.

## STATS-02 – Seasonal statistics

**Purpose:** Support time-bounded leaderboards without erasing lifetime history.

Acceptance criteria:
- [ ] Seasons have explicit IDs, start/end timestamps, and timezone display rules.
- [ ] Season rollover is restart-safe and idempotent.
- [ ] Seasonal reset does not delete lifetime stats.
- [ ] Late events are handled according to a documented boundary policy.
- [ ] Tests cover boundaries, restart during rollover, and historic seasons.

## STATS-03 – Profiles and leaderboards

**Purpose:** Let players inspect personal and community statistics.

Acceptance criteria:
- [ ] Players can inspect their own profile and permitted public profiles.
- [ ] Leaderboards support configured diverse categories rather than rewarding only combat/grinding.
- [ ] Admin/test accounts can be excluded according to explicit settings.
- [ ] Ties, missing values, privacy, pagination, and update frequency are documented.
- [ ] Leaderboards do not expose private player data.
- [ ] Tests cover sorting, ties, exclusions, and visibility.

## ECON-01 – Optional SMP currency and ledger

**Purpose:** Provide a configurable currency system when the operator enables it.

Acceptance criteria:
- [ ] Economy is optional and disabled by default unless selected during setup.
- [ ] Balances use exact integer/minor-unit or decimal-safe arithmetic; floating-point money is not used.
- [ ] Every balance change has a durable ledger entry.
- [ ] Deposits, withdrawals, transfers, and admin adjustments are transactional.
- [ ] Exchange ratios are configurable; an example policy may be 10 diamonds = 1 SMP coin, but this is not a hard-coded default.
- [ ] Admin adjustments require permissions, reason/context, and audit history.
- [ ] Default rewards do not create uncontrolled currency inflation.
- [ ] Insufficient funds and concurrent updates cannot create negative balances or duplicate value.
- [ ] Tests cover precision, concurrency, rollback, and audit records.

## TRADE-01 – Player-to-player trade

**Purpose:** Let two players exchange items and optional currency safely.

Acceptance criteria:
- [ ] Both participants can inspect the complete offer.
- [ ] Both participants must explicitly confirm.
- [ ] Any change to either offer, inventory, currency amount, or relevant player state invalidates both confirmations.
- [ ] Final exchange is atomic or uses a recoverable transaction/escrow design.
- [ ] Full inventory, disconnect, timeout, restart, plugin disable, and concurrent trade cases are handled.
- [ ] Items and currency cannot be duplicated or lost on partial failure.
- [ ] Trade results are recorded for audit/statistics where configured.
- [ ] Tests cover all failure and race paths.

## TEAM-01 – Teams (SPEC REQUIRED)

**Purpose:** The module catalog lists an optional Teams module, but the current product specification does not define its player-facing behavior.

Before implementation:
- [ ] Write an approved design that defines the team purpose and non-goals.
- [ ] Specify create/disband, ownership/leadership, invitations, membership limits, leave/kick, and offline-member behavior if those capabilities are intended.
- [ ] Specify team visibility, chat, friendly-fire/PvP interaction, storage, permissions, and shared progression interaction if those capabilities are intended.
- [ ] Specify whether teams affect Goals, contributor credit, statistics, economy, or leaderboards.
- [ ] Define persistence, audit, and migration behavior.
- [ ] Add acceptance tests for every approved team action.
- [ ] Do not advertise or implement unspecified team behavior by assumption.

## SHOP-01 – Player shops (SPEC REQUIRED)

**Purpose:** The roadmap lists Player Shops as an optional system, but the current product specification does not define the intended shop model or transaction rules.

Before implementation:
- [ ] Decide whether shops are physical player-owned shops, a GUI market, chest/container shops, or a combination.
- [ ] Define how a player creates, edits, suspends, and removes a shop.
- [ ] Define supported item identity, stock custody, listing quantity, and stock replenishment rules.
- [ ] Define whether prices use the optional SMP currency, physical items, or both.
- [ ] Define fees/taxes, price limits, transaction history, and refund behavior if any.
- [ ] Define owner, buyer, staff, and offline-player permissions.
- [ ] Define world/region restrictions and protection against shop placement abuse.
- [ ] Define atomic stock-and-payment transactions, including disconnect, full inventory, restart, and concurrent purchase behavior.
- [ ] Define how shops interact with player warps, teams, statistics, and audit history.
- [ ] Add security tests for spoofed items, double purchases, double-spend, stock duplication, and rollback.
- [ ] Do not implement or advertise a player-shop feature until its design has been approved and its acceptance tests pass.

## COS-01 – Chat styling and titles

**Purpose:** Provide cosmetic identity options without gameplay advantages.

Acceptance criteria:
- [ ] Cosmetic chat styles and titles are configurable and permission-controlled.
- [ ] Formatting uses safe Adventure components.
- [ ] Cosmetics cannot impersonate staff identities or protected system messages.
- [ ] Cosmetic state persists where intended.
- [ ] Tests cover formatting safety and spoof prevention.

## COS-02 – Prefixes and visual cosmetics

**Purpose:** Provide cosmetic-only visual progression.

Acceptance criteria:
- [ ] Prefixes, visual effects, cosmetic tools, and armor presentation are separate from gameplay stats.
- [ ] Cosmetic items cannot grant combat or gameplay advantages.
- [ ] Cosmetic identity is stored securely and cannot be spoofed through names/lore alone.
- [ ] Cosmetic unlock sources can include community Goals, Secret Goals, events, achievements, and Museum rewards when explicitly configured.
- [ ] Cosmetic reward grants are idempotent and auditable where relevant.
- [ ] Tests cover identity validation, effect cleanup, and permission checks.

---

# 8. Timed events and special encounters

## EVENT-01 – Event scheduling and lifecycle

**Purpose:** Run durable, scheduled server events.

Acceptance criteria:
- [ ] Events have stable definitions and immutable instance IDs.
- [ ] Schedules support timezone, start/end, recurrence, and configured active windows.
- [ ] Stored times use UTC instants; configured timezone is used for display.
- [ ] Events recover correctly after restart or downtime.
- [ ] Event lifecycle and state transitions are explicit.
- [ ] Missed events are handled according to policy rather than silently starting at an unintended time.
- [ ] Tests cover timezone, DST, schedule boundaries, recurrence, and restart recovery.

## EVENT-02 – Event requirements, regions, and participants

**Purpose:** Track participation and event-specific objectives.

Acceptance criteria:
- [ ] Events can define requirements/objectives and participant tracking.
- [ ] Events can optionally be bound to a configured region.
- [ ] Region boundary checks are consistent and tested.
- [ ] Player eligibility and contribution rules are explicit.
- [ ] Duplicate callbacks cannot duplicate participant progress.
- [ ] Tests cover region edges, joining/leaving, offline users, and participation eligibility.

## EVENT-03 – Event achievements and rewards

**Purpose:** Reward event participation without blocking permanent SMP progression.

Acceptance criteria:
- [ ] Event-specific achievements/rewards are configurable.
- [ ] Missed/failed personal achievements may be retried on the next event instance when configured.
- [ ] A result belongs to one immutable event instance.
- [ ] Event attendance is not a permanent chapter gate by default.
- [ ] Rewards are granted once and recorded.
- [ ] Tests cover retries, repeated instances, reward idempotency, and chapter independence.

## DRAGON-01 – Configurable Ender Dragon Challenge

**Purpose:** Provide an optional multi-phase Ender Dragon community encounter.

Acceptance criteria:
- [ ] The encounter can be enabled/disabled independently.
- [ ] Health, phases, abilities, and crystal behavior are configurable within supported API limits.
- [ ] Abilities are telegraphed where the design requires player warning.
- [ ] Encounter start, phase transitions, win, loss, and cleanup are durable/consistent.
- [ ] Qualified participants are tracked; merely being online is not sufficient.
- [ ] Completion can publish explicit Goal/Achievement events without merging the two progression systems.
- [ ] Public Paper API is preferred.
- [ ] NMS/reflection is not used by default; any approved version-specific adapter is isolated and documented.
- [ ] Limitations are documented honestly.
- [ ] Real Paper tests cover encounter lifecycle and participant qualification.

---

# 9. Optional web API and dashboard

## WEB-01 – Public read-only API

**Purpose:** Expose safe community information to a website without coupling the plugin to a web server.

Acceptance criteria:
- [ ] The API is optional; the plugin works fully without it.
- [ ] Public endpoints are read-only by default.
- [ ] Supported public data includes chapters, public Goals, Progress Tree/border status, history, events, Museum progress, and public statistics.
- [ ] Private player data, hidden Secret Goals, evidence, credentials, local paths, and database connection details are never exposed.
- [ ] API routes are explicitly versioned.
- [ ] Responses are validated and bounded.
- [ ] Rate limits and safe error responses are implemented.
- [ ] Tests cover privacy filtering, rate limits, and version compatibility.

## WEB-02 – Authenticated administration API

**Purpose:** Allow authorized remote administrators to manage selected server data safely.

Acceptance criteria:
- [ ] Administrative endpoints require authenticated sessions or API tokens.
- [ ] Authorization uses least privilege and service-level permission checks.
- [ ] Supported actions are explicitly scoped, such as Goal editing, Goal approvals, chapter/unlock/event administration, and module control.
- [ ] Write endpoints validate all inputs and prevent replay/duplicate actions where relevant.
- [ ] Every administrative write is audited with actor and request ID.
- [ ] CSRF/session security is addressed for browser-based administration.
- [ ] Hidden Secret Goal information is returned only to authorized users.
- [ ] Secrets and stack traces are never exposed to public clients.
- [ ] Tests cover authentication, authorization, validation, replay, and audit.

## WEB-03 – Browser dashboard

**Purpose:** Present community progression and approved administration in a web UI.

Acceptance criteria:
- [ ] The dashboard consumes the API boundary and does not write directly to the plugin database.
- [ ] Public pages can show approved chapter, Goal, tree/border, history, event, Museum, and statistics information.
- [ ] Admin pages require the appropriate authenticated permissions.
- [ ] The dashboard can be disabled without affecting in-game plugin behavior.
- [ ] Loading, empty, error, and permission-denied states are handled.
- [ ] Tests cover API integration, visibility, and disabled-service behavior.

**Partial implementation evidence (2026-12-31, PR #17):** A responsive static frontend preview was added under src/main/resources/web-dashboard/, including public pages (Overview, Goals, Chapters, Players, Leaderboards, Museum, Events, History) and separate admin navigation/pages. Navigation, search, filters, mock data, and preview dialogs are local-only. The frontend is not served by the plugin and has no API, authentication, authorization, persistence, or real server data. Therefore none of the end-to-end WEB-03 acceptance criteria above are checked. WEB-01 and WEB-02 remain unimplemented; dashboard end-to-end acceptance is open.
---

# 10. Administration integrity, backups, and external dependencies

## ADMIN-01 – NoAdmin and survival/admin separation

**Purpose:** Improve transparency and reduce abuse of administrator privileges.

Acceptance criteria:
- [ ] Survival/admin mode separation is explicit and documented.
- [ ] Configured admin players may be excluded from progression/statistics where the operator chooses.
- [ ] Privileged bypass is denied by default and requires a separate permission.
- [ ] Admin-mode activation and deactivation are recorded.
- [ ] Gamemode changes are recorded.
- [ ] Teleports are recorded.
- [ ] Item grants and removals are recorded.
- [ ] Inventory inspection/modification is recorded.
- [ ] World edits and configured bypass operations are recorded.
- [ ] Force-completion, Goal approval, contributor edits, and economy corrections are recorded.
- [ ] Audit entries identify actor, action, target, time, and relevant context.
- [ ] Audit data is durable and protected from ordinary player modification.
- [ ] The plugin does not claim that abuse is impossible or that every external admin action can always be detected.
- [ ] Tests cover every implemented audit event and permission boundary.

## BACKUP-01 – Database and configuration backup

**Purpose:** Protect server progression and configuration from data loss.

Acceptance criteria:
- [ ] The database and required configuration files can be backed up.
- [ ] Backups have timestamps and identifiable versions.
- [ ] Backup operations do not block the Paper main thread.
- [ ] Backup consistency is guaranteed for the selected database backend.
- [ ] Restore can be performed into an isolated location first.
- [ ] Restore checks schema/version compatibility before replacing live data.
- [ ] Failed restore leaves the previous live data intact.
- [ ] Backup retention is configurable.
- [ ] Tests cover backup, restore, corrupt backup, and interrupted operations.

## DEP-01 – External dependency provider abstraction

**Purpose:** Let administrators discover and manage approved third-party server content.

Acceptance criteria:
- [ ] Modrinth is the initial provider behind a provider abstraction.
- [ ] Project and version discovery is typed by content type, loader/platform, and exact Minecraft version.
- [ ] Supported artifact types include PAPER_PLUGIN and DATAPACK.
- [ ] Gradle/build-time libraries are out of scope for runtime server dependency management.
- [ ] Version selection is deterministic and records the selected project/version identity.
- [ ] A built-in integration manifest can pin approved projects, versions, publisher, license, source, and compatibility metadata.
- [ ] Administrators can inspect details and warnings before installing.
- [ ] Tests cover filters, compatibility rejection, and provider failures.

## DEP-02 – Dependency management commands and GUI

**Purpose:** Give administrators a controlled interface for managing external content.

Acceptance criteria:
- [ ] Authorized administrators can search supported provider projects.
- [ ] Project details show content type, loader/platform, game version, version, publisher/license metadata, and compatibility warnings where available.
- [ ] Administrators can install, check for updates, update, inspect installed versions, and roll back where safe.
- [ ] Search, download, and API work are asynchronous and bounded.
- [ ] Every install/update/rollback requires explicit owner approval and confirmation; no background artifact installation is permitted.
- [ ] All operations are audited.
- [ ] GUI input paths are validated against spoofing and inventory manipulation.
- [ ] Tests cover permissions, approval, failures, and action history.

## DEP-03 – Safe download and install pipeline

**Purpose:** Treat downloaded plugin JARs and datapacks as untrusted executable/content archives.

Acceptance criteria:
- [ ] Downloads use HTTPS and validate redirects.
- [ ] Private, loopback, link-local, and otherwise disallowed destinations are rejected to prevent SSRF.
- [ ] Download size, timeouts, and archive expansion are bounded.
- [ ] Provider SHA-512 is verified before installation.
- [ ] Archive entries are checked against path traversal, zip-slip, symlinks, and decompression bombs.
- [ ] Files are staged and written atomically.
- [ ] Existing files are backed up before replacement.
- [ ] A durable install ledger records project/version/hash/target/status.
- [ ] Failed operations leave the active installation unchanged or restore the previous version.
- [ ] No network or filesystem I/O blocks the Paper main thread.
- [ ] Tests cover corrupted, oversized, malicious, incomplete, and interrupted downloads.

## DEP-04 – Paper plugin JAR installation

**Purpose:** Stage approved Paper plugins safely.

Acceptance criteria:
- [ ] Plugin JARs are placed into a pending/staging location first.
- [ ] Ultimate SMP never hot-loads or hot-unloads a plugin JAR.
- [ ] A server restart is required before a staged plugin becomes active.
- [ ] The administrator receives a clear pending-restart status.
- [ ] Update and rollback preserve the previous JAR until the new version is verified.
- [ ] Tests cover staging, restart requirement, and rollback bookkeeping.

## DEP-05 – World datapack installation

**Purpose:** Install approved datapacks into a selected world.

Acceptance criteria:
- [ ] A datapack is installed into the selected world's datapacks directory.
- [ ] The target world and artifact version are verified.
- [ ] Reload/restart requirements are communicated clearly.
- [ ] Different worlds can have distinct datapack sets where supported.
- [ ] Backup and rollback behavior is documented and tested.
- [ ] Tests cover wrong target world, invalid archive, reload, and restart.

## DEP-06 – Terralith integration

**Purpose:** Provide a safe, correctly typed optional Terralith setup.

Acceptance criteria:
- [ ] Terralith is resolved as a DATAPACK, not as a Fabric/Forge/NeoForge mod or Paper plugin JAR.
- [ ] The version matches the exact Minecraft game version.
- [ ] An irreversible world-generation warning is shown before installation.
- [ ] The interface recommends installation before world creation/chunk generation.
- [ ] Because removal from a generated world is unsafe, one-click removal is disabled after world generation may have occurred.
- [ ] The system does not promise retroactive regeneration or safe migration of existing chunks.
- [ ] Terralith is optional and never required by default setup.
- [ ] Terralith is never auto-downloaded or auto-installed, including from a built-in manifest or scheduled task; every install requires explicit admin selection and confirmation.
- [ ] Tests verify artifact-type filtering, version match, warnings, and removal safeguards.

---

# 11. Quality, security, testing, and maintenance

## QUALITY-01 – Main-thread and performance safety

**Purpose:** Keep the plugin responsive on real SMP servers.

Acceptance criteria:
- [ ] No blocking database, network, or filesystem I/O runs on the Paper main thread.
- [ ] Bukkit/Paper objects are accessed only on the correct thread according to the API contract.
- [ ] Immutable data is captured before async work and server objects are not accessed unsafely off-thread.
- [ ] There are no unbounded per-tick scans of players, entities, inventories, chunks, or worlds.
- [ ] Schedulers, queues, and executors are bounded and cleaned up.
- [ ] Frequent updates can be coalesced without losing durable progress.
- [ ] Performance is measured on representative player/world counts.
- [ ] Tests or profiling evidence support performance claims.

## SECURITY-01 – Input, inventory, and transaction security

**Purpose:** Prevent duplication, loss, spoofing, and unauthorized state changes.

Acceptance criteria:
- [ ] Player input, config files, GUI actions, API requests, and database records are treated as untrusted.
- [ ] Custom item identity uses secure plugin-owned metadata where appropriate.
- [ ] Display names/lore are never the sole authenticity check.
- [ ] GUI holder/session identity and every inventory input path are validated.
- [ ] Shift-click, drag, number keys, offhand, double-click, hoppers, disconnect, restart, and race cases are tested where relevant.
- [ ] Economy, trade, Museum, starter claims, death caches, and notebook updates use transactional/idempotent designs.
- [ ] Privileged actions are checked in services, not merely hidden from the UI.
- [ ] Tests cover negative authorization and rollback paths.

## SECURITY-02 – Secret and private information handling

**Purpose:** Prevent undiscovered or private information from leaking.

Acceptance criteria:
- [ ] Hidden community Goals do not leak IDs/details before discovery.
- [ ] Hidden Minecraft advancements do not leak title, description, icon, criteria, or XP reward before discovery.
- [ ] Private notebooks and private messages are not exposed to unrelated players.
- [ ] Public APIs expose only approved public data.
- [ ] Logs do not expose secrets, credentials, private evidence, or hidden player-facing content.
- [ ] Tests cover command, tab completion, GUI, chat, logs, and API visibility.

## TEST-01 – Unit and repository test suite

**Purpose:** Verify domain rules and persistence independently from a running server.

Acceptance criteria:
- [ ] Pure domain logic has deterministic unit tests.
- [ ] Repository tests use isolated temporary databases.
- [ ] Critical state transitions have success, failure, and rollback assertions.
- [ ] Tests use injected clock/random sources for time- and random-dependent logic.
- [ ] Tests do not connect to production databases or production worlds.
- [ ] Every bug fix adds a regression test where practical.
- [ ] Tests contain real assertions and fail when behavior is broken.

## TEST-02 – Real Paper integration harness

**Purpose:** Verify actual Paper API and runtime behavior rather than relying only on mocks.

Acceptance criteria:
- [ ] The harness downloads/starts/stops a Paper server matching the configured target.
- [ ] Java runtime requirements are checked.
- [ ] Tests use isolated temporary worlds and databases.
- [ ] Plugin installation and readiness are verified before test actions.
- [ ] Logs, startup failures, timeouts, and server shutdown are captured.
- [ ] A deterministic test bridge exists for controlled actions where needed.
- [ ] MockBukkit or similar tools are used only after version compatibility is verified.
- [ ] Inventory, event, entity, scheduler, chunk, death, and advancement behavior is tested against a real server when mocks cannot prove it.
- [ ] CI distinguishes unit tests from real-server integration tests.
- [ ] Release-critical integration tests run before publication.

## TEST-03 – Final product acceptance audit

**Purpose:** Ensure the repository's feature claims match implementation evidence.

Acceptance criteria:
- [ ] Every feature in this checklist is classified as Implemented and tested, Implemented but under-tested, Partial, Missing, or N/A.
- [ ] Each Implemented classification links to code and one or more relevant tests.
- [ ] N/A entries include a release-scope reason.
- [ ] No roadmap item is classified as implemented merely because documentation or a stub exists.
- [ ] Goal semantics, chapter gates, contributor attribution, scaling freeze, border monotonicity, Museum modes, starter claims, death cache crash safety, AFK/sleep, mutual PvP, event instances, NoAdmin audit, setup parity, and module lifecycle receive explicit review.
- [ ] Remaining blockers are prioritized and documented.
- [ ] Modrinth/CurseForge descriptions are checked against this audit before every release.

## MAINT-01 – Upgrade and migration safety

**Purpose:** Preserve player and community data throughout long-term updates.

Acceptance criteria:
- [ ] Every persisted schema change has a migration.
- [ ] Upgrade paths are tested from the previous supported release.
- [ ] Backups are recommended/created before destructive migrations.
- [ ] Rollback procedures are documented.
- [ ] No update silently resets player data, community Goals, chapter state, contributors, history, or personal progress.
- [ ] Deprecated configuration keys have a documented transition period.
- [ ] Compatibility and deprecation policies are documented.
- [ ] Tests cover fresh install, upgrade, failed migration, and recovery.

## RELEASE-01 – Release packaging and publication readiness

**Purpose:** Publish only a real, tested runtime plugin.

Acceptance criteria:
- [ ] Release version is non-SNAPSHOT and matches Gradle and plugin.yml.
- [ ] Release is built from a recorded commit/tag.
- [ ] clean check build succeeds.
- [ ] The runtime JAR contains plugin.yml and the declared main class.
- [ ] The correct runtime JAR is selected, not sources/Javadocs/workspace archives.
- [ ] The exact supported Minecraft/Paper versions are derived from real integration tests.
- [ ] Java runtime requirements are documented.
- [ ] Changelog and installation/configuration docs match the artifact.
- [ ] SHA-512 and artifact size are recorded.
- [ ] Every platform description claim is backed by this checklist and implementation/test evidence.
- [ ] Credentials are read from secure environment variables or a secret store.
- [ ] Upload responses are checked and read back from Modrinth/CurseForge.
- [ ] Project IDs, version/file IDs, URLs, release status, commit SHA, and upload time are recorded.
- [ ] Publishing remains disabled while any mandatory gate is incomplete.

---

# 12. Release feature inventory

Before preparing a release, create a release-specific inventory using this table. Do not copy all planned features into a release description.

| Feature ID | Included in this release? | Implemented? | Tests passed? | User-facing docs updated? | Evidence (code/tests) |
|---|---|---|---|---|---|
| CORE-01 to CORE-09 | [ ] | [ ] | [ ] | [ ] | |
| GOAL-01 to GOAL-09 | [ ] | [ ] | [ ] | [ ] | |
| CHAPTER-01 to CHAPTER-02 | [ ] | [ ] | [ ] | [ ] | |
| CONTRIB-01 to CONTRIB-02 | [ ] | [ ] | [ ] | [ ] | |
| UNLOCK-01 / BORDER-01 / TREE-01 | [ ] | [ ] | [ ] | [ ] | |
| ADV-01 to ADV-10 | [ ] | [ ] | [ ] | [ ] | |
| MUSEUM-01 to MUSEUM-03 | [ ] | [ ] | [ ] | [ ] | |
| STARTER-01 / DEATH-01 | [ ] | [ ] | [ ] | [ ] | |
| ACTIVITY-01 / SLEEP-01 | [ ] | [ ] | [ ] | [ ] | |
| WORLDRULE-01 to WORLDRULE-02 / COREPROTECT-01 | [ ] | [ ] | [ ] | [ ] | |
| PVP-01 / MSG-01 to MSG-03 / NOTEBOOK-01 | [ ] | [ ] | [ ] | [ ] | |
| QOL-01 to QOL-13 | [ ] | [ ] | [ ] | [ ] | |
| STATS-01 to STATS-03 / ECON-01 / TRADE-01 / TEAM-01 / SHOP-01 | [ ] | [ ] | [ ] | [ ] | |
| COS-01 to COS-02 / EVENT-01 to EVENT-03 | [ ] | [ ] | [ ] | [ ] | |
| DRAGON-01 / WEB-01 to WEB-03 | [ ] | [ ] | [ ] | [ ] | |
| ADMIN-01 / BACKUP-01 | [ ] | [ ] | [ ] | [ ] | |
| DEP-01 to DEP-06 | [ ] | [ ] | [ ] | [ ] | |
| QUALITY-01 / SECURITY-01 to SECURITY-02 | [ ] | [ ] | [ ] | [ ] | |
| TEST-01 to TEST-03 / MAINT-01 / RELEASE-01 | [ ] | [ ] | [ ] | [ ] | |

## Final rule

A feature is not complete because it appears in a description, roadmap, prompt, screenshot, class name, command name, or configuration file. It is complete only when its behavior is implemented, its acceptance criteria pass, and the evidence is recorded.
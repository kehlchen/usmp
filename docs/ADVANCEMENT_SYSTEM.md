# Ultimate SMP – Advancement System

This document is the authoritative product and engineering specification for the advancement system. It replaces the former design in which community Goals, personal Achievements, chapter gates, and recurring objectives were treated as variations of one concept.

## 1. Product goals

The advancement system should make a long-lived SMP feel like it has meaningful progression without turning survival into a checklist grind. It must support both individual stories and server-wide milestones.

The design has four principles:

1. Personal progress belongs to the player. A player's discoveries, skills, collections, and challenges are tracked independently.
2. Community progress belongs to the server. Large builds, shared infrastructure, and chapter milestones are completed once for the whole world.
3. Progression is data-driven. Criteria, dependencies, visibility, rewards, and chapter requirements are definitions, not hardcoded listener logic.
4. Progress is durable and fair. Completion and rewards are idempotent, hidden content stays hidden, and server-wide completion never falsely claims that every player contributed.

The plugin owns a custom advancement UI and progress engine. It must not replace, delete, or silently rewrite vanilla Minecraft advancements.

## 2. Terminology and boundaries

- Advancement definition: immutable, versioned configuration describing one advancement.
- Criterion: one measurable condition inside an advancement.
- Progress record: a player's or server's current progress against a definition.
- Completion record: the durable fact that one scope completed one advancement instance.
- Reward grant: an idempotent record that a reward was granted or made claimable.
- Contributor record: evidence that a player helped complete a server-wide advancement.
- Chapter: a curated phase of shared server progression.
- Chapter requirement: a rule that decides whether a server-wide advancement counts toward chapter completion.

Do not use “achievement” as a second name for the advancement definition. An achievement is a reward or badge granted to a player. A server-wide advancement can complete once while contributor achievements are granted individually.

## 3. Advancement model

Each definition has a stable namespaced ID, for example ultimatesmp:overworld/first_shelter. IDs are permanent identifiers; display names and descriptions may be localized or edited without changing identity.

An advancement definition contains:

- Stable ID and definition version.
- Display name, description, category, icon, sort order, and optional parent/position hints.
- Scope: PLAYER or SERVER.
- Presentation kind: STANDARD, CHALLENGE, SECRET, or EVENT.
- Visibility: VISIBLE, HIDDEN_UNTIL_DISCOVERED, or OBSCURED.
- Repeat policy: ONCE, REPEATABLE, or INSTANCE.
- One or more typed criteria and a criterion-completion rule.
- Optional prerequisite rule.
- Optional reward bundle.
- Optional chapter-requirement membership (server scope only).
- Eligibility, contributor, expiration, and scaling policies where relevant.

Scope, presentation kind, visibility, repeat policy, and chapter role are independent properties. A secret advancement can be personal or server-wide; a repeatable challenge does not automatically become a chapter requirement.

### Scope

PLAYER progress is keyed by advancement ID and player UUID. Every player can independently earn it. Examples include finding a biome, crafting a first tool, defeating a mob, completing a personal collection, or reaching a personal milestone.

SERVER progress has one global progress record. Examples include completing the spawn district, establishing public infrastructure, building a community farm, or finishing a chapter milestone. A server advancement can record many contributors, but the shared completion itself is singular.

Do not add party/team scope in the first implementation. It can be introduced later without changing the meaning of PLAYER and SERVER records.

### Presentation categories

Use configurable categories rather than hardcoding one fixed tree. Initial defaults should include Survival, Exploration, Building, Combat, Farming, Collection, Community, Mastery, and Events.

Definitions may appear in multiple category views through tags, but have one canonical category for sorting and filtering.

## 4. Criteria engine

Progress must be event-driven. Do not scan every entity, block, inventory, or world each tick to detect advancements.

A criterion uses a registered trigger type and a validated typed predicate. Do not execute arbitrary JavaScript, expressions, SQL, shell commands, or user-provided code from definitions.

Initial trigger families should include:

- Block interaction: break/place configured block types.
- Item actions: craft, smelt, consume, fish, or obtain configured items.
- Entity actions: kill, breed, tame, trade with, or interact with configured entity types.
- Exploration: enter a biome, dimension, or registered structure.
- Player milestones: first join, playtime threshold, death count, or other explicitly approved player statistics.
- Community actions: contribution to a registered server project or approved participation event.
- Manual review: submit a description/evidence reference for an authorized reviewer.
- Plugin events: consume immutable domain events published by other Ultimate SMP modules.

A trigger adapter translates a verified Paper event into a small immutable domain event. Canceled events must not count unless a trigger explicitly documents why. The adapter must distinguish player-caused actions from environmental or plugin-caused changes.

### Criterion progress modes

Support these deterministic modes:

- FLAG: condition happened; progress is 0 or 1.
- COUNTER: add a validated amount, clamped to the target.
- THRESHOLD: set progress from a measured value, never increment repeatedly for the same observation.
- SET_MEMBERSHIP: track unique configured keys, such as distinct biomes or item types.
- MANUAL: progress is held for review and changes only after an authorized decision.

A definition can require ALL, ANY, or N_OF_M criteria. Each criterion needs a stable ID, target, trigger, predicate, and optional time window. Repeated delivery of the same event must not add progress twice where the source exposes a stable event identity.

Inventory possession must not be treated as proof of a historical action. Collection criteria must explicitly declare whether they mean “obtain”, “hold”, “donate”, or “register”. Donation criteria must use the Museum's durable custody transaction.

## 5. Prerequisites and tree

Advancements form a directed acyclic graph. A definition can depend on one or more other advancements using ALL, ANY, or N_OF_M prerequisite rules.

- Validate missing IDs, duplicate IDs, self-dependencies, cycles, and incompatible scope references before publishing.
- A PLAYER advancement may depend on completed PLAYER advancements for the same player.
- A SERVER advancement may depend on SERVER advancements.
- Cross-scope prerequisites are rejected by default. If a later feature needs one, it must define explicit semantics.
- Tree visibility is not the same as unlock state. A hidden advancement must not reveal its name, icon, description, criteria, or reward in player-facing surfaces before discovery.
- An advancement may be available even when it is not currently visible in the selected GUI category.
- Chapter gates are evaluated separately from the graph. The graph controls prerequisite availability; chapter rules control phase completion.

Graph edits must be versioned and audited. Publishing a new definition version must not silently erase already-earned progress.

## 6. State model and completion

Use explicit states:

- LOCKED: prerequisites are not met.
- AVAILABLE: eligible to begin; no criterion progress yet.
- IN_PROGRESS: at least one criterion has progress.
- PENDING_REVIEW: a manual submission awaits review.
- COMPLETED: the current instance is complete.
- COOLDOWN: a repeatable advancement cannot be started yet.
- EXPIRED: a time-limited instance ended before completion.
- ARCHIVED: definition is no longer offered; history remains readable to authorized users.

A rejected manual submission is a submission outcome, not a terminal advancement state. The advancement returns to its prior active state and can be resubmitted unless the definition says otherwise.

Completion must be one transaction or an equivalent recoverable state transition. The durable completion record is written before external side effects. Reward grants, chapter recalculation, contributor badges, history entries, GUI notifications, and optional world-border/tree effects must be idempotent and retry-safe.

For repeatable definitions, create a new immutable instance ID for every run. Never overwrite prior completion timestamps, contributors, or rewards. Cooldown and recurrence are stored in UTC; display uses the configured server timezone.

## 7. Personal completion versus community contribution

Personal advancements complete for one UUID. Grant their reward to that player only.

Server advancements complete once for the server. Track contribution evidence separately, with a policy per definition. Examples:

- Minimum valid contribution amount.
- Participation during a defined project/event window.
- Explicit verified contributor list for manual build projects.
- A combination of automatic contribution and reviewer attribution.

Do not grant contributor rewards to every online player. Do not retroactively grant contribution credit to newcomers merely because the server advancement is already complete. The GUI may show that the community completed it before the player joined, while clearly distinguishing “completed by the server” from “you contributed”.

An explicit server-completion reward policy may grant a cosmetic announcement/reward to all eligible current players, but this is opt-in and separate from contributor rewards. Default: no mass reward.

## 8. Chapter progression

Chapters are based only on SERVER advancements. Personal advancements can enrich the journey but must not block a shared chapter from completing.

Each chapter declares:

- Stable chapter ID, display metadata, order, and activation condition.
- Required SERVER advancement IDs (all must complete).
- Zero or more quota groups, each with a minimum and a list of SERVER advancement IDs.
- Optional milestones that do not block completion.
- Optional successor chapters or independent branches.

Chapter completion rule:

1. All required advancements are complete.
2. Every configured quota group meets its N_OF_M threshold.
3. Any explicit final server milestone/manual approval is complete.
4. No required advancement is pending review, expired, or otherwise incomplete.

Overworld remains the largest chapter. Nether follows Overworld Mastery; End follows Nether Mastery. Quality of Life is an independent optional branch that can be configured to unlock after End or to progress independently. New players inherit the current shared chapter state and never need to replay completed community requirements.

Quota groups must not count the same advancement twice. Disabled definitions are handled through an explicit chapter policy: either remove them from the quota denominator at publication time or fail validation. Never silently change a published threshold when an admin disables content.

## 9. Rewards

Rewards are declarative and allow-listed. Initial reward adapters:

- Cosmetic unlock (title, badge, chat decoration, particle/cosmetic option).
- Plugin unlock (a registered module or utility capability).
- Persistent item claim (delivered through a durable claim inbox, never by unsafe direct inventory insertion).
- Achievement/badge grant.
- Message, toast, sound, or history entry.

Economy rewards are optional and must use the Economy ledger. Do not execute arbitrary console commands as a reward. Do not let a reward bypass a separate chapter or item restriction unless that unlock is explicitly configured.

Every reward grant has a unique idempotency key derived from advancement, instance, player, and reward ID. If the player inventory is full or offline, a durable claim remains pending. Claiming must be atomic and protected against shift-click, drag, number-key, offhand, disconnect, and restart duplication paths.

No reward is granted twice because of event replay, server restart, duplicate listener registration, or an admin retry. Manual force-completion and reward re-issue actions require permissions and audit entries.

## 10. Secret, event, and repeatable content

SECRET: draw from a persisted pool without replacement. Store pool version, selected definition ID, draw timestamp, and discovery state. Hidden content must not leak through chat, logs visible to players, tab completion, public API, error messages, or GUI placeholders. Refill behavior and pool size are explicit configuration.

EVENT: each scheduled event has an immutable instance ID, start/end instant, timezone display, eligibility window, and optional region/participant list. Expiration applies to the event instance, not the underlying definition. Events do not block permanent chapter progression by default.

REPEATABLE: each run creates a new immutable instance with its own progress, contributors, timestamps, and rewards. Define cooldown, maximum runs, recurrence interval, and whether it can affect chapter requirements or world-border growth. Border growth is opt-in and should default off for recurring content.

## 11. Player experience

Provide a custom /advancements command and a GUI that does not depend on operators opening vanilla advancement screens.

Required views:

- Overview: overall personal progress and current shared chapter.
- Category pages: configurable category tabs.
- Personal tab: available, in-progress, completed, and repeatable personal advancements.
- Community tab: global server advancement progress and contributor status.
- Search/filter: name, category, status, and visibility-safe discovery.
- Detail view: description, criteria progress, prerequisites, reward preview, and (for community items) contribution requirements.

Use clear visual states for locked, available, in progress, pending review, completed, and hidden. Show progress bars only when a criterion has a meaningful numeric target. Do not reveal hidden definitions through counts that expose exact secret totals.

Completion toasts should be rate-limited and configurable. Offline completions should be presented on next join. Localization is mandatory for all player-facing strings. GUI click handling must validate holder/session identity and every inventory input path.

## 12. Persistence model

Use repository interfaces and versioned SQL migrations. A relational implementation should cover these concepts (exact table names may differ):

- Advancement definitions and published versions.
- Criterion definitions per advancement version.
- Prerequisite rules / graph edges.
- Personal progress keyed by player UUID and advancement ID.
- Server progress keyed by advancement ID.
- Criterion progress keyed by scope, owner, advancement, instance, and criterion.
- Completion records with immutable completion metadata.
- Repeatable/event instances.
- Contributor records with evidence and qualification state.
- Reward grants / pending reward claims.
- Manual submissions and review decisions.
- Advancement history and administrative audit trail.

Add unique constraints for completion and reward idempotency. Use explicit transactions and prepared statements. Never delete player progress when a module is disabled or a definition is archived. Use UTC instants for stored timestamps.

## 13. Eligibility, fairness, and performance

- Ignore spectator, vanished, creative, AFK, or automated activity only when the trigger's eligibility policy says to; defaults must be documented and configurable.
- Never count canceled actions or admin test actions as normal progress by default.
- Do not trust client-provided progress, GUI state, item display names, or web requests.
- Capture immutable event data on the Paper main thread, then persist asynchronously through a bounded executor.
- Never access Bukkit objects asynchronously.
- Coalesce high-frequency counters safely; use bounded batching and flush guarantees.
- Avoid per-player-per-tick polling and unbounded world scans.
- Dynamic targets are optional. If enabled, calculate the target when an instance becomes active and persist both the resolved value and inputs. Never silently change an active target when player population changes.

## 14. Definition format and validation

Advancement definitions are versioned YAML or another human-editable format with the same typed schema. Validate all IDs, triggers, predicates, targets, prerequisite edges, reward adapters, chapter references, and localization keys before publication.

A definition must fail closed if it references an unknown trigger or reward adapter. Invalid definitions must not partially publish. Admin preview should show the exact resolved graph and chapter impact before activation.

Example personal advancement (illustrative, not a commitment to a specific YAML parser):

    id: ultimatesmp:overworld/first_shelter
    version: 1
    scope: PLAYER
    kind: STANDARD
    category: BUILDING
    visibility: VISIBLE
    repeat: ONCE
    criteria:
      shelter_built:
        mode: FLAG
        trigger: player.project_verified
        target: 1
        predicate:
          project: starter_shelter
    completion:
      rule: ALL
    rewards:
      - id: builder_badge
        type: COSMETIC_UNLOCK
        key: badge.builder

Server chapter advancement example:

    id: ultimatesmp:overworld/public_storage
    version: 1
    scope: SERVER
    kind: STANDARD
    category: COMMUNITY
    chapter_requirement:
      chapter: overworld
      role: QUOTA
      group: infrastructure
    criteria:
      storage_project:
        mode: MANUAL
        trigger: manual.review
        target: 1
    completion:
      rule: ALL
    contributors:
      policy: REVIEWER_ATTRIBUTION
      reward: badge.community_builder

## 15. Migration and compatibility

The current workspace contains a design and scaffold, not a released advancement implementation. Do not pretend there is live player data to migrate today.

When a legacy Goal/Chapter implementation is added or an older schema exists:

- Map each stable legacy Goal ID to a SERVER advancement ID; preserve IDs through an explicit migration map.
- Preserve completion timestamps, state, contributor attribution, manual submissions, and history where available.
- Convert chapter-required Major Goals to required SERVER advancements.
- Convert configured Minor N-of-M groups to chapter quota groups.
- Convert Optional and Secret Goals to corresponding advancement metadata.
- Convert recurring Goal instances to immutable advancement instances.
- Convert player-specific Achievements to PERSONAL completion or reward records only when their original semantics prove that the player earned them.
- Make the migration transactional, idempotent, versioned, and backed up.
- Never mark all players as personal contributors to a completed server advancement.
- Produce a migration report for unmapped or ambiguous records; never silently discard them.

## 16. Acceptance criteria

The system is not complete until tests verify:

- Personal progress is isolated per player.
- Server progress is shared and completes only once.
- Community completion and personal contributor credit are distinct.
- ALL / ANY / N_OF_M criterion and prerequisite rules behave correctly.
- Missing references and graph cycles are rejected.
- Hidden definitions remain hidden across GUI, chat, logs, commands, and public API.
- Rejected manual submissions can be resubmitted.
- Duplicate event delivery cannot double progress or rewards.
- Repeatable instances preserve all previous runs.
- Chapter requirements use only eligible SERVER advancements.
- New players inherit shared progress without receiving false contributor credit.
- Reward claims survive offline/full-inventory/restart cases without duplication or loss.
- Definition edits and migrations preserve earned progress.
- Paper event, GUI, and inventory behavior is verified on a real compatible Paper server.

## 17. Implementation order

Build this as vertical slices, not one mega-change:

1. Immutable domain model, IDs, definition validation, graph and pure rule tests.
2. Persistence schema, repositories, migrations, and idempotent completion transactions.
3. Event trigger registry and PLAYER-scope progress.
4. SERVER-scope progress, contributor ledger, and chapter requirement evaluator.
5. Manual submissions/review and repeatable/event instances.
6. Reward ledger and safe claim inbox.
7. GUI, command, localization, and notifications.
8. Admin definition preview/publish, audit, migration tests, and performance/integration tests.

The bootstrap repository currently has no implemented progression, persistence, command, or GUI modules. Follow the project architecture and implement only the next bounded slice after inspecting the actual repository state.

# Product Specification – Ultimate SMP

## Product vision

Ultimate SMP is a modular Paper plugin framework whose primary purpose is to keep a survival multiplayer world meaningful over a very long period. It combines shared, gated progression with community projects, persistent history, safe quality-of-life systems, and independently configurable modules.

The central experience is: **the world grows as the community achieves things together.**

## Four chapters

### Chapter I – Overworld

The largest chapter. Focus: build a functioning civilization and explore the Overworld before opening the Nether. Content includes spawn and settlement construction, public infrastructure, essential farms, storage, villages, raids, structure discovery, biome exploration, archaeology, rare collection items, and large community builds.

### Chapter II – Nether

Unlocked by Overworld Mastery. Focus: secure portals and travel infrastructure, discover Nether biomes/fortresses/bastions, build useful farms, establish Piglin trading and resource supply, acquire Ancient Debris/Netherite, and finish a Nether community project.

### Chapter III – End

Unlocked by Nether Mastery. Focus: Stronghold preparation, a difficult community Ender Dragon encounter, End gateways, outer islands, End Cities, Elytra, Shulkers, Chorus, End farms, and a final Endgame collection/project.

### Chapter IV – Quality of Life

A separate progression chapter for community-unlocked convenience and personalization. It may unlock packages such as personal utilities, inventory convenience, teleportation, advanced utilities, and cosmetics. Basic messaging, personal stats/progression visibility, and the personal notebook are available from the beginning. Server owners may disable QOL progression and enable modules directly.

## Minecraft advancements

The vanilla-style Minecraft advancement tree is completely redesigned for Ultimate SMP and is separate from community Goals and chapter progression. It uses familiar criteria, parent/child trees, hidden discoveries, task/goal/challenge frames, and localized descriptions. Completion grants vanilla XP points only: no items, money, ranks, skill points, custom levels, or other rewards. Progress is tracked per player UUID. XP delivery must be crash-safe and idempotent, not merely protected against duplicate events. The default vanilla replacement uses the managed datapack strategy in [ADR 0005](decisions/0005-datapack-based-advancement-replacement.md), subject to target-version and real-client verification. See [ADVANCEMENT_SYSTEM.md](ADVANCEMENT_SYSTEM.md).

## World borders

A configured community Goal completion can expand configured world borders. Each world/dimension has an independent center and diameter. Expansion is monotonic and persisted. Major/Minor/Optional/Secret/Recurring contributions can use separate configured increments. Recurring Goals must explicitly opt in to border expansion to avoid infinite accidental growth. Display the expansion and record it in history.

## Community Progress Tree

Optional spawn monument that visually grows through curated block blueprints/stages. Roots, trunk, branches, leaves, fruit, and chapter decorations represent Goal categories and progression. Never generate arbitrary blocks around spawn. Require configured protected bounds, blueprint validation, and an admin preview/rollback workflow. Interact opens a progress GUI.

## Museum

Optional module with configurable collections, categories, display entries, and rewards.

Two entry modes:
1. Physical donation: a registered museum intake accepts a valid item, transfers it into museum custody/storage, records donor and amount, and must be crash-safe.
2. Registration-only: verifies an item and registers its discovery without removing it from the player's inventory.

Museum tracker shows global and personal completion, missing items, donors, counts, and rewards. Custom item identity must use plugin-owned persistent metadata where relevant, not display name/lore alone.

## Starter Crate

Permanent recurring community supply goal. Players donate actual items to prepare starter packages. New players can claim once under configurable rules. Starter contents must respect current unlock restrictions; no plugin-generated free progression gear by default. Record contributors and recipients.

## Death Protection

Not Keep Inventory and no automatic `/back`. Preserve death consequences and require the player to return. A persistent recovery cache protects drops from normal despawn, fire/lava, explosions, void loss, chunk unload, and restarts. Store a durable snapshot/record and reconcile entities. Define secure pickup permissions, cache expiration/claim rules, and edge cases for multiple deaths. Use transactions/idempotency to prevent duplication and loss.

## Player activity and sleep

Central AFK service tracks meaningful actions; display AFK suffix in player list. Sleep percentage counts active players only, excluding AFK players. AFK time can optionally be excluded from playtime and active-population scaling.

## World rules and CoreProtect

Defaults requested: disable mob griefing and Creeper block damage; other explosion/fire/wither rules configurable. Player damage from Creepers may remain enabled while block damage is disabled. CoreProtect is an optional integration, not reimplemented. Detect availability and degrade gracefully.

## PvP consent

Player can toggle personal PvP. Player-vs-player damage is applied only when both source and target have PvP enabled. State changes are blocked/locked during combat according to configured combat-tag rules. Cover projectile owners, pets, indirect damage, TNT, potions, and delayed damage. Environmental damage remains normal.

## Messaging, notebook, QOL

Always available: `/msg`, `/r`, `/reply`, personal stats/progression views, and personal notebook. Ignore is optional. Notebook is a persistent personal book/editor that survives death/restart and can be restored via command; prevent unauthorized access and item duplication. `/back` is intentionally excluded. Trash, enderchest, workbench, anvil, homes, TPA, warps, RTP, sorting, player warps, and cosmetics are optional or QOL chapter unlocks. Kits are optional and disabled by default.

## Statistics and economy

Lifetime and optional seasonal stats/leaderboards; avoid making one playstyle the only valuable one. Optional economy can support configurable exchange ratios (example 10 diamonds = 1 SMP coin), but avoid uncontrolled inflation. Optional `/trade` must require dual confirmation and atomic item/currency exchange; any inventory change invalidates both confirmations.

## Events

Time-based events have schedule, timezone, start/end, recurrence, optional region, requirements, participant tracking, rewards, and an immutable Event Instance ID. Missed achievements can be retried on the next instance when configured. Events must not block permanent chapter progression.

## Dragon Challenge

Optional configurable multi-phase Ender Dragon encounter with health, abilities, phases, and participant tracking. Verify all behavior against supported Paper API. Avoid NMS unless explicitly approved and isolated behind a version adapter. Reward only qualified participants.

## Setup wizard

One configuration service drives both Paper Inventory GUI setup and console argument/interactive setup. Validate before writing. Backup existing config. Setup can be rerun without deleting player data. Console support must work in headless mode.

## Web dashboard

Optional, separate API boundary. Public read-only views: chapters, goals, tree/border status, history, public stats, events, museum. Admin API: authenticated goal editing/approvals/module controls. No direct web writes to database. Use auth, rate limits, audit log, input validation, and explicit API versioning. Plugin works fully without web service.

## General principles

- New players inherit shared progress; no repetition of already completed Major Goals.
- All durable state survives restart, module disable/enable, and supported upgrades.
- Modules are independently configurable and have explicit dependencies.
- Main-thread safety is mandatory.
- No unbounded world scans; use events and bounded jobs.
- Localization, permissions, auditability, config validation, migrations, and backups are first-class concerns.

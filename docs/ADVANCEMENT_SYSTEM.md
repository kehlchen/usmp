# Ultimate SMP – Advancement System

## Purpose and boundary

This system completely redesigns the Minecraft advancement system for Ultimate SMP. These are the familiar player-facing Minecraft advancements (the progression tree normally shown in the Advancements screen), not the SMP's community Goals, chapter gates, or server projects.

Goals remain a separate Ultimate SMP progression feature. They continue to control community milestones, chapter unlocks, the Progress Tree, world-border progression, and other shared server systems. Completing a Minecraft advancement must never automatically complete a Goal unless a separately configured integration explicitly says so.

The new advancement experience should feel like a polished, purpose-built advancement pack/plugin: a curated tree, useful categories, clear descriptions, custom icons, hidden discoveries, challenges, and meaningful XP rewards. It should replace the default vanilla advancement content rather than add a second, overlapping progression tree.

## Implementation constraint and selected approach

Paper's public API does not provide a supported way to remove built-in vanilla advancement definitions through the server advancement iterator. The iterator documentation states that advancements cannot be removed from it. The deprecated `UnsafeValues.removeAdvancement()` method is not a general-purpose vanilla namespace removal API; it only applies to advancements previously loaded through the corresponding UnsafeValues load API. See the [Paper Server Javadocs](https://jd.papermc.io/paper/26.4.1/org/bukkit/Server.html) and [UnsafeValues Javadocs](https://jd.papermc.io/paper/26.4.1/org/bukkit/UnsafeValues.html).

The selected implementation direction is a versioned, plugin-managed datapack that overrides the intended `minecraft` advancement definitions and supplies Ultimate SMP definitions in its own namespace. Do not use NMS, reflection, packet interception, iterator mutation, or deprecated UnsafeValues removal methods as a shortcut. The exact target-version datapack format and activation lifecycle must be verified before implementation.

- Preserve vanilla recipe-unlock behavior; test recipe unlocking with the replacement active.
- Preserve unrelated third-party advancement namespaces. Only touch files explicitly owned by the Ultimate SMP manifest.
- Back up and version the managed datapack. Updates, rollback, module disable, and removal must affect only files owned by Ultimate SMP.
- If safe live reload is not verified, require a server restart and report the pending state.
- Disabling the module must restore vanilla advancement behavior without leaving a partial override.
- Real Paper server and real Minecraft client testing is mandatory before claiming full replacement.

See [ADR 0005](decisions/0005-datapack-based-advancement-replacement.md) for the recorded decision.

## 1. Core behavior

- Redesign the vanilla advancement content across the normal Minecraft tabs (for example Minecraft, Nether, The End, Adventure, and Husbandry), or replace those tabs with an equally intuitive curated structure.
- Remove/disable the default vanilla advancement definitions from the player-facing progression experience so players do not see duplicate vanilla and Ultimate SMP trees.
- Preserve Minecraft's familiar advancement concepts: parent/child tree, criteria, requirements, progress, completion toast, hidden advancements, and advancement screen navigation.
- Provide a custom advancement definition set maintained by Ultimate SMP. Definitions must be data-driven and reloadable.
- Track advancement completion per player UUID. There is no global SERVER advancement scope in this system.
- Advancements are independent from Goals, chapters, contributor tracking, and community completion.
- Do not introduce player levels, advancement levels, ranks, skill points, or a separate leveling system.

## 2. XP rewards only

Advancement completion may grant vanilla Minecraft experience points (XP points). It must not grant custom levels, ranks, or level-ups as a separate reward system.

- Each advancement has an optional non-negative integer experience reward, defaulting to 0.
- Award the configured amount once when the advancement is first completed by that player.
- Use the server's normal player experience system so the XP appears in the familiar vanilla XP bar.
- Do not grant items, money, permissions, commands, cosmetics, skill points, or other reward types from this advancement system.
- Do not implement advancement tiers or a level progression.
- XP must be awarded idempotently: reconnects, restarts, duplicate events, reloads, or reprocessing completion must never award it twice.
- Player XP and the plugin database are separate persistence stores. A database transaction alone cannot guarantee exactly-once delivery across a crash between changing player XP and recording the reward as delivered. Require a durable grant journal/marker and a tested save/reconciliation protocol; document the limitation if the supported API cannot prove the guarantee.
- If an advancement definition changes after a player completed it, do not pay the XP again. An explicit admin reset/regrant tool, if ever added, must be permission-protected and audited.

Note: Minecraft's vanilla XP points naturally fill the vanilla XP bar and can cross vanilla XP level thresholds. This project does not add its own level system or grant a named/custom level reward.

## 3. Advancement definitions

Use a human-editable format compatible with the semantics of vanilla advancement JSON where practical. The implementation may use JSON, YAML, or an internal model, but must preserve familiar advancement behavior.

Each definition supports:

- Stable namespaced ID.
- Parent advancement ID (optional for root advancements).
- Display title and description.
- Icon item and optional custom model data where supported.
- Tab/category placement and sort/order metadata.
- Frame type: TASK, GOAL, or CHALLENGE.
- Toast and chat announcement settings.
- Hidden flag.
- One or more criteria.
- Requirements combining criteria with vanilla-like ALL/ANY grouping.
- Optional XP-point reward.
- Optional tags/metadata used for organization and localization.

Definitions must be validated before activation. Reject duplicate IDs, missing parents, parent cycles, invalid item materials, unknown triggers, malformed predicates, impossible requirements, negative XP, and invalid localization references. A failed reload must leave the previous working definition set active.

## 4. Criteria and triggers

Use event-driven triggers. Never poll all players, entities, inventories, or worlds every tick.

Initial trigger coverage should include the useful vanilla advancement families:

- Player lifecycle and statistics: first join, playtime milestones, deaths, and selected statistics.
- Blocks: place, break, interact, and use configured block types.
- Items: obtain, craft, smelt, consume, use, enchant, repair, and collect configured items.
- Entities: kill, breed, tame, leash, trade, ride, and interact with configured entity types.
- Exploration: enter biome, dimension, or structure; travel distance; visit configured locations.
- Combat: kill configured mobs, survive encounters, and complete challenge conditions.
- Farming and husbandry: breed/tame animals, harvest crops, fish, and collect resources.
- Special conditions: advancement-specific predicates and plugin events exposed through a typed trigger registry.

Each trigger must validate its parameters and capture only the data needed for evaluation. Canceled events must not count unless explicitly documented. Distinguish player-caused actions from environmental or plugin-caused changes.

Support counters and unique-set criteria where useful (for example visit N distinct biomes). Avoid treating current inventory possession as proof of a historical obtain/craft/donate action.

## 5. Player progress and persistence

- Progress is per player UUID and advancement ID.
- Persist partial criterion progress and completion across restarts.
- Store completion and XP reward status durably.
- Use versioned migrations and repository interfaces.
- Never clear player progress on plugin reload, definition reload, or module disable.
- If a definition is removed, preserve earned history and handle the removed advancement predictably (archive/hide it; do not silently erase the record).
- When definitions are updated, preserve progress for criteria whose stable IDs and semantics remain compatible. Require an explicit migration for incompatible changes.
- A newly added advancement starts incomplete for existing players unless its criteria can be safely evaluated from a supported durable statistic. Do not silently auto-complete based on guessed history.

## 6. Player-facing experience

The advancement screen should be clean and recognizable, with a coherent tree and no duplicate vanilla content.

Required behavior:

- The /advancements command opens the custom advancement view if a custom UI is used; otherwise open the native Minecraft advancement screen backed by the redesigned definitions.
- Show parent/child relationships and completion progress.
- Use clear task, goal, and challenge frame styles.
- Hidden advancements must not reveal their title, description, icon, criteria, or XP reward before discovery.
- Show meaningful criterion progress where possible.
- Show the XP-point reward in the detail view only when the advancement is visible.
- Completion toasts and chat announcements are configurable per definition and rate-limited.
- All player-facing text is localizable.
- GUI interactions must validate inventory holder/session identity and every inventory input path.

Do not build an unrelated personal/community advancement dashboard. This is the player's Minecraft advancement tree.

## 7. Vanilla replacement and compatibility

The default vanilla advancement content must be fully replaced in the Ultimate SMP experience, not merely supplemented.

- Inventory all vanilla advancement IDs and decide whether each is replaced, intentionally omitted, or mapped to a redesigned equivalent.
- Provide a complete coverage matrix so no default tab is accidentally left partially vanilla.
- Prevent vanilla advancement triggers/rewards from creating duplicate toasts or duplicate progression.
- Keep Minecraft gameplay itself intact: recipes, structures, mobs, dimensions, and vanilla mechanics continue to work normally.
- Do not remove unrelated vanilla statistics or achievements used internally by the game.
- Other plugins/datapacks may register advancements. Define a documented compatibility policy: preserve explicitly allow-listed third-party namespaces where possible, and avoid deleting unrelated plugin advancements.
- Verify behavior on the exact supported Paper/Minecraft version and with a real client. Do not assume a server API can hide or replace all client-visible vanilla advancement content without testing.

## 8. Configuration and administration

Provide configuration for:

- Enable/disable the redesigned advancement system.
- Definition directory and reload behavior.
- XP reward multiplier (default 1.0, optional; if omitted, use the configured XP amount directly).
- Toast and chat announcement defaults.
- Whether third-party namespaces are preserved.
- Debug logging that does not leak hidden advancement content to players.

Admin tools should support validation and preview before reload. A reload is atomic: invalid definitions must not partially replace the active set. Admin reset/regrant commands, if implemented, require dedicated permissions, confirmation, and audit history.

## 9. Performance and safety

- Capture Bukkit/Paper event data on the main thread; persist through bounded asynchronous work without accessing Bukkit objects off-thread.
- Avoid per-tick scans and unbounded queues.
- Coalesce frequent counter updates safely.
- Use stable event identities or transaction keys where available to prevent duplicate progress.
- Sanitize MiniMessage and other formatted user-facing text.
- Treat definition files as untrusted input; validate sizes, identifiers, item materials, trigger parameters, and text.
- No arbitrary command execution, scripts, SQL, or user-provided code in definitions.

## 10. Testing and acceptance criteria

Tests must verify:

- The redesigned content covers every intended vanilla advancement tab and has no accidental duplicate vanilla tree.
- Every definition has valid IDs, parent references, criteria, requirements, icons, and XP amounts.
- Parent cycles and missing references are rejected.
- ALL/ANY criterion requirements behave correctly.
- Progress is isolated per player and persists across restart.
- Hidden advancements do not leak through GUI, toast, chat, commands, logs visible to players, or APIs.
- XP is awarded exactly once per player per advancement, including reconnect/restart/reload/replay cases.
- No item, money, permission, rank, skill point, custom level, or other reward is granted.
- Vanilla mechanics remain functional.
- Third-party advancement compatibility follows the documented policy.
- Real Paper server and client tests confirm the actual visible advancement experience.

## 11. Separation from Goals

The Ultimate SMP Goal system remains its own system and retains its own design:

- Goals represent shared community projects and milestones.
- Chapters are unlocked by Goal completion and configured chapter rules.
- Goals may drive the Progress Tree, world-border growth, history, community contributions, and other SMP-wide systems.
- Minecraft advancements are personal vanilla-style milestones and award XP points only.
- Completing an advancement does not count as completing a Goal by default.
- Completing a Goal does not automatically complete a Minecraft advancement unless a specific, explicit trigger is configured.

Do not merge these two systems again.

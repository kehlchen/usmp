---
name: minecraft-advancement-design
description: Use for Ultimate SMP's redesigned vanilla-style Minecraft advancement tree, criteria, player progress, XP-point-only rewards, replacement behavior, and compatibility.
---

# Minecraft Advancement Design Skill

Read docs/ADVANCEMENT_SYSTEM.md and ADR 0005 before changing this domain.

## Non-negotiable invariants

- These are personal vanilla-style Minecraft advancements, not community Goals.
- Track progress per player UUID; there is no global SERVER advancement scope.
- Award vanilla Minecraft XP points only, once per player per advancement. Do not add a custom level system or other reward types.
- Use event-driven typed triggers and validate definitions before activation.
- Preserve progress across restarts/reloads and migrate criterion IDs explicitly when definitions change.
- Hidden content must not leak through any player-facing surface.
- Community Goals, chapter progression, contributor attribution, and world-border/Progress Tree effects remain separate.
- Never implicitly couple Minecraft advancement completion to community Goal completion.

## Vanilla replacement constraints

- Paper's advancement iterator is not a supported removal API for built-in vanilla definitions.
- Do not use deprecated UnsafeValues removal methods, NMS, reflection, packet interception, or iterator mutation to remove vanilla advancements.
- Follow the versioned plugin-managed datapack strategy in ADR 0005.
- Preserve vanilla recipe unlocks and unrelated third-party namespaces.
- Track datapack ownership and hashes; never overwrite or delete files not owned by Ultimate SMP.
- Validate the candidate pack, back up the active pack, and provide rollback and disable behavior.
- If live datapack reload is not proven on the exact target Paper version, require a restart and report pending status.
- Full replacement is not complete until a real Paper server and real client test it.

## XP delivery safety

Player XP and plugin persistence are separate stores. A database transaction alone cannot guarantee exactly-once delivery across a crash. Require a durable grant journal/marker and recovery/reconciliation tests for each crash boundary. If the supported API cannot prove the guarantee, document the limitation and stop claiming exactly-once behavior.

## Engineering procedure

1. Inspect the existing model, implementation, and exact ADV checklist IDs.
2. Keep pure advancement rules independent of Paper objects, SQL, commands, and GUI classes.
3. Verify target-version Paper APIs and datapack format before implementation.
4. Use stable IDs, immutable state transitions, UTC instants, and injected clocks.
5. Add unit tests plus real Paper/client integration tests for replacement, recipe unlocks, third-party compatibility, reload, disable, and rollback.
6. Update implementation status only when behavior and acceptance evidence are genuinely complete.

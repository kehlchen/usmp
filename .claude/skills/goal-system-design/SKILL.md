---
name: minecraft-advancement-design
description: Use for Ultimate SMP's redesigned vanilla-style Minecraft advancement tree, criteria, player progress, XP-point-only rewards, replacement behavior, and compatibility.
---

# Minecraft advancement invariants

- Read docs/ADVANCEMENT_SYSTEM.md; it is authoritative for the Minecraft advancement system.
- These are vanilla-style personal Minecraft advancements, not community Goals.
- Replace the default vanilla advancement content in the player-facing experience without breaking vanilla gameplay.
- Track progress per player UUID; there is no global SERVER advancement scope.
- Use parent/child trees, criteria, requirements, task/goal/challenge frames, hidden discoveries, and localized descriptions.
- Award vanilla Minecraft XP points only, once per player per advancement.
- Do not grant items, money, permissions, ranks, skill points, custom levels, or other rewards.
- Vanilla XP points naturally affect the vanilla XP bar; do not add a separate leveling system.
- Use event-driven typed triggers and validate definitions before activation.
- Preserve progress across restarts/reloads and migrate criterion IDs explicitly when definitions change.
- Hidden content must not leak through any player-facing surface.
- Keep third-party advancement compatibility explicit and test against the supported Paper/client versions.
- Community Goals, chapter progression, contributor attribution, and world-border/Progress Tree effects remain separate.
- Never implicitly couple Minecraft advancement completion to community Goal completion.

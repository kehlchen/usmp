# Progression Design

Ultimate SMP has two separate progression systems. They must not be conflated.

## 1. Community Goals and Chapters

Goals are the shared SMP progression system. They represent community projects, milestones, collections, and server-wide accomplishments. Goals drive chapter progression, the Progress Tree, configured world-border expansion, community history, and contribution tracking.

Chapter flow:

Overworld → Nether → End

Quality of Life is an optional independent branch. The Overworld is intentionally the largest chapter.

New players inherit the current shared chapter state. They do not need to replay already completed community Goals.

## 2. Minecraft Advancements

Minecraft advancements are the familiar vanilla-style personal advancement tree, completely redesigned for Ultimate SMP. They are not Goals and do not control chapter progression.

- Replace the default vanilla advancement content in the player-facing experience.
- Use a curated tree with parent/child relationships, criteria, requirements, hidden discoveries, task/goal/challenge frames, and localized descriptions.
- Track completion separately for each player UUID.
- Grant vanilla Minecraft XP points only.
- Do not grant items, money, permissions, ranks, skill points, custom levels, or other rewards.
- XP is paid once per player per advancement, including across reloads and restarts.

See [ADVANCEMENT_SYSTEM.md](ADVANCEMENT_SYSTEM.md) for the full implementation specification.

## 3. Integration boundary

An advancement completion does not complete a Goal. A Goal completion does not complete an advancement. Explicit, separately configured trigger integrations may connect them, but no implicit coupling is allowed.

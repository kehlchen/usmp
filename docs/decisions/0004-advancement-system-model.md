# ADR 0004 – Separate Minecraft Advancements from Community Goals

- Status: Accepted
- Date: 2026-12-31

## Context

The term “advancement” was incorrectly used for Ultimate SMP community Goals. In Minecraft, advancements are the vanilla-style personal milestone tree shown in the Advancements screen. Ultimate SMP also has a separate community Goal and chapter progression system.

## Decision

Keep two independent systems:

1. **Minecraft advancements:** replace the default vanilla advancement content with a curated, data-driven, vanilla-style tree. Track progress per player UUID. Support criteria, parent/child relationships, task/goal/challenge frames, hidden discoveries, and localization. Completion grants vanilla XP points only, exactly once. No items, money, ranks, skill points, custom levels, or other rewards.
2. **Community Goals:** retain the separate Ultimate SMP Goal system for shared community projects, chapter gates, contributor attribution, Progress Tree, world-border progression, and related server-wide features.

There is no global SERVER scope in the Minecraft advancement system. A Minecraft advancement does not complete a community Goal, and a Goal does not complete a Minecraft advancement, unless an explicit integration is configured.

## Consequences

- The advancement specification describes the vanilla-style Minecraft advancement tree only.
- Goal engine, chapter, and contributor prompts remain about community Goals.
- XP reward delivery must be idempotent and persisted per player/advancement.
- The default vanilla advancement experience must be replaced without breaking vanilla gameplay or unrelated third-party advancements.
- The exact supported Paper/client behavior must be integration-tested before claiming full vanilla replacement.

---
name: goal-system-design
description: Design and implement Ultimate SMP community Goals, shared progression, chapters, contributor attribution, recurring instances, and Goal privacy.
---

# Community Goal System Skill

Read these sources before changing the community Goal domain:
- `docs/PRODUCT_SPEC.md`
- `docs/PROGRESSION_DESIGN.md`
- `docs/FEATURE_CHECKLIST.md` (GOAL, CHAPTER, and CONTRIB sections)
- `docs/decisions/0003-shared-progression.md`
- `docs/TECHNICAL_ARCHITECTURE.md`

## Non-negotiable domain boundary

Community Goals are shared server/community projects. Minecraft advancements are separate personal vanilla-style milestones and are documented in `docs/ADVANCEMENT_SYSTEM.md`. Never merge their IDs, persistence, state machines, UI semantics, or reward policies.

## Goal invariants

- Community Goal completion is stored at community/server scope.
- New players inherit completed Goals and the current chapter state, but never receive retroactive contributor credit.
- Goal prerequisites, chapter gates, and visual Progress Tree state are separate concepts.
- Major, Minor, Optional, Secret, and Recurring Goals follow the product specification; Optional/Secret Goals do not block chapters unless explicitly configured.
- Minor Goals use the configured N-of-M threshold. Do not silently substitute a percentage.
- Goal definitions have stable IDs, explicit completion policies, validated references, and cycle detection.
- State transitions are explicit and idempotent. A rejected submission is not automatically a permanent Goal failure.
- Manual submissions and review decisions are durable, permission-protected, audited, and cannot be self-approved by default.
- Secret Goal details and private evidence are filtered before reaching player-facing views, logs, or public APIs.
- Recurring Goals create immutable instances and preserve earlier history.
- Dynamic targets are frozen when a Goal instance activates; population changes do not silently change active targets.
- Contributor attribution is separate from shared Goal completion. Online presence alone is not contribution evidence.
- Chapters, unlocks, Progress Tree changes, and world-border expansion happen only through explicit configured effects.

## Engineering procedure

1. Inspect the existing domain model and exact checklist IDs before editing.
2. Keep pure Goal rules independent of Paper objects, SQL, commands, and GUI classes.
3. Use stable IDs, immutable state transitions, UTC instants, and injected clocks.
4. Persist transitions and related effects transactionally or with explicit idempotency/recovery.
5. Add tests for valid and invalid transitions, retries, duplicate events, permissions, privacy, and restart recovery.
6. Do not invent behavior for TEAM-01 or SHOP-01; both remain SPEC REQUIRED until an approved design exists.
7. Update `docs/IMPLEMENTATION_STATUS.md` only when behavior and acceptance evidence are genuinely complete.

Do not implement Minecraft advancement XP rewards in the Goal system. Do not add a custom player-level system.

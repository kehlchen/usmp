# Community Goal Contributions and Achievements

Use the `goal-system-design` skill for this community Goal task. Keep the personal Minecraft advancement system separate.

Read docs/PRODUCT_SPEC.md and docs/PROGRESSION_DESIGN.md before implementation. This task concerns community Goal contributions, not Minecraft advancement rewards.

Implement contributor attribution for community Goals:
- Community Goal completion is shared and may be singular, but contributor evidence is tracked separately.
- Support configured contribution policies such as minimum contribution, project/event participation, and reviewer-verified attribution.
- Grant Goal-related personal achievements only to qualifying players; do not grant contributor credit to every online player by default.
- New players inherit completed chapter/Goal state but receive no retroactive contributor credit.
- Manual Goal submissions and review decisions are permission-protected and audited.
- Keep Goal achievements/rewards separate from Minecraft advancements. Minecraft advancements grant vanilla XP points only.

Test qualifying and non-qualifying contributors, offline users, newcomer behavior, duplicate events, reviewer decisions, and persistence/restart behavior. Run ./gradlew check, update docs/IMPLEMENTATION_STATUS.md, and report exact outcomes. Never push, publish, or release without explicit approval.

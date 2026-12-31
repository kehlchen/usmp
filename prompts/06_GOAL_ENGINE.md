# Community Goal Engine and State Machine

Use the `goal-system-design` skill for this community Goal task. Keep the personal Minecraft advancement system separate.

Read CLAUDE.md, AGENTS.md, docs/PRODUCT_SPEC.md, docs/PROGRESSION_DESIGN.md, docs/TECHNICAL_ARCHITECTURE.md, and the current repository state before implementation.

This task is about Ultimate SMP community Goals, not Minecraft advancements. Minecraft advancements are the redesigned vanilla-style per-player tree documented in docs/ADVANCEMENT_SYSTEM.md and must remain separate.

Implement the first bounded vertical slice of the community Goal domain:
- Stable Goal IDs and versioned definitions.
- Major, Minor, Optional, and Secret Goal types according to the existing product design.
- Goal state transitions, criteria, prerequisites, and validation.
- Goal completion and history contracts.
- No Paper API or SQL inside pure domain rules.

Preserve the existing chapter and shared progression semantics. Do not introduce PLAYER/SERVER Advancement scopes into Goals unless the existing Goal design explicitly requires an equivalent concept. Add unit tests for Goal state transitions, validation, completion, and persistence boundaries.

Run ./gradlew check, update docs/IMPLEMENTATION_STATUS.md, and report exact outcomes. Verify Paper APIs before adding Paper-facing adapters. Never push, publish, or release without explicit approval.

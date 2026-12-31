# Chapters and Community Goal Tree

Use the `goal-system-design` skill for this community Goal task. Keep the personal Minecraft advancement system separate.

Read docs/PRODUCT_SPEC.md and docs/PROGRESSION_DESIGN.md before making changes. This task concerns community Goals and chapter progression, not Minecraft advancements.

Implement chapter evaluation and the community Goal dependency/tree model:
- Chapter gates are satisfied by configured community Goals.
- Preserve the existing Major/Minor/Optional/Secret Goal semantics and configured N-of-M behavior where specified.
- Overworld is the largest chapter; Nether follows Overworld Mastery; End follows Nether Mastery.
- Quality of Life is an independent optional branch configurable to unlock after End or progress independently.
- New players inherit current shared chapter state without replaying completed community Goals.
- Keep chapter completion, Goal prerequisites, and visual Progress Tree state as explicit but separate concepts.
- Do not use Minecraft advancement completion as a chapter requirement.

Add tests for required Goal gates, N-of-M rules, optional content, independent branches, newcomers, and graph validation. Keep this task bounded to community Goals and chapters; do not implement the Minecraft advancement tree here.

Run ./gradlew check, update docs/IMPLEMENTATION_STATUS.md, and report exact outcomes. Never push, publish, or release without explicit approval.

# Secret and Recurring Community Goals

Use the `goal-system-design` skill for this community Goal task. Keep the personal Minecraft advancement system separate.

Read docs/PRODUCT_SPEC.md and docs/PROGRESSION_DESIGN.md before implementation. This task concerns community Goals and event instances, not Minecraft advancements.

Implement secret and recurring Goal behavior according to the existing Goal design:
- Secret Goals remain hidden until their configured discovery condition.
- Recurring Goals use durable instances and preserve history.
- Event schedules use UTC instants with configured timezone display.
- Hidden Goal details must not leak through player-facing UI, commands, chat, or public APIs.
- Recurring Goal completion may affect chapter/world-border progression only when explicitly configured.
- Do not turn these Goal types into Minecraft advancement definitions.

Test hidden-information safety, recurrence, time boundaries, restart behavior, unique instances, and history preservation. Run ./gradlew check, update docs/IMPLEMENTATION_STATUS.md, and report exact outcomes. Never push, publish, or release without explicit approval.

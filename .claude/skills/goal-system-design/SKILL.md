---
name: goal-system-design
description: Use for goal types, chapter requirements, goal graph, approvals, scaling, contributors, or goal completion logic.
---


# Goal system invariants

- Major Goals are mandatory.
- Minor Goals use configured N-of-M thresholds.
- Optional Goals never block chapter completion.
- Secret Goals draw randomly without replacement from a persisted pool; hidden until discovered.
- Recurring Goals create unique immutable instances.
- Automatic/manual/hybrid/event detection is explicit.
- Completion is idempotent and durable.
- Only qualifying contributors get automatic-goal achievements.
- Manual submissions require approval; self-approval is denied by default.
- Admin-created Goals require publication approval by default.
- Dynamic target values are computed at activation and frozen.
- New players inherit completed server-wide progress.
- Validate missing graph references and cycles.

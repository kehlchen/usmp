---
name: advancement-system-design
description: Use for Ultimate SMP advancement definitions, personal/server scopes, criteria, prerequisite graphs, chapters, contributor attribution, secret content, repeatable instances, rewards, and completion logic.
---

# Advancement system invariants

- Read docs/ADVANCEMENT_SYSTEM.md; it is the authoritative specification.
- PLAYER progress is keyed by UUID. SERVER progress is global.
- Server completion and personal contributor credit are separate records.
- Only SERVER advancements can satisfy chapter requirements.
- Required chapter advancements are ALL; quota groups use explicit N_OF_M thresholds.
- Personal advancements never block server chapter completion.
- Scope, presentation kind, visibility, repeat policy, and chapter role are independent properties.
- Criteria use registered typed triggers and validated predicates; never execute arbitrary definition code.
- Support ALL / ANY / N_OF_M rules and validate missing references, incompatible scopes, duplicates, and cycles.
- Hidden content must not leak through any player-facing surface or public endpoint.
- Manual submissions require approval; self-approval is denied by default.
- Completion and reward grants are idempotent and durable.
- Contributors must qualify; do not grant contributor rewards to every online player.
- New players inherit shared progress but not false contributor credit.
- Repeatable/event runs have unique immutable instance IDs and preserve history.
- Dynamic target values are computed at instance activation and frozen.
- Definition edits and migrations must preserve earned progress.

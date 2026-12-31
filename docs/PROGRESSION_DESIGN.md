# Progression Design

The authoritative specification is now [ADVANCEMENT_SYSTEM.md](ADVANCEMENT_SYSTEM.md). This page summarizes the chapter and shared-progression rules only.

## Separate systems

Ultimate SMP distinguishes three things:

- **Personal advancements:** player-owned discoveries and challenges; each UUID progresses independently.
- **Server advancements:** shared community milestones; one global progress record, with contributor attribution stored separately.
- **Chapter progression:** server-only gates that decide which major phase of the SMP is available.

A player's personal advancements never block a shared chapter. A server advancement can show as completed to everyone while only verified contributors receive personal contributor badges or rewards.

## Chapter flow

Overworld → Nether → End

Quality of Life is an independent optional branch. It can be configured to unlock after End or progress independently. The Overworld is intentionally the largest chapter.

## Chapter completion formula

A chapter completes when:

1. Every configured required SERVER advancement is complete.
2. Every configured quota group reaches its N-of-M threshold.
3. Any explicit final milestone/manual approval is complete.
4. No required advancement is pending review, expired, or otherwise incomplete.

Optional content does not block chapter completion. Personal advancements never count toward chapter requirements. Quota groups must not count an advancement twice.

## Graph rules

- Stable namespaced IDs; definitions are versioned.
- Validate missing references, duplicate IDs, self-dependencies, incompatible scopes, and cycles before publishing.
- Support ALL, ANY, and N_OF_M criteria and prerequisite rules.
- Keep tree visibility separate from unlock state.
- Keep prerequisite availability separate from chapter completion.
- Graph edits must be audited and must not erase completed progress.

## Completion and reliability

Completion is idempotent. Persist the transition before notifying dependent modules. Reward grants, contributor records, chapter recalculation, history, GUI notifications, and optional world-border/tree effects must be retry-safe.

Dynamic target values are optional and are resolved/frozen when an instance activates. Repeatable/event content gets a new immutable instance ID per run. Previous progress and contributor history must never be overwritten.

## Contributor fairness

Server completion is not proof that every player contributed. Track qualified contributions or reviewer-verified contributors separately. New players inherit the shared chapter state but do not receive retroactive contributor credit.

For criterion, reward, persistence, visibility, migration, and testing requirements, see [ADVANCEMENT_SYSTEM.md](ADVANCEMENT_SYSTEM.md).

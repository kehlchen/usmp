# Progression Design

## Chapter flow

`Overworld -> Nether -> End -> Quality of Life`

The Overworld is intentionally the most extensive chapter. Nether and End require completion of their predecessor's mandatory chapter criteria. QOL may be configured as a post-End chapter or as an independently active unlock tree.

## Chapter completion formula

A Chapter is complete when:

1. Every enabled Major Goal marked `requiredForChapter=true` is complete.
2. Every configured Minor Goal group meets its N-of-M threshold.
3. The final chapter milestone/manual approval is complete if configured.
4. No mandatory goal is in a state that prevents completion (e.g. pending review).

Optional and Secret Goals do not block by default. Secret Goals may contribute to a Minor group only when explicitly configured.

## Goal state machine

Suggested states:

- `LOCKED`
- `AVAILABLE`
- `ACTIVE`
- `PENDING_APPROVAL`
- `COMPLETED`
- `REJECTED` (submission/attempt outcome; Goal remains active)
- `EXPIRED` (for an event instance only)
- `ARCHIVED`

Do not treat a rejected manual submission as a permanently failed Goal. It can be resubmitted unless configured otherwise.

## Goal completion transaction

A completion should be idempotent and transactionally record:

1. Goal instance status transition.
2. Completion timestamp and actor/reviewer.
3. Contributor snapshot.
4. Achievement grants to eligible players.
5. Configured unlock grants.
6. Worldborder expansion event (if opted in).
7. Progress Tree/history event.
8. Downstream Goal availability recalculation.

External/visual side effects should be delivered through an outbox/event queue or another retry-safe mechanism so a crash cannot leave half-completed progression.

## Tree constraints

- Stable IDs; no duplicate IDs.
- Validate graph references and cycles.
- Separate goal prerequisites from chapter completion rules.
- Allow branches and converging prerequisites.
- Support ALL, ANY, N_OF_M, and thresholds.
- Keep a complete audit trail of edits and forced changes.

## Dynamic scaling

Resolve scaled target values at activation. Persist both the calculated value and the scaling inputs used. Never silently recalculate active instances.

## Secret selection

- Use a deterministic persisted draw bag or seeded draw record.
- Draw without replacement until pool exhausted; configurable refill behavior.
- Persist pool version and selected IDs.
- Do not leak hidden names/descriptions to player GUIs, logs visible to players, or public web endpoints.

## Recurring goals

Each recurrence creates a new immutable instance ID. Keep prior completions and contributors. Define cooldown, next-run time, repeat limits, and whether it can trigger border growth. Starter Crate is a permanent recurring example but should not expand the border by default.

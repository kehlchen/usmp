# Contributors, Personal Credit, and Reward Grants

Read docs/ADVANCEMENT_SYSTEM.md and the relevant persistence/advancement-design skill before implementation. Inspect existing APIs first.

Implement contribution attribution for SERVER advancements and personal credit/reward records:

- Server advancement completion is global and singular.
- Contributor evidence is separate from the shared completion record.
- Support configured contribution policies such as minimum contribution, project/event participation, and reviewer-verified attribution.
- Grant personal contributor badges/rewards only to qualifying UUIDs; never to every online player by default.
- New players inherit completed server progress but receive no retroactive contributor credit.
- Personal advancements grant rewards only to their owner.
- Use durable reward-grant idempotency keys derived from advancement, instance, player, and reward ID.
- Offline/full-inventory item rewards remain in a persistent claim inbox.
- No arbitrary console-command reward execution.
- Admin force-completion, contributor edits, reward re-issues, and review decisions are permission-protected and audited.

Test qualifying and non-qualifying contributors, offline users, newcomer behavior, duplicate events, repeated completion attempts, reward replay, and claim rollback/restart paths. Inventory delivery needs real Paper integration coverage; unit mocks alone are insufficient.

Run ./gradlew check, update docs/IMPLEMENTATION_STATUS.md, and report exact outcomes. Never push, publish, or release without explicit approval.

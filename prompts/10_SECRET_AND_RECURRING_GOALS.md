# Secret, Event, and Repeatable Advancements

Read docs/ADVANCEMENT_SYSTEM.md and inspect the current advancement/persistence APIs before implementation.

Implement the following as advancement definition properties and immutable instances, not as separate parallel engines:

- Secret definitions with persisted draw pools, no replacement until configured refill, pool version, selected ID, and discovery state.
- Hidden-until-discovered and obscured visibility that never leaks names, icons, descriptions, criteria, reward details, or exact secret counts through GUI, chat, tab completion, logs, errors, or public API.
- Event definitions whose scheduled runs have immutable instance IDs, UTC start/end instants, configured timezone display, eligibility windows, optional region/participants, and instance-specific expiration.
- Repeatable definitions where every run has a new immutable instance ID, cooldown, recurrence policy, maximum run count, and independent progress/contributors/reward grants.
- Dynamic targets, when enabled, resolve at instance activation and persist both resolved target and scaling inputs.
- Recurring/event advancements do not block permanent chapter progression or expand world borders unless explicitly configured.

Inject clock and random sources for deterministic tests. Test pool restart/replay behavior, no-replacement guarantees, visibility leakage, event boundary/timezone behavior, cooldowns, unique instances, and history preservation.

Do not add a separate Goal subsystem. Run ./gradlew check, update docs/IMPLEMENTATION_STATUS.md, and report exact outcomes. Never push, publish, or release without explicit approval.

# Advancement Engine and State Machine

Before work, read CLAUDE.md, AGENTS.md, docs/ADVANCEMENT_SYSTEM.md, docs/TECHNICAL_ARCHITECTURE.md, the relevant skill, and the current repository state. This workspace currently contains only a scaffold; do not assume there is an existing Goal engine. Inspect before designing migrations or replacing code.

Implement the first bounded vertical slice of the advancement domain:

- Stable namespaced advancement IDs and immutable, versioned definitions.
- PLAYER and SERVER scopes with separate progress identity.
- STANDARD / CHALLENGE / SECRET / EVENT presentation kinds.
- VISIBLE / HIDDEN_UNTIL_DISCOVERED / OBSCURED visibility.
- ONCE / REPEATABLE / INSTANCE repeat policies.
- Typed criteria with FLAG, COUNTER, THRESHOLD, SET_MEMBERSHIP, and MANUAL progress modes.
- ALL / ANY / N_OF_M criterion completion and prerequisite rules.
- LOCKED, AVAILABLE, IN_PROGRESS, PENDING_REVIEW, COMPLETED, COOLDOWN, EXPIRED, and ARCHIVED states.
- Strict definition and DAG validation (IDs, missing refs, scope compatibility, duplicates, cycles, unknown adapters).
- Idempotent domain completion contracts; no Paper API or SQL inside pure domain rules.

Do not implement every trigger, GUI, reward adapter, or chapter integration in this task. Define narrow interfaces and domain events so those can be implemented in later slices. Add meaningful unit tests for state transitions, criteria rules, graph validation, definition versioning, and PLAYER/SERVER isolation. Run ./gradlew check, update docs/IMPLEMENTATION_STATUS.md, and report exact outcomes.

Verify Paper APIs against the local Paper Docs MCP/Javadocs before adding any Paper-facing adapter. Never push, publish, or release without explicit approval.

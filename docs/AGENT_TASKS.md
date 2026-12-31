# Ultimate SMP – Agent-friendly task list

This file breaks Ultimate SMP into small, reviewable tasks that can be handled by ChatGPT, DeepSeek, Kimi, GitHub Copilot, or another coding agent without delegating the entire project to one model.

The tasks below are intentionally smaller than the feature groups in \`docs/FEATURE_CHECKLIST.md\`. They are suitable for independent branches and focused pull requests. They do **not** imply that the underlying feature is already implemented.

## Rules for every agent task

1. Work on one task ID only. Do not silently expand scope.
2. Start by inspecting the current code and the relevant feature checklist entry. Do not assume the architecture from the documentation already exists.
3. Do not rewrite unrelated files or reformat the whole project.
4. Do not invent behavior for items marked \`SPEC REQUIRED\`.
5. Do not add a dependency unless the task explicitly requires it and the reason is documented.
6. Never mark a feature complete merely because a class, command, GUI, or config option exists.
7. Add or update focused tests. Run the relevant tests and report the exact commands and results.
8. Update \`docs/FEATURE_CHECKLIST.md\` and \`docs/IMPLEMENTATION_STATUS.md\` only when the task genuinely completes an acceptance criterion. Otherwise leave status unchanged.
9. Open a pull request; do not merge your own work or push directly to \`main\`.
10. In the PR description, include: task ID, changed files, behavior, tests run, known limitations, and checklist IDs affected.

## Agent suitability

- **ChatGPT:** architecture clarification, small implementation tasks, tests, documentation, code review, cross-file consistency.
- **DeepSeek:** bounded Java implementation, utility classes, repository/service methods, unit tests, bug fixes.
- **Kimi:** code review, edge cases, test-case generation, documentation audits, consistency checks.
- **GitHub Copilot:** small edits inside the IDE, completions, refactors limited to one class, test scaffolding, quick fixes.

These are recommendations, not hard restrictions. Any agent must follow the repository rules and prove its work with tests.

## Recommended first tasks

These are low-risk tasks that create value before large gameplay systems are built.

### DOC-01 – Audit the repository against the feature checklist
- **Size:** XS
- **Good fit:** Kimi / ChatGPT
- **Dependencies:** none
- **Scope:** Compare the current repository tree and implementation with \`docs/FEATURE_CHECKLIST.md\`. Produce a concise inventory of what is genuinely present, partially present, or absent.
- **Acceptance:** Every claim links to a file or test; documentation-only scaffolding is not reported as runtime implementation; no code is changed.

### DOC-02 – Create a command and permission reference template
- **Size:** XS
- **Good fit:** ChatGPT / Kimi
- **Dependencies:** none
- **Scope:** Add a reusable Markdown template for documenting a command's syntax, permission, sender type, arguments, examples, and failure cases.
- **Acceptance:** Template is concise, includes player/console behavior and permission-denied behavior, and does not invent actual commands.

### DOC-03 – Add a feature evidence record template
- **Size:** XS
- **Good fit:** ChatGPT / Copilot
- **Dependencies:** none
- **Scope:** Add a small template for recording feature ID, implementation files, tests, manual verification, and release inclusion.
- **Acceptance:** Template aligns with the release evidence rules in the feature checklist and clearly distinguishes automated tests from manual Paper testing.

### DOC-04 – Audit configuration documentation consistency
- **Size:** S
- **Good fit:** Kimi / ChatGPT
- **Dependencies:** none
- **Scope:** Compare configuration design, product spec, module catalog, and example configuration files. Report contradictions and missing definitions; fix only clear documentation mistakes.
- **Acceptance:** No invented defaults or configuration keys; every correction is traceable to an existing decision.

### DOC-05 – Add a focused contributor setup guide
- **Size:** S
- **Good fit:** ChatGPT / Copilot
- **Dependencies:** inspect actual Gradle/JDK requirements first
- **Scope:** Document the exact local build/test workflow that currently works in the repository.
- **Acceptance:** Commands are verified against the current Gradle files; unsupported steps are labelled; guide does not claim that unimplemented plugin features work.

## Small technical foundation tasks

### CORE-T01 – Verify plugin descriptor metadata
- **Size:** XS
- **Good fit:** Copilot / DeepSeek
- **Checklist:** CORE-01
- **Scope:** Inspect and correct only the plugin descriptor metadata and matching Gradle version values.
- **Acceptance:** Main class and descriptor values match the actual code; no placeholder metadata remains; build passes.

### CORE-T02 – Add a plugin version information utility
- **Size:** XS
- **Good fit:** DeepSeek / Copilot
- **Checklist:** CORE-01
- **Scope:** Add a tiny read-only service that exposes the plugin version and build metadata already available at runtime.
- **Acceptance:** Handles missing metadata safely; has focused tests where practical; does not add a new versioning system.

### CORE-T03 – Add configuration validation result types
- **Size:** S
- **Good fit:** DeepSeek / ChatGPT
- **Checklist:** CORE-06
- **Scope:** Implement small immutable result/error types for reporting configuration validation failures. Do not implement the entire configuration loader.
- **Acceptance:** Errors can identify a config path/key and explain the invalid value without exposing secrets; unit tests cover valid and invalid results.

### CORE-T04 – Add a bounded identifier validation utility
- **Size:** S
- **Good fit:** DeepSeek / Copilot
- **Checklist:** CORE-02, GOAL-01, ADV-02
- **Scope:** Implement validation for namespaced IDs used by definitions, based on the format already approved in the architecture docs.
- **Acceptance:** Valid and invalid examples are tested; no silent normalization or collisions; format is documented.

### CORE-T05 – Add UTC timestamp conversion helpers
- **Size:** XS
- **Good fit:** DeepSeek / Copilot
- **Checklist:** CORE-05
- **Scope:** Add small helpers for converting persisted UTC instants to/from the chosen storage representation.
- **Acceptance:** Round-trip tests cover epoch boundaries and timezone-independent behavior; no server-local timezone is used for persistence.

### CORE-T06 – Add a safe text sanitization helper
- **Size:** S
- **Good fit:** DeepSeek / Copilot
- **Checklist:** CORE-07, SECURITY-02
- **Scope:** Add a narrow helper for rendering untrusted player-provided text safely in the formatting system already selected by the project.
- **Acceptance:** Tests cover MiniMessage-like tags, plain text, Unicode, and malformed input; no new formatting language is introduced.

### CORE-T07 – Add a permission naming validator
- **Size:** XS
- **Good fit:** DeepSeek / Copilot
- **Checklist:** CORE-04
- **Scope:** Validate permission identifiers against the documented \`ultimatesmp.*\` namespace.
- **Acceptance:** Valid and invalid names are covered by unit tests; this task does not grant permissions or implement commands.

### CORE-T08 – Add a module descriptor validation test suite
- **Size:** S
- **Good fit:** DeepSeek / Kimi
- **Checklist:** CORE-02
- **Dependencies:** module descriptor model exists
- **Scope:** Add tests for duplicate IDs, missing required dependency declarations, and malformed descriptors.
- **Acceptance:** Tests fail for each invalid case and pass for valid descriptors; no module runtime redesign.

## Small isolated gameplay tasks

Only start these after the corresponding service/API exists. If it does not exist, create a separate prerequisite task rather than implementing a shortcut.

### MSG-T01 – Implement private-message argument parsing
- **Size:** S
- **Good fit:** DeepSeek / Copilot
- **Checklist:** MSG-01
- **Dependencies:** command framework and messaging service
- **Scope:** Parse recipient and message text, preserving spaces and validating empty input.
- **Acceptance:** Unit tests cover missing recipient, missing message, unknown recipient, and multi-word messages; no delivery logic.

### MSG-T02 – Implement reply-target resolution
- **Size:** S
- **Good fit:** DeepSeek
- **Checklist:** MSG-02
- **Dependencies:** MSG-T01 and messaging service
- **Scope:** Resolve the last valid private-message conversation partner for a player.
- **Acceptance:** Tests cover both directions, offline targets, missing history, and stale references; no message transport implementation.

### NOTE-T01 – Implement notebook text validation
- **Size:** XS
- **Good fit:** DeepSeek / Copilot
- **Checklist:** NOTEBOOK-01
- **Dependencies:** notebook domain model
- **Scope:** Validate note length, empty content, and allowed formatting before persistence.
- **Acceptance:** Boundary tests cover zero, maximum, and over-limit lengths; no GUI or database work.

### QOL-T01 – Implement home-name validation
- **Size:** XS
- **Good fit:** DeepSeek / Copilot
- **Checklist:** QOL-01
- **Dependencies:** home domain model
- **Scope:** Validate home names and reject reserved/duplicate names according to the existing design.
- **Acceptance:** Unit tests cover case handling, whitespace, invalid characters, and limits; no teleportation code.

### QOL-T02 – Implement TPA request expiry calculation
- **Size:** XS
- **Good fit:** DeepSeek / Copilot
- **Checklist:** QOL-02
- **Dependencies:** TPA request model
- **Scope:** Implement deterministic expiry and remaining-time calculation.
- **Acceptance:** Tests cover just-created, exactly-expired, expired, and clock-boundary cases; use an injectable clock.

### QOL-T03 – Implement warp destination validation
- **Size:** S
- **Good fit:** DeepSeek / Kimi
- **Checklist:** QOL-04
- **Dependencies:** warp model and world lookup abstraction
- **Scope:** Validate that a configured warp destination is structurally valid and references an available world.
- **Acceptance:** Tests cover missing worlds and invalid coordinates; no teleportation or GUI work.

### ADV-T01 – Add advancement definition validation tests
- **Size:** S
- **Good fit:** DeepSeek / Kimi
- **Checklist:** ADV-02
- **Dependencies:** advancement definition model
- **Scope:** Test duplicate IDs, missing parents, cycles, invalid XP values, and malformed criteria definitions.
- **Acceptance:** Each invalid definition is rejected with a useful error; valid tree definitions pass.

### ADV-T02 – Implement advancement XP reward idempotency
- **Size:** S
- **Good fit:** DeepSeek / Copilot
- **Checklist:** ADV-06
- **Dependencies:** advancement persistence and reward service
- **Scope:** Ensure a player's XP reward for one advancement can be granted only once, including retry/restart scenarios.
- **Acceptance:** Tests prove duplicate completion events do not grant duplicate XP; no custom levels, ranks, items, or other rewards.

### ADV-T03 – Design the vanilla advancement datapack replacement
- **Size:** S
- **Good fit:** ChatGPT / Kimi
- **Checklist:** ADV-01, ADV-10
- **Dependencies:** ADR 0005 and target Minecraft datapack format research
- **Scope:** Produce a technical design and compatibility matrix for replacing vanilla advancement definitions through a plugin-managed datapack. Preserve recipe unlocks, third-party namespaces, rollback, and module-disable behavior.
- **Acceptance:** The design cites target Paper API limits, identifies the exact managed files, includes a real-client test plan, and does not use NMS, reflection, packet interception, or deprecated UnsafeValues removal methods.

### ADV-T04 – Design crash-safe vanilla XP reward delivery
- **Size:** S
- **Good fit:** ChatGPT / DeepSeek
- **Checklist:** ADV-06
- **Dependencies:** advancement persistence and reward service
- **Scope:** Define the durable grant journal/marker and recovery protocol across separate player-data and plugin-database persistence boundaries.
- **Acceptance:** Document every crash window, define how duplicate and lost XP are prevented, and add fault-injection test cases. If exactly-once delivery cannot be guaranteed with the supported API, document the limitation and request an explicit product decision.

### GOAL-T01 – Add Goal definition validation tests
- **Size:** S
- **Good fit:** DeepSeek / Kimi
- **Checklist:** GOAL-01, GOAL-04
- **Dependencies:** Goal definition model
- **Scope:** Test duplicate IDs, missing prerequisites, cycles, invalid thresholds, and malformed completion policy.
- **Acceptance:** Invalid definitions are rejected with actionable errors; valid definitions pass.

### GOAL-T02 – Add Goal state transition tests
- **Size:** S
- **Good fit:** DeepSeek / Kimi
- **Checklist:** GOAL-03
- **Dependencies:** Goal state machine exists
- **Scope:** Add table-driven tests for allowed and forbidden state transitions.
- **Acceptance:** Every transition in the documented state machine is covered; tests do not depend on a live Paper server.

### GOAL-T03 – Implement a pure Goal progress percentage calculator
- **Size:** XS
- **Good fit:** DeepSeek / Copilot
- **Checklist:** GOAL-02, GOAL-07
- **Dependencies:** progress model and scaling rules are defined
- **Scope:** Implement only the deterministic calculation from current progress and target to a bounded percentage.
- **Acceptance:** Tests cover zero, negative/invalid inputs, exact completion, over-completion, and integer/decimal rounding rules from the design.

## Review and maintenance tasks

### TEST-T01 – Add a regression test for duplicate completion events
- **Size:** S
- **Good fit:** Kimi / DeepSeek
- **Checklist:** GOAL-03, ADV-06
- **Dependencies:** event and persistence APIs exist
- **Scope:** Verify that processing the same completion event twice does not duplicate side effects.
- **Acceptance:** Test asserts exactly one durable completion and one XP reward where applicable.

### TEST-T02 – Add a test for configuration reload rollback
- **Size:** S
- **Good fit:** DeepSeek / Kimi
- **Checklist:** CORE-06
- **Dependencies:** config reload service exists
- **Scope:** Verify invalid candidate config does not replace the active configuration.
- **Acceptance:** Existing runtime config remains unchanged after a failed reload; test does not require a live server unless the implementation demands it.

### TEST-T03 – Add a Paper smoke-test checklist
- **Size:** XS
- **Good fit:** ChatGPT / Kimi
- **Checklist:** TEST-02
- **Scope:** Document a manual smoke-test sequence for plugin enable, disable, restart, and basic command availability.
- **Acceptance:** Steps are reproducible and distinguish automated tests from manual checks; do not claim they have been run.

### REVIEW-T01 – Review one focused pull request
- **Size:** XS
- **Good fit:** Kimi / ChatGPT
- **Dependencies:** one PR with a narrow scope
- **Scope:** Review correctness, security, thread safety, tests, and unintended scope expansion. Do not rewrite the PR.
- **Acceptance:** Findings are classified by severity and include file/line references and concrete reproduction or test suggestions.

## Tasks that should NOT be delegated as one-shot jobs

These are too broad or risky for a single agent prompt. Split them into smaller tasks first:
- Entire module manager or all module lifecycle behavior.
- Entire database abstraction, all migrations, and backup/restore.
- Complete Goal engine or all Goal types at once.
- Complete advancement replacement and all Paper/client integration.
- Full setup wizard with GUI and console parity.
- Full economy, trade, teams, or player-shop system.
- Entire web API and dashboard.
- Automatic downloading/installing of arbitrary plugin JARs or datapacks.
- Final release readiness and publication.

## Suggested workflow

1. Pick one task with no unmet dependency.
2. Give the agent only this file, the relevant feature-checklist section, and the files it needs to inspect.
3. Ask it to summarize its plan in 3–6 bullets before editing.
4. Let it work on a dedicated branch and one PR.
5. Have a different agent review the PR, especially for security, persistence, async/main-thread safety, and API compatibility.
6. Run the tests and Paper smoke tests yourself or through a controlled CI server.
7. Merge only after the acceptance criteria are met.
8. Update the feature checklist and implementation status with evidence.

## Copy/paste task prompt

> Work only on task **[TASK-ID]** from \`docs/AGENT_TASKS.md\`.
>
> First inspect the current repository and the referenced feature checklist entries. Confirm the task's dependencies exist. If they do not, stop and report the missing prerequisite instead of inventing an alternative architecture.
>
> Keep the change small and isolated. Do not implement adjacent features, add unrelated dependencies, rewrite unrelated files, or change product behavior not specified in the docs.
>
> Add focused tests for the acceptance criteria. Run the relevant build/tests and report the exact commands and results. Do not claim tests passed if they were not run.
>
> Update the feature checklist and implementation status only for acceptance criteria genuinely completed and verified. Open a focused pull request; do not merge it.
>
> In your final report include the task ID, summary, changed files, tests and results, limitations, and PR link.

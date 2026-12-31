---
name: feature-implementation
description: Use for a bounded feature implementation in this repository, following architecture, tests, docs, and Git workflow.
---


# Feature implementation workflow

- Read CLAUDE.md, AGENTS.md, architecture docs, module docs, and relevant feature prompt.
- Inspect repository state and existing abstractions before editing.
- Confirm acceptance criteria and dependencies; ask only if a blocking product decision is genuinely missing.
- Implement the smallest complete vertical slice.
- Add tests for success, failure, edge cases, persistence, and module lifecycle.
- Verify Paper API usage with paper-api-research.
- Run `./gradlew test` during iteration and `./gradlew check` before completion.
- Update docs and implementation status.
- Review diff; commit with Conventional Commit after success. Never push.

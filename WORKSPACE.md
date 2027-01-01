# Ultimate SMP Workspace Context

> Start here when opening this repository with any coding agent. This is a navigation page, not a replacement for source code, tests, or authoritative specifications.

## Fast start for agents

1. Read this file.
2. Read [docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md) for the current architectural and implementation snapshot.
3. Read [CLAUDE.md](CLAUDE.md) and [AGENTS.md](AGENTS.md) for mandatory rules (Claude Code automatically imports AGENTS.md through CLAUDE.md).
4. Read [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) and the relevant feature IDs in [docs/FEATURE_CHECKLIST.md](docs/FEATURE_CHECKLIST.md).
5. Inspect only the files, tests, and docs relevant to the assigned task. Expand the investigation when dependencies or evidence require it.

## Context-loading policy

- Do not perform a full repository audit for every bounded task.
- Do not reread every architecture document by default.
- Treat `docs/PROJECT_CONTEXT.md` as a compact map and starting point, not proof that code exists or is current.
- Verify implementation claims against the actual source and tests before changing or reviewing them.
- Use `docs/IMPLEMENTATION_STATUS.md` for progress, `docs/FEATURE_CHECKLIST.md` for acceptance criteria, and `docs/TECHNICAL_ARCHITECTURE.md` for intended architecture.
- Open domain-specific documents and skills only when the task touches that domain.
- If the context summary conflicts with code, tests, or newer status records, trust the newer primary evidence and update the summary when appropriate.

## Task handoff template

Every implementation task should identify:

- **Task / Feature ID:** one bounded task.
- **Goal:** expected behavior and why it is needed.
- **Relevant paths:** known source, tests, docs, and config paths.
- **Dependencies:** required services/modules/APIs.
- **Acceptance criteria:** exact checklist items or observable outcomes.
- **Out of scope:** adjacent features that must not be implemented.
- **Validation:** focused tests plus required project checks.

Do not force a full file list when it is not known. Discover additional files narrowly as needed.

## Workspace references

- [Project context](docs/PROJECT_CONTEXT.md)
- [Implementation status](docs/IMPLEMENTATION_STATUS.md)
- [Feature checklist](docs/FEATURE_CHECKLIST.md)
- [Agent task board](docs/AGENT_TASKS.md)
- [Roadmap](docs/ROADMAP.md)
- [Technical architecture](docs/TECHNICAL_ARCHITECTURE.md)
- [Test strategy](docs/TEST_STRATEGY.md)
- [Security model](docs/SECURITY_MODEL.md)
- [Prompt library](prompts/README.md)

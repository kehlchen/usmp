# Architecture Design and ADRs

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Design the modular monolith architecture: bootstrap, module API/lifecycle, declared dependencies, services/events, command/permission/config/localization/GUI abstractions, persistence, scheduler/threading, integrations and tests. Keep APIs minimal. Record significant decisions in ADRs. Do not implement feature modules in this task.

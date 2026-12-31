# Repository Audit and Baseline

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Audit source structure, build/JDK/Paper compatibility, tests/CI, module boundaries, persistence, threading, permissions, docs, generated files and secret hygiene. Run build/tests. Write `docs/audits/BASELINE_AUDIT.md` with severity-ranked findings and evidence. Fix only blockers for a reliable baseline; create follow-up tasks for broad changes.

# Core and Runtime Module Manager

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement stable module IDs/descriptors, lifecycle, required/optional dependencies, cycle/missing dependency checks, deterministic startup, transactional activation/rollback, idempotent disable, listener/task/command/service/GUI cleanup, diagnostics and module events. Preserve data on disable. Test duplicate IDs, cycles, failed activation rollback, disable cleanup and re-enable.

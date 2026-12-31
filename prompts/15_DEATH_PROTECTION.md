# Death Protection and Persistent Cache

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement protected death cache, explicitly not Keep Inventory and no `/back`. Player must travel to recover. Protect drops from despawn, fire/lava, explosions, void, chunk unload and restart. Multiple deaths separate. Persist snapshots, reconcile entities, prevent duplicate copies, handle pickup/disconnect/claim races and audit admin recovery. Verify Paper API and test on real server.

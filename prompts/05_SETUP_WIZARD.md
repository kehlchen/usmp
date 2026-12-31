# In-game and Console Setup Wizard

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement a shared setup/config service used by both Paper Inventory GUI and console. Include presets, storage, modules/dependencies, progression, worlds/borders, spawn/tree locations, validation, preview, backup and atomic write. Console must support flags and interactive/headless modes. Rerun must not delete player data. Test GUI event paths and console parsing.

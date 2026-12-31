# World Rules and CoreProtect Integration

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Defaults: mob griefing and Creeper block damage disabled; Creeper player damage may remain. Configure Enderman pickup, Ghast, Wither, TNT, fire and explosions separately. Add optional CoreProtect API integration only; do not reimplement it. Degrade gracefully if absent. Verify event behavior and test supported integration.

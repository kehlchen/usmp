# Statistics, Profiles and Leaderboards

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement lifetime and optional seasonal stats across playtime, blocks, combat, resources, structures, raids, goals, contributions, museum, events and economy. Support personal profiles and diverse leaderboards without rewarding only combat/grinding. Define AFK behavior, aggregation, resets and anti-duplicate counting. Test migrations and load.

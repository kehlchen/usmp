# Personal Persistent Notebook

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Give every player a private persistent notebook accessible by command and book item. Store pages by UUID, support edits/pages/coordinates, survive death/restart, restore on command. Prevent item-copy and unauthorized access; avoid stale edit overwrites. Verify Paper book API and test persistence/privacy/duplication.

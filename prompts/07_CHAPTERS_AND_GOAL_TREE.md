# Chapters and Goal Tree

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement server-wide Chapters I Overworld, II Nether, III End, IV Quality of Life. Overworld is largest. New players inherit unlocked progression. Build prerequisite graph supporting ALL/ANY/N_OF_M/threshold. Keep chapter completion rules separate from node visibility. Require all Major and configured Minor thresholds. Provide query/GUI data APIs and durable history.

# Museum: Donations and Registration-only Tracker

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement Museum collections and tracker with two modes: physical donation transfers item into museum custody and records donor/amount; registration-only records discovery but NEVER removes item. Secure registered hopper intakes, persistence, dedupe, display, global/personal completion and rewards. Handle full hoppers, restart, shift-click, drag, automation and dupe/loss races. Use PDC where relevant.

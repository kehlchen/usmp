# Optional Economy and Trade

Before work, read `CLAUDE.md`, `AGENTS.md`, relevant docs, and the relevant skill. Inspect repository state and existing code first. Verify Paper APIs against local Paper Javadocs/Paper Docs MCP. Keep scope limited. Add meaningful tests and documentation. Run focused tests and `./gradlew check`. Update `docs/IMPLEMENTATION_STATUS.md`. Commit only after checks pass using Conventional Commits. Never push or release without explicit approval. Do not mark stubs/TODOs as complete.

Implement optional currency with configurable exchange (example 10 diamonds = 1 coin), ledger-based durable transactions, no float money, audited admin adjustments and no inflationary default rewards. Optional `/trade` uses dual confirmation; any inventory/offer/currency change invalidates both confirmations. Atomic transfer/rollback; cover full inventory, disconnect, timeout, restart and concurrent trades.

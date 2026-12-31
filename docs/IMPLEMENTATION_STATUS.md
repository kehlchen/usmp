# Implementation Status

Update this file after every completed Claude Code implementation task. Use [FEATURE_CHECKLIST.md](FEATURE_CHECKLIST.md) as the detailed, feature-by-feature specification and acceptance record. A feature is complete only when its required behavior and tests pass.

## Current state

- Workspace scaffold: prepared.
- Core foundation (module lifecycle, descriptors, dependency validation, topological startup, rollback, shutdown, diagnostics, and unit tests): implemented on `main` (originally `feature/core-foundation`).
- CORE-03 foundation (module-owned type-safe service registry, immutable domain event contracts, deterministic synchronous event dispatcher, re-entrancy guards, and lifecycle cleanup): implemented on `feature/core-03-service-registry-events`; unit tests pass locally on JDK 25 / Gradle 9.9.4. Remaining CORE-03 acceptance criteria that depend on durable domain transitions, idempotent domain consumers, optional integrations, and external API versioning are not yet implemented.
- Persistence, commands, GUIs, configuration loader, progression, and gameplay modules: not implemented yet.
- Paper Docs MCP: scaffolded; run `./setup.sh` or `setup.ps1` to download docs and install dependencies.
- Build/test CI: configured in `.github/workflows/ci.yml`; verifies compilation, unit tests, and packaging only.
- Real Paper integration harness: not implemented; CI does not verify live server/client behavior.
- Build target: configured in `gradle.properties`.

## Completed

- [ ] Core module manager
- [ ] Persistence
- [ ] Setup wizard
- [ ] Goal engine
- [ ] Chapter/goal tree
- [ ] Unlocks/worldborder
- [ ] Contributions/achievements
- [ ] Secret/recurring goals
- [ ] Museum/progress tree/starter crate
- [ ] Events
- [ ] AFK/sleep/death protection
- [ ] PvP/world rules/NoAdmin
- [ ] Essentials/QOL
- [ ] Statistics/economy/trade
- [ ] Web dashboard

## CORE-03 progress

Implemented in this slice:
- [x] Type-safe exact-type service registry with duplicate registration rejection and owner-checked removal.
- [x] Module-owned service registration/lookup through enable-scoped `ModuleContext`, with disable/rollback/unload cleanup.
- [x] Immutable `DomainEvent` contract and typed `EventHandler`/`EventSubscription` APIs.
- [x] Deterministic synchronous dispatcher in global subscription order, with listener exception isolation and logged failures.
- [x] Re-entrancy protection for dispatch, subscriptions, service mutations, and module lifecycle transitions during dispatch.
- [x] Lifecycle transitions are serialized separately from state queries; the manager state lock is released while module lifecycle callbacks execute, keeping synchronous event publication safe for listeners that query module state.
- [x] Lifecycle-context operations are linearized with deactivation. Service/subscription registration and cleanup tracking complete before deactivation or are rejected after it, including calls from retained worker threads.
- [x] Module-owned runtime event publisher remains usable after `onEnable` returns, receives a fresh handle on re-enable, and rejects stale handles after disable/unload.
- [x] Unit tests covering registration/lookup, duplicate rejection, missing services, cleanup, event ordering/removal, exception isolation, re-entrancy, lifecycle rejection during dispatch, synchronous publish during lifecycle callbacks, concurrent manager queries, cross-thread context deactivation, runtime publisher lifecycle, and event immutability.

Still open for full CORE-03 completion:
- [ ] Durable state-transition integration proving events are published only after persistence commits.
- [ ] Idempotent domain consumers and duplicate-delivery/recovery tests.
- [ ] Optional integration dependency isolation in real feature modules.
- [ ] Versioned public module/API contract documentation for external consumers.
- [ ] Event ordering/failure/idempotency tests against actual feature-module event handlers.

## Latest verification

- 2026-12-31 (PR #7 concurrency follow-up, commit `7a36b660a58918ba56f7a2b7c258531cd925cfc6`): GitHub Actions `Build and test` run #54 passed `gradle --no-daemon clean check build` on JDK 25 / Gradle 9.2.1. This includes the lifecycle-publish deadlock regression, retained-context cross-thread deactivation regression, and existing lifecycle-cleanup re-entrancy tests.
- 2026-12-31 (`feature/core-03-service-registry-events`): `gradle --no-daemon test --console=plain` on JDK 25.0.5.1 / Gradle 9.9.4 passed all 64 tests, including lifecycle-transition rejection during event dispatch and concurrent dispatch/lifecycle-cleanup deadlock regression coverage. `docs/IMPLEMENTATION_STATUS.md` updated. No Paper server integration test was performed because no compatible Paper server runtime is configured in this environment.
- 2026-12-31 (`feature/core-foundation`): Local Gradle build/tests were initially recorded as pending in Termux; the core foundation suite was included and passed in the 64-test run above.

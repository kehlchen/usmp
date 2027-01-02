# Implementation Status

Update this file after every completed Claude Code implementation task. Use [FEATURE_CHECKLIST.md](FEATURE_CHECKLIST.md) as the detailed, feature-by-feature specification and acceptance record. A feature is complete only when its required behavior and tests pass.

## Current state

- Workspace scaffold: prepared.
- Core foundation (module lifecycle, descriptors, dependency validation, topological startup, rollback, shutdown, diagnostics, and unit tests): implemented on `main` (originally `feature/core-foundation`).
- CORE-03 foundation (module-owned type-safe service registry, immutable domain event contracts, deterministic synchronous event dispatcher, re-entrancy guards, and lifecycle cleanup): implemented on `feature/core-03-service-registry-events`; unit tests pass locally on JDK 25 / Gradle 9.9.4. Remaining CORE-03 acceptance criteria that depend on durable domain transitions, idempotent domain consumers, optional integrations, and external API versioning are not yet implemented.
- CORE-05 persistence infrastructure: implemented on `feature/core-05-persistence` (SQLite, MySQL/MariaDB, migrations, transactions, bounded async execution, module integration). **CORE-05 is not complete**: backup/restore and the criteria that need domain features are open.
- Commands, GUIs, general configuration framework, progression, and gameplay modules: not implemented yet (only the `storage` configuration is read).
- Paper Docs MCP: scaffolded; run `./setup.sh` or `setup.ps1` to download docs and install dependencies.
- Build/test CI: configured in `.github/workflows/ci.yml`; verifies compilation, unit tests, and packaging only.
- Real Paper integration harness: implemented (`src/integrationTest`, see TEST_STRATEGY.md); its self-tests pass, but **no run against a real Paper server has happened yet**. Client behaviour is not covered.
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
- [ ] In-plugin web dashboard (WEB-01/WEB-02 APIs, authentication, runtime hosting, and real server data are not implemented).

- Repository Pages dashboard (2026-12-31, PR #18, `feature/live-project-dashboard`): implemented a separate static project-status dashboard at `dashboard/`, deployed through GitHub Pages by `.github/workflows/deploy-dashboard.yml` after changes reach `main`. It reads public GitHub repository metadata and the feature checklist, refreshes periodically, and requires GitHub Pages to use the GitHub Actions source. This is a repository-development dashboard only; it is not the in-plugin community dashboard and does not implement WEB-01, WEB-02, or WEB-03 API/authentication/runtime acceptance.

- Repository dashboard tracker enhancement (2027-01-01, PR #23): extended `dashboard/` with GitHub contributor cards (profile links, avatars, and attributed commit counts) and a read-only tracker for the canonical `docs/FEATURE_CHECKLIST.md`. The tracker parses acceptance criteria and provides category/status filters, text search, pagination, feature/category/criterion totals, and verified-completion progress. Checklist status remains sourced from the Markdown checklist; this repository-development dashboard does not implement the in-plugin WEB-01/WEB-02 APIs, authentication, runtime hosting, or real server data integration.

- Web Dashboard frontend preview (2026-12-31, `feature/web-dashboard-frontend`): added a static, dependency-free public/admin dashboard under `src/main/resources/web-dashboard/` with isolated mock data and local-only navigation, filters, search and preview dialogs. This is presentation work only. WEB-01 (public API), WEB-02 (authenticated administration API), runtime hosting, authentication/authorization, real data integration and WEB-03 end-to-end acceptance remain unimplemented; do not mark the dashboard feature complete.

## CORE-03 progress

Implemented in this slice:
- [x] Type-safe exact-type service registry with duplicate registration rejection and owner-checked removal.
- [x] Module-owned service registration/lookup through enable-scoped `ModuleContext`, with disable/rollback/unload cleanup.
- [x] Immutable `DomainEvent` contract and typed `EventHandler`/`EventSubscription` APIs.
- [x] Deterministic synchronous dispatcher in global subscription order, with listener exception isolation and logged failures.
- [x] Re-entrancy protection for dispatch, subscriptions, service mutations, and module lifecycle transitions during dispatch.
- [x] Lifecycle transitions are serialized separately from state queries; the manager state lock is released while module lifecycle callbacks execute, keeping synchronous event publication safe for listeners that query module state.
- [x] Lifecycle-context operations are linearized with deactivation. Service/subscription registration and cleanup tracking complete before deactivation or are rejected after it, including calls from retained worker threads.
- [x] Unit tests covering registration/lookup, duplicate rejection, missing services, cleanup, event ordering/removal, exception isolation, re-entrancy, lifecycle rejection during dispatch, synchronous publish during lifecycle callbacks, concurrent manager queries, cross-thread context deactivation, and event immutability.

Still open for full CORE-03 completion:
- [ ] Durable state-transition integration proving events are published only after persistence commits.
- [ ] Idempotent domain consumers and duplicate-delivery/recovery tests.
- [ ] Optional integration dependency isolation in real feature modules.
- [ ] Versioned public module/API contract documentation for external consumers.
- [ ] Event ordering/failure/idempotency tests against actual feature-module event handlers.

## Latest verification

- 2027-01-01 (`feature/core-05-persistence`): Gradle 9.2.1 / JDK 25.0.5.1, **offline** build: JUnit 5.10.1 instead of 5.11.4, compile-only stubs instead of the Paper API, MariaDB Connector/J 3.5.11 compiled from its source tag. rebased on `d15a6e4`, `clean check build` passed: 156 unit tests, 20 harness tests, 0 failed, 0 skipped. `mysqlTest` passed 17 tests on MariaDB 10.11.14 and on MySQL 8.0.46. **Not verified:** compilation against the real Paper API, resolution from Maven Central, and any run on a real Paper server.
- 2027-01-01 (`feature/paper-integration-harness`): Gradle 9.2.1 / JDK 25.0.5.1, offline copy of the build (JUnit 5.10.3 instead of 5.11.4, Paper API dependency removed, `UltimateSMPPlugin.java` excluded): `clean check build` passed with 86 unit tests and 11 harness tests, 0 failed, 0 skipped. The three lifecycle tests passed against a throwaway fake server running the real `CoreBootstrap` from release `build-e01679c`; this is a rehearsal, **not** a Paper test. `paperIntegrationTest` against real Paper was not run (PaperMC hosts unreachable). The unmodified build has not been run.
- 2026-12-31 (CORE-03 lock-ownership follow-up): fixed `context.publish` holding the context monitor during dispatch, resource cleanup running under the manager state lock, registrations outliving their module's closing resources, and context service registration bypassing re-entrancy rejection with separate guards. New: `ModuleConcurrencyHardeningTest` (8 tests) and `DefaultEventDispatcherConcurrencyTest` (6 tests). Gradle 9.2.1 / JDK 25.0.5.1 ran 81 tests (0 failed, 0 skipped) in an offline harness: JUnit 5.10.1 instead of 5.11.4, and `UltimateSMPPlugin.java` excluded because Paper API could not be resolved. `gradle clean check build` for the real project is **not yet verified**; no Paper server test was performed.
- 2026-12-31 (PR #7 concurrency follow-up, commit `7a36b660a58918ba56f7a2b7c258531cd925cfc6`): GitHub Actions `Build and test` run #54 passed `gradle --no-daemon clean check build` on JDK 25 / Gradle 9.2.1. This includes the lifecycle-publish deadlock regression, retained-context cross-thread deactivation regression, and existing lifecycle-cleanup re-entrancy tests.
- 2026-12-31 (`feature/core-03-service-registry-events`): `gradle --no-daemon test --console=plain` on JDK 25.0.5.1 / Gradle 9.9.4 passed all 64 tests, including lifecycle-transition rejection during event dispatch and concurrent dispatch/lifecycle-cleanup deadlock regression coverage. `docs/IMPLEMENTATION_STATUS.md` updated. No Paper server integration test was performed because no compatible Paper server runtime is configured in this environment.
- 2026-12-31 (`feature/core-foundation`): Local Gradle build/tests were initially recorded as pending in Termux; the core foundation suite was included and passed in the 64-test run above.


## Runtime deadlock diagnostics

- Added an opt-in `DeadlockDetector` and `TrackedLock` wrapper for explicit lock instrumentation.
- Detection tracks wait-for chains and reports cycles with thread/lock ownership and stack-location details.
- Added tests for a constructed two-thread deadlock, contention/reentrancy, disabled mode, reporter callback failures, and nonpositive timed `tryLock` probes.
- Follow-up review fixes: preserve successor ownership updates during release bookkeeping; log reporter failures without propagating them into lock operations; skip wait-for graph registration for nonpositive timed probes.
- Limitations: raw locks, intrinsic monitors, and third-party locks are not automatically instrumented.
- Validation for this change: pending CI execution on the feature branch.


## Persistence shutdown review follow-up

- 2027-01-02 (PR #25 Codex P1): moved persistence draining off the Paper server thread. New operations are rejected immediately; a dedicated daemon thread applies the configured drain deadline, interrupts work on timeout, and waits for actual worker termination before closing connections. Added `PersistentDatabaseShutdownTest` to verify `close()` returns promptly while accepted work drains in the background. CI verification pending.

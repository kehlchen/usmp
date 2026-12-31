# Initial Repository Audit – Ultimate SMP

- **Repository:** https://github.com/kehlchen/usmp
- **Audited branch / commit:** `main` at `b5eb7577587fa4004f08e8b0a4abb60970022ec2` (`ci: build artifact for every src commit`)
- **Audit branch:** `audit/initial-repository-audit`
- **Audit date:** 2026-12-31
- **Tracked file count:** 117 files (excluding `.git/`)
- **Overall state:** Development scaffold and specification workspace only. No gameplay modules, persistence layer, commands, GUIs, or Paper server integration tests are implemented yet.

> Note: Prior repository audit records exist in `docs/audits/BASELINE_AUDIT_2026-12-31.md` and `docs/audits/REPOSITORY_REVIEW_LOG_2026-12-31.md` (covering PR #5, merged at `0d5c5f0`). This document records an independent, current-HEAD audit including commit `b5eb757`, which added `.github/workflows/source-build.yml` after PR #5 merged.

---

## 1. Architecture overview

### Intended architecture (documented target)

Per `docs/TECHNICAL_ARCHITECTURE.md`, `docs/MODULE_CATALOG.md`, and ADRs `0001`–`0005`:

- **Modular monolith** (`docs/decisions/0001-modular-monolith.md`): packaged as a single Paper plugin JAR (`dev.kehlchen.ultimatesmp`) with isolated runtime modules, declared dependencies, and explicit `load`/`enable`/`disable`/`unload` lifecycles.
- **Public Paper API only** (`docs/decisions/0002-paper-api-only.md`): no NMS, CraftBukkit internals, or reflection by default.
- **Shared community progression** (`docs/decisions/0003-shared-progression.md`): server-wide chapters (`Overworld → Nether → End`, plus optional `Quality of Life`) and Major/Minor Goal completion shared by all players; newcomer inheritance without replaying old community requirements.
- **Two strictly separated progression systems** (`docs/decisions/0004-advancement-system-model.md`):
  - **Community Goals** drive chapters, contributor tracking, Progress Tree monument, and monotonic world-border expansion.
  - **Minecraft Advancements** are personal (per-UUID) vanilla-style milestones redesigned for Ultimate SMP; completion awards vanilla XP points only (no items, money, permissions, ranks, skill points, or custom levels) and must not implicitly complete Goals.
- **Managed datapack replacement** (`docs/decisions/0005-datapack-based-advancement-replacement.md`): vanilla advancement replacement is directed toward a versioned, plugin-managed datapack rather than iterator mutation, deprecated `UnsafeValues.removeAdvancement()`, NMS, reflection, or packet interception.
- **Planned package layout** (`docs/TECHNICAL_ARCHITECTURE.md`): `bootstrap`, `api`, `core`, `persistence`, `progression`, `activity`, `modules`, `integrations`, `web`, `common`.
- **Planned module catalog** (`docs/MODULE_CATALOG.md`): 32 modules (Core, Persistence, Setup, Goals / Progression, Goal Review, Goal Contributions, Minecraft Advancements, Unlock Engine, World Border, Progress Tree, Museum, Starter Support, Events, Dragon Challenge, Player Activity, Sleep, Death Protection, World Rules, CoreProtect Integration, Consent PvP, Messaging, Notebook, Essentials, Statistics, Economy, Trade, Teams, Cosmetics, Web API, Web Dashboard, NoAdmin / Audit, Backup).
- **Storage target:** SQLite default, MySQL/MariaDB optional, UTC timestamps in storage, versioned migrations, prepared statements, explicit transactions, async I/O off the main thread.
- **External dependency policy** (`docs/integrations/MANAGED_DEPENDENCIES.md`): manual install policy by default; Modrinth API v2 metadata discovery; SHA-512 verification and archive hardening; plugin JAR staging requires restart (no hot-loading); Terralith is optional, datapack-only on Paper, and never auto-downloaded/auto-installed.

### Actual repository structure (current state)

| Area | Tracked contents | Runtime code? |
|---|---|---|
| `src/main/java/` | `dev/kehlchen/ultimatesmp/UltimateSMPPlugin.java` (19 lines) | Minimal bootstrap logger only |
| `src/main/resources/` | `plugin.yml` (6 lines) | Metadata template |
| `src/test/java/` | `dev/kehlchen/ultimatesmp/PluginDescriptorTest.java` (24 lines) | Descriptor smoke test only |
| Build root | `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties` | Configured; no wrapper committed |
| CI/CD | `.github/workflows/ci.yml`, `.github/workflows/source-build.yml`, `.github/PULL_REQUEST_TEMPLATE.md`, `.github/ISSUE_TEMPLATE/feature.yml` | Present |
| Setup & tooling | `setup.sh`, `setup.ps1`, `.githooks/pre-commit`, `scripts/quick-check.sh`, `scripts/claude-pre-commit-check.py`, `scripts/run-paper-docs-mcp.{sh,ps1}`, `tools/paper-docs-mcp/{server.py,requirements.txt}`, `.mcp.json`, `.mcp.windows.json` | Present |
| Agent instructions | `AGENTS.md`, `CLAUDE.md`, `.claude/settings.json`, 6 agents, 4 rules, 12 skills | Documentation/tooling only |
| Specs & docs | `docs/` (13 core docs, 2 audits, 5 ADRs, 2 integration docs, 1 reference README) | Specification only |
| Prompt library | `prompts/` (`00_MASTER_BOOTSTRAP.md` through `31_MANAGED_EXTERNAL_DEPENDENCIES.md` + `README.md` = 33 files) | Specification/prompts only |
| Publishing pack | `publishing/` (`project.json`, `modrinth/DESCRIPTION.md`, `curseforge/DESCRIPTION.md`, `README.md`, `RELEASE_CHECKLIST.md`, `DEEPSEEK_PUBLISHING_PROMPT.md`, `.env.example`, `assets/README.md`) | Gated off (`publication.enabled: false`) |
| Root docs | `README.md`, `CHANGELOG.md`, `CONTRIBUTING.md`, `DEVELOPMENT_CHECKLIST.md`, `LICENSE` (AGPL-3.0-only) | Present |

---

## 2. Build status

### Gradle configuration (`build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`)

- **Plugins:** `java`, `idea` (no Shadow/relocation, Checkstyle, SpotBugs, Spotless, or JaCoCo plugins yet).
- **Coordinates:** `group = "dev.kehlchen"`, `version = "0.1.0-SNAPSHOT"`, `rootProject.name = "UltimateSMP"`.
- **Target configuration:**
  - `minecraftVersion=26.4.1`
  - `paperApiVersion=26.4.1.build.+` (dynamic coordinate; no dependency lockfile)
  - `javaVersion=25` (toolchain + `options.release`)
  - `junitVersion=5.11.4` (`junit-bom`, `junit-jupiter`, `junit-platform-launcher` as `testRuntimeOnly`)
  - `mockitoVersion=5.15.2`
- **Repositories:** `mavenCentral()`, `https://repo.papermc.io/repository/maven-public/`.
- **Packaging:** `withSourcesJar()`; `processResources` expands `version` and `apiVersion` into `plugin.yml`.
- **Custom tasks:** `downloadPaperJavadocs` (extracts Paper Javadocs JAR into `docs/reference/paper-javadocs`), `printPaperConfiguration`.
- **Gradle wrapper:** Not committed (`gradlew`, `gradlew.bat`, `gradle/wrapper/` absent). Local setup scripts generate Gradle `9.2.1`; CI installs Gradle `9.2.1` via `gradle/actions/setup-gradle@v4`.

### Local verification results (this environment)

System packages were not installed during this audit.

| Check | Command | Result |
|---|---|---|
| Java / JDK 25 | `which java; java -version` | **Unavailable** (`java: command not found`) |
| Gradle | `which gradle; gradle -v` | **Unavailable** (`gradle: command not found`) |
| Gradle build / unit tests | `./gradlew clean check` / `gradle clean check` | **Not run locally** (JDK 25 and Gradle unavailable in Termux environment) |
| Bash syntax | `bash -n setup.sh scripts/*.sh .githooks/pre-commit` | **PASS** (exit 0) |
| Python bytecode compile | `python3 -m py_compile scripts/claude-pre-commit-check.py tools/paper-docs-mcp/server.py` | **PASS** (exit 0) |
| Publishing JSON parse | `python3 -c "import json; json.load(open('publishing/project.json', encoding='utf-8'))"` | **PASS** (exit 0) |
| MCP & Claude JSON parse | `python3 -c "... json.load ..."` on `.mcp.json`, `.mcp.windows.json`, `.claude/settings.json` | **PASS** (exit 0) |

### Remote GitHub Actions verification (observed via `gh`)

| Workflow | File | Latest run on `main` (`b5eb757`) | Status |
|---|---|---|---|
| `Build and test` | `.github/workflows/ci.yml` | Run `52972426266` (2026-12-31T13:23:24Z) | **SUCCESS** — `build-and-test` (Linux, JDK 25, Gradle 9.2.1, `gradle --no-daemon clean check build`) and `windows-setup-syntax` (Windows PowerShell AST parse of `setup.ps1`) both passed. |
| `Build source commit artifact` | `.github/workflows/source-build.yml` | **Never executed** | **UNVERIFIED** — triggers only on `push` touching `src/**` (or `workflow_dispatch`); commit `b5eb757` did not modify `src/**`. |

Note: CI verifies compilation, `PluginDescriptorTest`, script syntax, JSON parsing of `publishing/project.json`, and JAR packaging only. It does **not** run a live Paper server, integration tests, or client-visible advancement tests.

---

## 3. Existing functionality

What genuinely exists and works today:

1. **Minimal Paper plugin bootstrap** (`src/main/java/dev/kehlchen/ultimatesmp/UltimateSMPPlugin.java`): logs enable and disable messages only.
2. **Gradle-generated plugin descriptor** (`src/main/resources/plugin.yml` + `build.gradle.kts` `processResources`): substitutes `version` from `project.version` and `api-version` from `minecraftVersion`.
3. **Packaging smoke test** (`src/test/java/dev/kehlchen/ultimatesmp/PluginDescriptorTest.java`): verifies `plugin.yml` is packaged and contains the expected name, main class, project version, and API version when executed via Gradle (which supplies the system properties).
4. **CI pipelines**:
   - `.github/workflows/ci.yml`: read-only `contents: read` workflow validating shell syntax, Python compilation, `publishing/project.json`, Gradle build/unit tests on Linux, and PowerShell parsing of `setup.ps1` on Windows.
   - `.github/workflows/source-build.yml`: read-only artifact-upload workflow configured for pushes modifying `src/**` (not yet exercised).
5. **Local developer tooling**:
   - Cross-platform setup scripts (`setup.sh`, `setup.ps1`) that install Python venv/deps for `paper-docs-mcp`, clone PaperMC docs, conditionally bootstrap Gradle `9.2.1` + download Javadocs + generate wrapper when JDK 25 is present, configure `.githooks`, and write `docs/reference/SETUP_STATUS.md`.
   - Local stdio MCP server (`tools/paper-docs-mcp/server.py`) with 4 tools (`search_paper_docs`, `search_paper_api`, `read_paper_reference`, `paper_reference_status`) and path-traversal protection (`_safe_file`).
   - Git pre-commit hook (`.githooks/pre-commit`) and Claude Code `PreToolUse` hook (`scripts/claude-pre-commit-check.py`, wired in `.claude/settings.json`) that run Gradle tests when available and warn/skip otherwise.
   - `scripts/quick-check.sh` wrapper for `clean check`.
6. **Project governance, specs, and publishing controls**:
   - Comprehensive product, architecture, advancement, configuration, security, test, roadmap, and managed-dependency specifications.
   - `docs/FEATURE_CHECKLIST.md`: 95 unique feature IDs across 36 categories, 733 acceptance criteria checkboxes (0 checked).
   - `docs/AGENT_TASKS.md`: 25 unique bounded task IDs for multi-agent delegation.
   - Single publishing gate `publication.enabled: false` in `publishing/project.json` (no duplicate `PUBLISHING_ENABLED` env flag remains).
   - Clean license (`AGPL-3.0-only`), `.gitignore`, `.gitattributes`, and no committed secrets, worlds, databases, or generated Javadocs.

---

## 4. Missing functionality

All gameplay, persistence, web, integration, and testing systems remain unimplemented:

- **Feature checklist completion:** `0 / 733` acceptance criteria checked across all `95` feature IDs (`docs/FEATURE_CHECKLIST.md`):
  - `CORE` (9), `GOAL` (9), `CHAPTER` (2), `CONTRIB` (2), `UNLOCK` (1), `BORDER` (1), `TREE` (1)
  - `ADV` (10) — no datapack generator/manifest, no trigger adapters, no per-UUID progress store, no XP grant journal
  - `MUSEUM` (3), `STARTER` (1), `EVENT` (3), `DRAGON` (1)
  - `ACTIVITY` (1), `SLEEP` (1), `DEATH` (1), `WORLDRULE` (2), `COREPROTECT` (1), `PVP` (1)
  - `MSG` (3), `NOTEBOOK` (1), `QOL` (13), `STATS` (3), `ECON` (1), `TRADE` (1), `COS` (2)
  - `TEAM` (1 — **SPEC REQUIRED**), `SHOP` (1 — **SPEC REQUIRED**)
  - `DEP` (6) — no Modrinth client, manifest, staging installer, or Terralith guardrails
  - `WEB` (3), `ADMIN` (1), `BACKUP` (1), `SECURITY` (2), `MAINT` (1), `TEST` (3), `QUALITY` (1), `RELEASE` (1)
- **Implementation status checklist:** `0 / 15` top-level areas checked in `docs/IMPLEMENTATION_STATUS.md`.
- **No database layer:** no JDBC driver dependencies (SQLite/MySQL/MariaDB), no repositories, no migration runner.
- **No configuration/localization framework:** no `config.yml`, no message bundles, no MiniMessage sanitizer, no validation types.
- **No runtime module manager, event bus, service registry, command framework, or GUI session framework.**
- **No real Paper server integration test harness:** no automated or recorded live Paper 26.4.1 server/client verification.
- **No product specs for `TEAM-01` and `SHOP-01`** (explicitly marked `SPEC REQUIRED` in `docs/FEATURE_CHECKLIST.md:981,994`).
- **No Gradle wrapper committed**, no static analysis checks, no coverage reporting, and no shading/relocation config for future runtime dependencies.
- **No release artifacts/assets:** no 512×512 icon, no screenshots, and version remains `0.1.0-SNAPSHOT`.

---

## 5. Bugs and risks

### High

1. **No gameplay implementation and unverified target API behavior** — Only the 19-line `UltimateSMPPlugin` bootstrap exists. `minecraftVersion=26.4.1` and `paperApiVersion=26.4.1.build.+` are configured, but no real Paper server test proves compatibility, `plugin.yml` `api-version: '26.4.1'` acceptance, or datapack format semantics.
2. **Dynamic Paper API dependency without lockfile** (`gradle.properties:5`) — `paperApiVersion=26.4.1.build.+` resolves the newest build dynamically. Builds are not strictly reproducible and can break unexpectedly on upstream API changes.
3. **Unproven ADR 0005 datapack replacement & recipe-unlock preservation** (`docs/decisions/0005-datapack-based-advancement-replacement.md`) — The managed-datapack approach is documented, not proven on a real Paper server and client. Recipe unlocks, third-party namespace conflicts, module disable restoration, and live reload vs restart remain open.
4. **Unproven crash-safe XP reward delivery** (`docs/ADVANCEMENT_SYSTEM.md:50`) — Player XP (Minecraft player-data) and plugin database are separate stores; no grant journal/reconciliation protocol or crash-injection test exists yet.

### Medium

5. **`.github/workflows/source-build.yml` issues** (added in `b5eb757`):
   - **Never tested in CI** because `b5eb757` did not touch `src/**`.
   - **Double Gradle caching:** combines `actions/setup-java@v4` with `cache: gradle` (line 32) AND `gradle/actions/setup-gradle@v4` (line 35), which manages its own Gradle cache. This causes redundant cache save/restore overhead and possible contention.
   - **Unrestricted branch trigger:** `on.push.paths: ['src/**']` triggers on pushes to *any* branch (not just `main` or tags), uploading 30-day artifacts for arbitrary WIP branches.
   - **No commit-subject check for duplicate artifact names or `workflow_dispatch`:** acceptable for short SHA suffix, though `ci.yml` already runs the same `gradle --no-daemon clean check build` on `main` pushes.
6. **Unverified Gradle distribution downloads in setup scripts** (`setup.sh:68`, `setup.ps1:78`) — Both download `gradle-9.2.1-bin.zip` over HTTPS and extract it without verifying its published SHA-256 checksum. (This is inconsistent with the repository's own emphasis on hash verification for downloaded artifacts.)
7. **`PluginDescriptorTest` fails outside Gradle** (`src/test/java/dev/kehlchen/ultimatesmp/PluginDescriptorTest.java:19,21`) — Reads `System.getProperty("projectVersion")` and `System.getProperty("minecraftVersion")` without asserting non-null/non-empty first; running the test from an IDE without Gradle's `systemProperty` setup compares against the literal string `'null'`.
8. **Silent exception swallowing & fragile command detection in `scripts/claude-pre-commit-check.py`**:
   - Lines 5–8: `except Exception: raise SystemExit(0)` silently swallows malformed stdin JSON (conflicts with `AGENTS.md`: "Never swallow exceptions silently").
   - Line 10: `"git commit" not in command` is a naive substring check — triggers falsely on commands like `echo "git commit"` or `git log --grep="git commit"`, and misses variants like `git -c foo=bar commit`.
9. **No Gradle wrapper committed & CI skips `setup.sh`/`setup.ps1` execution** — Only syntax (`bash -n` and PowerShell AST parsing) is checked in CI; end-to-end execution of setup scripts, `.githooks/pre-commit`, and `tools/paper-docs-mcp/server.py` is untested.
10. **Missing static analysis & dependency-verification tooling** — `build.gradle.kts` has no Checkstyle/SpotBugs/Spotless/ErrorProne, no JaCoCo, and no Gradle dependency verification (`gradle/verification-metadata.xml`) or lockfile.

### Low

11. **Stale/inconsistent documentation metrics and status records**:
    - `docs/IMPLEMENTATION_STATUS.md:34` still states `"Not run yet"` despite multiple passing GitHub Actions runs (latest: `52972426266` on `b5eb757`).
    - `docs/audits/BASELINE_AUDIT_2026-12-31.md:7` and `docs/audits/REPOSITORY_REVIEW_LOG_2026-12-31.md:8,76` report `116` tracked files; HEAD now has `117` tracked files after `b5eb757` added `.github/workflows/source-build.yml`.
    - `docs/audits/REPOSITORY_REVIEW_LOG_2026-12-31.md` has internal verification-state drift: AUD-01 (line 18) still says `"CI run pending"`, while other rows reference run `52971065848` and the body/baseline audit reference runs `52969792950`, `52970242060`, and `52970733185` (and PR #5's head run `52971451148` succeeded after `e0e4cf3`).
    - `README.md:12` and `docs/audits/REPOSITORY_REVIEW_LOG_2026-12-31.md:9` say `"31"` implementation prompts, whereas `prompts/` contains `32` numbered prompt files (`00_MASTER_BOOTSTRAP.md` through `31_MANAGED_EXTERNAL_DEPENDENCIES.md`) plus `README.md` (`33` total).
12. **Literal escaped backticks in `docs/AGENT_TASKS.md`** — Lines 5, 12, 16, 17, 37, 116, and 293 contain `\`...\`` instead of plain inline code backticks, rendering backslashes verbatim in Markdown viewers.
13. **Minor setup script & build task rough edges**:
    - `setup.sh:61` prints an empty double space (`System Gradle  found;`) if `gradle --version` yields no matching `Gradle ` line.
    - `setup.sh:36` runs `python3 -m venv` unconditionally on reruns, while `setup.ps1:34` guards it with `Test-Path $VenvPython`.
    - `setup.sh:26` and `setup.ps1:22` match `'version "25'` / `'^javac 25'` without a delimiter (low risk of false match against a future major version like `250`).
    - `build.gradle.kts:69-75` (`downloadPaperJavadocs`) uses `DuplicatesStrategy.INCLUDE` and does not clean stale files before extracting a newer Paper Javadocs archive.
    - Both `.github/workflows/ci.yml:37` and `.github/workflows/source-build.yml:40` run `gradle --no-daemon clean check build`, where `build` already depends on `check` (harmless, minor redundancy).
    - `ci.yml:32` calls `python` (works on current `ubuntu-latest`, though `setup.sh` uses `python3`).
14. **MCP server scaling & version validation** (`tools/paper-docs-mcp/server.py`):
    - `_search()` reads and HTML-parses up to 12,000 files synchronously per query without caching/indexing.
    - `paper_reference_status()` checks only directory presence; it does not verify that extracted Javadocs match `paperApiVersion` in `gradle.properties`.
15. **Unverified YAML / workflow linting in CI** — `ci.yml` validates shell, Python, and `publishing/project.json`, but does not lint `.github/workflows/*.yml` or `.github/ISSUE_TEMPLATE/feature.yml` (e.g., via `actionlint`/YAML parser).
16. **Minor `TEAM-01` / `SHOP-01` spec gaps** — Explicitly flagged as `SPEC REQUIRED`, preventing implementation until product decisions are approved.

---

## 6. Prioritized recommendations

### P0 – Before starting feature development

1. **Pin/lock dependencies and commit Gradle wrapper:** evaluate committing `gradlew`, `gradlew.bat`, and `gradle/wrapper/*` (Gradle `9.2.1`), and pin or lock `paperApiVersion` so builds are deterministic and reproducible. Record the exact resolved Paper 26.4.1 build number.
2. **Establish a real Paper 26.4.1 integration test harness plan (and smoke-test server):** verify `plugin.yml` `api-version: '26.4.1'`, plugin enable/disable/restart, and test ADR 0005 datapack format & recipe-unlock behavior early (`ADV-T03`).
3. **Clean up `.github/workflows/source-build.yml`:** remove redundant `cache: gradle` from `actions/setup-java@v4`, consider scoping `push` branches or validating via `workflow_dispatch` so the workflow is actually exercised once.

### P1 – First engineering vertical slices (foundation)

4. **Start with pure, dependency-free foundation tasks from `docs/AGENT_TASKS.md`:** `CORE-T03` (config validation result types), `CORE-T04` (namespaced ID validator), `CORE-T05` (UTC timestamp helpers), `CORE-T06` (safe MiniMessage text helper), and `CORE-T07` (permission naming validator).
5. **Implement Core module lifecycle & Persistence foundation** (with SQLite driver, ordered migrations, transactional repository interfaces, async bounded executor, and unit + temporary-DB tests) before any gameplay modules.
6. **Add baseline static quality tooling to `build.gradle.kts`:** Spotless/Checkstyle, SpotBugs/ErrorProne, JaCoCo, and guard assertions in `PluginDescriptorTest`.

### P2 – Tooling, security, and hygiene fixes

7. **Add SHA-256 verification** when `setup.sh` and `setup.ps1` download `gradle-9.2.1-bin.zip`, and harmonize venv-creation and Java-25 regex checks across both scripts.
8. **Harden `scripts/claude-pre-commit-check.py`:** emit a warning instead of silently swallowing JSON parse errors, and tighten command matching to avoid false positives on non-commit shell commands.
9. **Fix `docs/AGENT_TASKS.md` escaped backticks**, update `docs/IMPLEMENTATION_STATUS.md` with the verified CI run (`52972426266`), reconcile `116`→`117` tracked files and `31`→`32` prompt counts, and reconcile `REPOSITORY_REVIEW_LOG_2026-12-31.md` AUD-01 status.
10. **Add workflow YAML / Markdown validation to `.github/workflows/ci.yml`** and consider adding a clean step or `Sync` task for `downloadPaperJavadocs`.

### P3 – Before optional feature work / release

11. **Write and approve product specs for `TEAM-01` and `SHOP-01`** before any implementation begins.
12. **Design and fault-test the crash-safe XP grant journal** (`ADV-T04`) before claiming exactly-once advancement XP delivery.
13. **Keep `publication.enabled: false`** in `publishing/project.json` until non-snapshot versioning, real gameplay features, live Paper integration tests, assets, and SHA-512 release checks are complete.
14. **Consider indexing/caching and Javadoc-version checking in `tools/paper-docs-mcp/server.py`** once Paper Javadocs are populated locally.

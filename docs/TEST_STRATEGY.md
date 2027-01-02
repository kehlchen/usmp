# Test Strategy

## Required validation per feature

- Compile and static checks.
- Unit tests for deterministic domain logic.
- Repository tests with temporary database.
- Paper integration tests for server APIs/events/inventories/entities/scheduler behavior.
- Regression tests for bug fixes.
- Manual acceptance checklist for multiplayer-sensitive features.

## Do not assume a mock library is compatible

Before adding MockBukkit or another Paper mocking tool, verify its current supported Minecraft/Paper range and Java requirements. If the target API is ahead of the mock library, use a real Paper integration server instead of writing fragile mocks.

## Test categories

### Core / module manager
- duplicate IDs rejected
- missing dependency rejected before enable
- dependency cycles rejected
- failed enable rolls back registrations
- disable cleans listeners/tasks/commands/services
- persisted data remains after disable/enable

### Minecraft advancements
- Redesigned vanilla content covers the intended tabs and does not duplicate vanilla advancements
- Per-player UUID progress is isolated and persists across restart
- Criteria and parent/child requirements validate correctly
- Hidden advancement details do not leak
- Vanilla XP points are granted exactly once per player per advancement
- No items, money, permissions, ranks, skill points, custom levels, or other rewards are granted
- Vanilla gameplay remains intact and third-party advancement compatibility follows policy
- Real Paper/client tests verify the actual advancement screen and replacement behavior

### Contributions / achievements
- qualifying contributor receives achievement
- online non-contributor does not
- duplicates are prevented
- manual reviewer can record contributors
- submitter self-approval is denied by default

### World border / tree
- configured diameter increase is correct
- center preserved
- monotonic expansion
- restart persistence
- configured worlds only
- blueprint bounds/preview/rollback

### Museum / inventory
- donation custody is crash-safe
- registration-only never removes item
- hopper intake only accepts registered items/locations
- hopper full/disabled/invalid config edge cases
- no dupe via shift-click/drag/number keys/restart

### Death protection
- fire/lava/explosion/void behavior
- chunk unload/reload
- restart recovery
- multiple deaths
- cache ownership and expiry
- pickup/claim race conditions
- no duplicate items after reconciliation

### Economy / trade
- concurrent transactions
- insufficient funds
- inventory change invalidates confirmation
- disconnect/timeout/disable during trade
- rollback on partial failure
- no dupe/loss

### Events / AFK / PvP
- timezone and DST boundaries
- event instance recurrence
- failed event attempt can retry next instance
- region boundaries
- AFK excluded from sleep count
- false AFK resets on meaningful activity
- damage only when both PvP states are true
- indirect/projectile damage resolves actual source
- PvP toggle blocked during combat if configured

## Persistence

- `test`: configuration, executor, connection cache, migrations, module lifecycle, and the backend
  contract against temporary SQLite files (including a process killed mid-transaction).
- `mysqlTest` (opt-in, never part of `check`): the same contract plus server-specific cases. It
  fails if no server is configured and refuses database names not ending in `_test`.

  ```sh
  USMP_TEST_MYSQL_HOST=127.0.0.1 USMP_TEST_MYSQL_PASSWORD=... gradle mysqlTest
  ```

  Optional: `USMP_TEST_MYSQL_PORT`, `_USER` (`ultimatesmp`), `_DATABASE` (`ultimatesmp_test`),
  `_SSL_MODE`, `_ALLOW_KEY_RETRIEVAL`.
- `harnessTest` loads the packaged JAR in an isolated class loader and uses its drivers.
- `paperIntegrationTest` also checks that the database becomes ready, and that an invalid
  configuration or unreachable MySQL disables the plugin without creating a SQLite file.

## CI policy

Every PR and push to main must pass the `Build, test, and publish` workflow. Its Linux job validates Bash syntax, compiles the Python hook/MCP server, parses `publishing/project.json`, then installs JDK 25 and Gradle 9.2.1 and runs `gradle clean check build`. Its Windows job parses `setup.ps1` with the Windows PowerShell parser. The source-build release job reuses the same build output and runs only when a push to main changes `src/**`; it does not start a Paper server. CI intentionally runs unit/build checks only and never downloads or starts a Minecraft test server. Paper integration tests must be run in a separately controlled environment when relevant, rather than automatically on every PR or push. The repository does not commit a Gradle wrapper; local setup generates one.

## Workspace baseline test

`PluginDescriptorTest` is only a packaging/scaffold smoke test. It verifies that `plugin.yml` is packaged and contains the expected plugin name, bootstrap main class, Gradle-generated project version, and configured Minecraft API version. It is not evidence that any Ultimate SMP gameplay feature has been implemented. Replace/extend it with real behavior tests as modules are developed.

## Paper integration harness

### Test layers

| Task | What runs | Needs | Part of `check` |
|---|---|---|---|
| `test` | Unit tests | nothing extra | yes |
| `harnessTest` | The harness itself against a fake process and a local stub API, plus a check of the packaged JAR | nothing extra | yes |
| `paperIntegrationTest` | The packaged JAR on a real Paper server | EULA opt-in, network, JDK 25 | no |

`harnessTest` does **not** say anything about Paper behaviour.

### Prerequisites and commands

JDK 25 and Gradle 9.2.1. The first real run also needs HTTPS access to `fill.papermc.io`, `fill-data.papermc.io` and the hosts Paperclip uses for the Mojang JAR and libraries.

```bash
gradle test                 # unit tests
gradle harnessTest          # harness self-tests
gradle paperIntegrationTest -PpaperIt.acceptEula=true   # real server
```

### EULA opt-in

Read the [Minecraft EULA](https://aka.ms/MinecraftEULA), then pass `-PpaperIt.acceptEula=true` or set `USMP_ACCEPT_MINECRAFT_EULA=true`. Only the exact value `true` counts. Without it the task fails; no server directory is created. Do not commit the property to `gradle.properties`.

### How the Paper version is resolved

`minecraftVersion` selects the project in the Fill v3 API. `paperIt.paperBuild` (pinned in `gradle.properties`) selects the build; `0` takes the newest build in `paperIt.channels` (default `RECOMMENDED,STABLE,BETA`; ALPHA is excluded). The download is verified against the SHA-256 the API publishes, and build, hash and URL are written to `build/paper-it/diagnostics/resolved-paper.properties`. Set `paperIt.paperSha256` to pin the exact bytes as well.

The server build is pinned; the compile dependency `paperApiVersion=26.4.1.build.+` still floats.

The harness itself downloads only the official Paper JAR. Paper's own launcher (Paperclip) then fetches the Mojang server JAR and libraries on first start. No third-party plugins are installed.

### Temporary server instances

Each test gets a new directory below `build/paper-it/work` with one plugin, bound to `127.0.0.1`, offline mode, a free port, a flat world and bStats disabled. The directory is deleted afterwards, also on failure (`paperIt.keepServerDir=true` keeps it). Logs stay in `build/paper-it/diagnostics`. Downloads are cached in `.gradle/paper-it-cache`.

Readiness is the `Done (…)! For help` line (`paperIt.readyPattern`) followed by a console round trip. Shutdown sends `stop`, waits `shutdownTimeoutSeconds`, then terminates and finally kills the process. A hard kill of the Gradle worker (`SIGKILL`) cannot run cleanup hooks.

### Configuration (`-PpaperIt.<name>=<value>`)

| Name | Default |
|---|---|
| `paperBuild` / `channels` / `paperSha256` | pinned / `RECOMMENDED,STABLE,BETA` / none |
| `paperJar`, `pluginJar` | download / Gradle `jar` output |
| `apiBaseUrl`, `userAgent` | PaperMC Fill / harness identifier with repository URL |
| `heap`, `jvmArgs`, `javaExecutable`, `port` | `1G`, none, test JVM, `0` (free port) |
| `startupTimeoutSeconds`, `shutdownTimeoutSeconds`, `killGraceSeconds` | `300`, `60`, `10` |
| `commandTimeoutSeconds`, `downloadTimeoutSeconds` | `30`, `300` |
| `readyPattern`, `errorPattern`, `ignoreErrorPattern` | see `HarnessConfig` |
| `cacheDir`, `workDir`, `diagnosticsDir`, `keepServerDir` | see above, `false` |

### What the real server tests verify

- Paper loads the packaged JAR; the core module loads and enables exactly once.
- `stop` disables and unloads the module cleanly with exit code 0 and no forced kill.
- A second start in the same directory behaves the same.
- A JAR with a missing main class does not enable and shows up in the error scan.
- No line matches `errorPattern` during normal runs.

Not verified: player or client behaviour, gameplay, persistence, `/reload`, plugin hot reload.

### CI and release gate

The `paper-integration` job runs on manual dispatch with the EULA checkbox, or on every run once the repository variable `USMP_ACCEPT_MINECRAFT_EULA` is `true`. Otherwise it is **skipped, which is not a pass**. Before a release, this job must have succeeded on the release commit. The automatic pre-releases of `source-build.yml` are not gated by it.

### Troubleshooting

| Symptom | Check |
|---|---|
| Task fails mentioning the EULA | Opt in as described above |
| `Request to … failed` or HTTP 403 | Network access; Fill rejects generic User-Agents |
| `No Paper … build matches` | Build number or `channels` |
| Readiness timeout | `diagnostics/<run>.log`; raise `startupTimeoutSeconds` |
| Unexpected errors | Read the run log; use `ignoreErrorPattern` only for understood, unrelated noise |

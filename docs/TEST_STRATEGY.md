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

## CI policy

Every PR and push to main must pass the `Build, test, and publish` workflow. Its Linux job validates Bash syntax, compiles the Python hook/MCP server, parses `publishing/project.json`, then installs JDK 25 and Gradle 9.2.1 and runs `gradle clean check build`. Its Windows job parses `setup.ps1` with the Windows PowerShell parser. The source-build release job reuses the same build output and runs only when a push to main changes `src/**`; it does not start a Paper server. CI intentionally runs unit/build checks only and never downloads or starts a Minecraft test server. Paper integration tests must be run in a separately controlled environment when relevant, rather than automatically on every PR or push. The repository does not commit a Gradle wrapper; local setup generates one.

## Workspace baseline test

`PluginDescriptorTest` is only a packaging/scaffold smoke test. It verifies that `plugin.yml` is packaged and contains the expected plugin name, bootstrap main class, Gradle-generated project version, and configured Minecraft API version. It is not evidence that any Ultimate SMP gameplay feature has been implemented. Replace/extend it with real behavior tests as modules are developed.

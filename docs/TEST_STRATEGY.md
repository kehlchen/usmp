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

### Advancements
- PLAYER progress is isolated per UUID
- SERVER progress is shared and completes only once
- Server completion and personal contributor credit are separate
- ALL / ANY / N_OF_M criterion and prerequisite rules
- Required chapter advancements and quota-group behavior
- Optional content does not block chapter completion
- Secret draw without replacement and hidden-information safety
- Repeatable/event instance uniqueness and history preservation
- Graph cycle, missing-reference, duplicate-ID, and scope validation
- Dynamic target frozen at activation
- New player inherits shared chapter state without retroactive contributor credit
- Duplicate completion events and reward grants are idempotent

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

Every PR and push to main must run `./gradlew check`. Release jobs must build the JAR and attach test/build outputs. External Paper server integration tests may use a separate job if startup time or licensing constraints require it, but must be run before releases and for changes to high-risk systems.

## Workspace baseline test

`PluginDescriptorTest` is only a packaging/scaffold smoke test. It verifies that `plugin.yml` exists and points to the bootstrap entry point. It is not evidence that any Ultimate SMP feature has been implemented. Replace/extend it with real behavior tests as modules are developed.

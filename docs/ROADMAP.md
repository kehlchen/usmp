# Roadmap

This is a dependency-aware roadmap, not a promise that every optional feature belongs in the first release.

## Foundation

- [ ] Repository and build scaffold
- [ ] Module lifecycle and dependency model
- [ ] Core service/event registry
- [ ] Permission/command/config/message infrastructure
- [ ] Database abstraction, migrations, backup plan
- [ ] Logging, diagnostics, health report
- [ ] Setup wizard (GUI + console)

## Progression engine

- [ ] Goal domain model and state machine
- [ ] Major / Minor / Optional / Secret / Recurring types
- [ ] N-of-M logic and graph validation
- [ ] Automatic/manual/hybrid/event detection contracts
- [ ] Goal submissions and approval permission
- [ ] Contribution tracking and achievement grants
- [ ] Unlock graph / unlock adapters
- [ ] Chapter completion and inherited global progression
- [ ] Dynamic player-based scaling frozen per instance
- [ ] Goal tree UI and history
- [ ] Worldborder expansion integration

## Chapter content

- [ ] Overworld Foundation
- [ ] Overworld Infrastructure
- [ ] Overworld Exploration / Structures / Biomes
- [ ] Villages and Raids
- [ ] Community Projects / Spawn
- [ ] Collection and Overworld Museum milestone
- [ ] Overworld Mastery
- [ ] Nether chapter
- [ ] End chapter and Dragon Challenge integration
- [ ] QOL chapter

## Community systems

- [ ] Progress Tree monument blueprints
- [ ] Museum (donation and registration-only)
- [ ] Starter Crate recurring supply goal
- [ ] Server History
- [ ] Events and time-limited achievements
- [ ] Public web dashboard
- [ ] Admin web dashboard

## Survival / QoL

- [ ] AFK and sleep
- [ ] Death Protection
- [ ] World Rules and CoreProtect integration
- [ ] Consent PvP
- [ ] Statistics / Leaderboards
- [ ] Messaging and personal notebook
- [ ] Essentials submodules
- [ ] Cosmetics
- [ ] Economy / Trade / Teams / Player Shops (optional)

## Quality gates

- [ ] Unit and integration test coverage for all critical state transitions
- [ ] Database migration/recovery tests
- [ ] Inventory and item dupe tests
- [ ] Real Paper test server in CI or release gate
- [ ] Performance/load test plan
- [ ] Release/upgrade/rollback docs


## Managed external dependencies

- Modrinth provider abstraction and metadata discovery.
- Owner-approved manifest with pinned compatible versions.
- Safe staged Paper plugin installation (restart required; no hot-loading).
- World-scoped datapack installation and compatibility checks.
- Terralith datapack setup with explicit world-generation warning and removal protection.
- SHA-512 verification, archive validation, backups, rollback and audit history.

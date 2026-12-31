# Roadmap

This is a dependency-aware roadmap, not a promise that every optional feature belongs in the first release. For individual feature definitions and testable acceptance criteria, see [FEATURE_CHECKLIST.md](FEATURE_CHECKLIST.md).

## Foundation

- [ ] Repository and build scaffold
- [ ] Module lifecycle and dependency model
- [ ] Core service/event registry
- [ ] Permission/command/config/message infrastructure
- [ ] Database abstraction, migrations, backup plan
- [ ] Logging, diagnostics, health report
- [ ] Setup wizard (GUI + console)

## Minecraft advancement redesign

- [ ] Implement and verify the managed datapack replacement strategy from ADR 0005, including recipe unlock preservation and third-party namespace compatibility.
- [ ] Inventory all vanilla advancement IDs and create a replacement/omission coverage matrix
- [ ] Define data-driven advancement schema compatible with vanilla criteria/requirements
- [ ] Build redesigned tabs/tree, parent-child relationships, task/goal/challenge frames
- [ ] Implement event-driven trigger adapters for blocks, items, entities, exploration, combat, and statistics
- [ ] Persist per-player criterion progress and completion
- [ ] Award vanilla XP points exactly once per completed advancement
- [ ] Ensure there are no item, money, rank, skill-point, custom-level, or other rewards
- [ ] Replace/hide default vanilla advancement content without breaking vanilla gameplay
- [ ] Add hidden advancements, localization, toasts, and optional chat announcements
- [ ] Add atomic definition validation/reload and admin preview
- [ ] Test third-party advancement compatibility on the supported Paper version
- [ ] Real Paper/client tests for the final visible advancement experience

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

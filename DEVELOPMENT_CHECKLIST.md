# Development Checklist

## Workspace
- [ ] Install JDK 25, Git, Python 3.10+, Claude Code.
- [ ] Run `./setup.sh` or `setup.ps1`.
- [ ] Confirm Paper Docs MCP through `/mcp`.
- [ ] Open as Gradle project and set Gradle JVM to JDK 25.
- [ ] Run `./gradlew printPaperConfiguration` and `./gradlew check`.

## Claude Code
- [ ] Review `CLAUDE.md` and `AGENTS.md`.
- [ ] Confirm Skills load from `.claude/skills/`.
- [ ] Confirm agents load from `.claude/agents/`.
- [ ] Confirm `/hooks` and `paper-docs` MCP.

## GitHub
- [ ] Create GitHub repository and add remote.
- [ ] Push initial commit manually.
- [ ] Enable main branch ruleset and require `build-and-test`.
- [ ] Block force pushes and branch deletion.

## Engineering
- [ ] Architecture ADRs accepted.
- [ ] Module manager tested.
- [ ] Persistence/migrations tested.
- [ ] Goal engine tested.
- [ ] Real Paper integration harness exists.
- [ ] Every issue has acceptance criteria.
- [ ] Each feature has tests/docs.
- [ ] `./gradlew check` passes.
- [ ] Pre-commit hook passes.
- [ ] No secrets/worlds/local databases committed.

## Release
- [ ] Backup and restore tested.
- [ ] Upgrade from previous release tested.
- [ ] Paper/Java compatibility verified.
- [ ] Changelog and migrations updated.
- [ ] Artifact inspected.
- [ ] Explicit approval before publish.

## Managed external dependencies
- [ ] Provider abstraction and Modrinth API v2 client.
- [ ] Minecraft-version and content-type compatibility filtering.
- [ ] Approved manifest with pinned versions and license/source metadata.
- [ ] Plugin JAR staging with restart-required state; no hot-loading.
- [ ] World-scoped datapack installation.
- [ ] Terralith datapack integration with irreversible world-generation warning.
- [ ] SHA-512 verification and HTTPS/redirect/SSRF protections.
- [ ] Archive safety (zip-slip, symlinks, entry count, decompression limits).
- [ ] Atomic install, backups, rollback and persistent install ledger.
- [ ] Admin confirmation, permissions and audit log.
- [ ] Unit and Paper integration tests for all failure and recovery paths.

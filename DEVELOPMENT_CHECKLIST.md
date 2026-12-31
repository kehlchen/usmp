# Development Checklist

## Workspace
- [ ] Clone the existing kehlchen/usmp repository.
- [ ] Install JDK 25, Git, and Python 3.10+.
- [ ] Run ./setup.sh or setup.ps1; rerun after selecting JDK 25 if Gradle setup was skipped.
- [ ] Confirm Paper Docs MCP through /mcp when using Claude Code.
- [ ] Open as a Gradle project and set Gradle JVM to JDK 25.
- [ ] Run ./gradlew clean check (or gradle clean check if no wrapper is available).

## Coding agents
- [ ] Review CLAUDE.md and AGENTS.md.
- [ ] Confirm skills load from .claude/skills/.
- [ ] Confirm agents load from .claude/agents/.
- [ ] Select one bounded task from docs/AGENT_TASKS.md or one focused prompt.
- [ ] Verify dependencies and acceptance criteria before implementation.

## GitHub
- [ ] Work on a feature branch; do not commit directly to main.
- [ ] Open a pull request against main.
- [ ] Require the build-and-test status check before merge.
- [ ] Keep workflow permissions read-only unless separately reviewed.
- [ ] Block force pushes and branch deletion.

## Engineering
- [ ] Architecture ADRs accepted.
- [ ] Module manager tested.
- [ ] Persistence/migrations tested.
- [ ] Goal engine tested.
- [ ] Real Paper integration harness exists.
- [ ] Every issue has acceptance criteria.
- [ ] Each feature has tests/docs.
- [ ] build-and-test passes.
- [ ] Local pre-commit hook passes where Gradle is installed.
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
- [ ] Manual install policy: metadata checks may run, but every artifact install/update requires explicit admin selection and confirmation.
- [ ] Terralith remains optional and is never auto-downloaded or auto-installed.
- [ ] Plugin JAR staging with restart-required state; no hot-loading.
- [ ] World-scoped datapack installation.
- [ ] Terralith datapack integration with irreversible world-generation warning.
- [ ] SHA-512 verification and HTTPS/redirect/SSRF protections.
- [ ] Archive safety (zip-slip, symlinks, entry count, decompression limits).
- [ ] Atomic install, backups, rollback and persistent install ledger.
- [ ] Admin confirmation, permissions and audit log.
- [ ] Unit and Paper integration tests for all failure and recovery paths.

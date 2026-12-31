# Implementation Prompt 31 – Managed External Dependencies

Read `CLAUDE.md`, `AGENTS.md`, `docs/TECHNICAL_ARCHITECTURE.md`, `docs/SECURITY_MODEL.md`, and `docs/integrations/MANAGED_DEPENDENCIES.md`, plus the `managed-dependencies` skill.

Implement a modular managed-dependency system for administrator-approved third-party Paper plugins and world datapacks. Start with Modrinth as the provider. This task is not permission to silently install arbitrary projects or execute downloaded code without owner approval. The default policy is manual: metadata searches and update checks may run, but artifact downloads/installs/updates require explicit administrator action and confirmation.

## Scope
- Provider abstraction with Modrinth API v2 implementation.
- Project and version discovery filtered by exact Minecraft version, content type and loader/platform.
- Typed artifacts: `PAPER_PLUGIN` and `DATAPACK`; keep build-time Gradle libraries out of scope.
- Built-in integration manifest with pinned versions and publisher/license/source metadata.
- Admin commands and an inventory GUI for search, details, compatibility, warnings, install, update-check, update, rollback and audit.
- Asynchronous download pipeline with timeouts, maximum size, HTTPS/redirect/SSRF checks, SHA-512 verification, archive validation, atomic staging, backups and install ledger.
- Runtime module integration and permissions.

## Terralith must be handled correctly
Terralith is optional, never required, and must never be auto-downloaded or auto-installed, including from a built-in manifest or scheduled task. It requires explicit administrator selection and confirmation every time. Terralith on Paper is a datapack. Resolve its Modrinth project slug `terralith` using the datapack artifact/platform, never a Fabric/Forge/NeoForge mod JAR. Match the exact server Minecraft version. Show an irreversible world-generation warning. Recommend installation before creating the world. Since the publisher warns not to remove it from an existing world, disable one-click removal after world generation may have occurred. Do not promise safe migration or retroactive regeneration.

## Critical safety rules
- Never hot-load or hot-unload Paper plugin JARs. Stage JARs in a pending directory and require a restart.
- Datapacks are installed into a selected world's `datapacks/` directory; explain reload/restart needs.
- Every install and update requires explicit administrator action and confirmation; do not provide an automatic-install policy.
- New external projects require explicit server-owner approval.
- Never download from arbitrary URLs supplied by untrusted users.
- Validate redirects and reject private/loopback/link-local destinations.
- Prevent zip-slip, path traversal, symlink extraction and decompression bombs.
- Verify provider SHA-512 before installation.
- Never overwrite without backup and confirmation.
- Never do network/filesystem I/O on the Paper main thread.
- All installs, updates, rollbacks and failed attempts must be audited.

## Acceptance criteria
- Compatible Modrinth versions are selected deterministically.
- Wrong content type, loader or Minecraft version is rejected.
- Corrupted, oversized, malicious or incomplete downloads are rejected safely.
- Plugin JARs only become active after server restart.
- Datapacks are installed per world.
- Terralith warning and post-generation removal protection work.
- Rollback restores previous files where safe.
- All important paths have tests with real assertions.
- Build, tests, documentation and implementation status are updated.

First inspect the repository and propose a bounded implementation plan. Do not implement unrelated modules in this task.

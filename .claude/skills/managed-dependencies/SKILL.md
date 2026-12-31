---
name: managed-dependencies
description: Design or implement safe external Paper plugin and datapack integrations, including Modrinth discovery, downloads, verification, staging, rollback and world-safety warnings.
---

# Managed External Dependencies Skill

Read `docs/integrations/MANAGED_DEPENDENCIES.md` before changing this area.

## Mandatory distinctions
- Paper plugin JARs are executable code: stage to `plugins/`, require restart, never hot-load.
- Datapacks are world-scoped content: install under the selected world's `datapacks/` directory.
- Terralith is a datapack on Paper, not a Paper plugin. Never select its Fabric/Forge/NeoForge artifact.
- External artifact policy defaults to manual; metadata checks may run, but every download/install/update requires explicit administrator action and confirmation.
- Terralith is optional, never required, and must never be auto-downloaded or auto-installed.
- Terralith is unsafe to remove after world generation; warn and lock removal once chunks may have been generated.
- Gradle libraries are build-time dependencies and must not be managed by this runtime feature.

## Implementation procedure
1. Inspect existing module architecture and dependency policy.
2. Verify Modrinth API endpoints and response fields from official docs.
3. Model provider, project, version, artifact, compatibility and install records separately.
4. Implement asynchronous metadata/download work with bounded timeouts and size limits.
5. Verify HTTPS destination policy, SHA-512, archive safety and target paths.
6. Stage atomically, create backups, record an audit/install ledger and support rollback where safe.
7. Require explicit administrator selection and confirmation for every install and update. Never background-download or auto-install artifacts.
8. Add unit tests plus Paper integration tests for lifecycle/filesystem behavior.
9. Document restart/reload requirements and world compatibility limitations.

Never claim arbitrary third-party content is safe. Never install or execute untrusted JARs automatically. Never perform network or filesystem I/O on the Paper main thread.

# Managed External Dependencies

## Goal

Ultimate SMP may manage approved third-party server content from trusted distribution providers. The first provider is Modrinth. This is a dependency-management feature, not an unrestricted remote code loader.

## Important content types

1. **Paper plugin JAR**: install into the server's `plugins/` directory. A plugin JAR is executable code. Stage downloads and require a controlled server restart before it becomes active. Never hot-load, dynamically classload, or use PlugMan-style loading/unloading.
2. **Datapack ZIP**: install into a selected world's `datapacks/` directory. Datapacks are world-scoped and can affect world generation, recipes, loot, functions, and registries. Prefer installation before world creation. Depending on the datapack and Minecraft version, a restart or datapack reload may be required. Do not promise that arbitrary datapacks are safe to add/remove on an existing world.
3. **Resource pack**: do not install as a server plugin. Future support may configure the server resource-pack URL/hash, but must be a separate feature.
4. **Libraries**: build-time Java dependencies belong in Gradle, not the runtime dependency manager.

## Terralith reference integration

Terralith is a world-generation datapack (and has separate mod artifacts on some loaders); on a Paper server use the **datapack** artifact, not Fabric/Forge/NeoForge JARs. The project is discoverable on Modrinth as `terralith` and must be resolved using the server's exact Minecraft version and the `datapack` loader/platform filter.

Critical world-safety rule: Terralith's publisher warns that it should not be removed from an existing world and recommends using a new world/reset rather than adding it to an already-generated world. Therefore:

- Terralith is optional, never required, and is not part of the default setup flow.
- The setup wizard may display Terralith as an optional choice, but must never download or install it automatically.
- Installation requires an explicit administrator selection and confirmation after the irreversible-world-generation warning.
- No startup hook, background task, scheduled maintenance window, approved manifest, or default preset may auto-download or auto-install Terralith.
- Do not offer a one-click uninstall after a world has generated chunks with Terralith.
- Never install the Fabric/NeoForge mod artifact on Paper.
- If the selected version is incompatible with the server's Minecraft version, block installation.

Reference: https://modrinth.com/datapack/terralith

## Provider API

Initial provider: Modrinth API v2 (`https://api.modrinth.com/v2`). Use documented endpoints, not scraped HTML:

- `GET /project/{id|slug}` to resolve project metadata.
- `GET /project/{id|slug}/version` with game-version and loader filters to list compatible versions.
- `GET /version/{id}` if a pinned version ID is selected.

Use the official Modrinth API documentation: https://docs.modrinth.com/api/

Set an identifiable User-Agent containing plugin name/version and a contact URL. Respect rate limits and cache project/version metadata. Do not hardcode CDN URLs; use the version file URL returned by the API.

## Manifest and policy

Keep a version-controlled manifest for built-in integrations. Each entry should include:

- stable integration ID and display name
- provider and project slug/ID
- expected content type (`PAPER_PLUGIN` or `DATAPACK`)
- target directory/world scope
- allowed loaders/platforms
- supported Minecraft versions or compatibility policy
- pinned version or explicit update policy
- publisher/project URL and license metadata
- whether restart/reload is required
- risk level and installation warning

Never infer that a project is safe merely because it exists on Modrinth. The server owner must approve installation. Built-in integrations are recommendations, not silent auto-installs.

## Secure download/install pipeline

1. Resolve the project from the configured provider.
2. Verify expected project type, server-side environment, platform/loader and Minecraft compatibility.
3. Resolve a version using explicit filters. Prefer pinned versions for production servers.
4. Require the selected file to be primary or explicitly selected; reject ambiguous results.
5. Download to a temporary file with strict connect/read timeouts and a configurable maximum size.
6. Require HTTPS; validate redirects and reject private, loopback, link-local, or non-HTTPS destinations. Prevent SSRF and path traversal.
7. Verify SHA-512 from provider metadata before moving the file.
8. Validate archive structure and reject zip-slip paths, symlinks, excessive entry counts, and decompression bombs.
9. Record source URL, project/version IDs, hashes, license, installer identity, timestamp, and target in an install ledger.
10. Atomically stage the artifact. Never overwrite an existing file without backup and explicit approval.
11. For plugin JARs, mark `RESTART_REQUIRED`; do not hot-load.
12. For datapacks, target the selected world's `datapacks/` folder and report whether reload/restart is needed. Worldgen datapacks should be installed before world creation or before any chunks are generated.
13. Roll back filesystem changes if any step fails.

## Commands / GUI

Proposed admin commands:

- `/usmp dependencies` — list managed integrations and status
- `/usmp dependency search <query>` — search supported provider
- `/usmp dependency info <project>` — show metadata, type, compatibility, license and warnings
- `/usmp dependency install <project> [version] [world]` — stage install after confirmation
- `/usmp dependency update-check` — report available updates only
- `/usmp dependency update <id> [version]` — stage approved update
- `/usmp dependency rollback <id>` — restore previous staged artifact where safe
- `/usmp dependency audit` — display install ledger

Use explicit confirmation GUI for destructive/world-affecting actions. Separate `dependency.install`, `dependency.update`, and `dependency.manage` permissions. All actions go to the admin audit log.

## Automatic behavior

The default policy is `manual`. Metadata searches and update checks may run without approval, but no artifact may be downloaded, staged, installed, or updated in the background. Every artifact installation and update requires an explicit administrator action and confirmation.

Terralith is always optional and manual, including when it appears in a built-in manifest. It must never be treated as a required dependency or installed by startup, scheduled maintenance, a preset, or an approved-manifest background process.

## Tests

- API compatibility filtering and version selection
- provider rate limits, timeouts, malformed JSON, unavailable provider
- SHA-512 mismatch and interrupted downloads
- malicious redirects, SSRF, path traversal, zip-slip and oversized archives
- duplicate install, overwrite confirmation, backup and rollback
- plugin JAR staging and restart-required status (no hot-load)
- world-scoped datapack installation
- Terralith warning/confirmation and removal lock after world generation
- install ledger and audit log persistence
- no network or filesystem work on the Paper main thread

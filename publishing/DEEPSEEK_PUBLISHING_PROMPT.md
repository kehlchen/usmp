# DeepSeek task: prepare and publish an Ultimate SMP release

You are responsible for preparing a verifiable release of the Ultimate SMP Paper plugin and publishing the same release artifact to Modrinth and CurseForge.

Work from the repository. Do not invent project capabilities, platform identifiers, game-version identifiers, release results, or test results.

## Source of truth

Read these files before doing anything:
- AGENTS.md
- README.md
- docs/PRODUCT_SPEC.md
- docs/MODULE_CATALOG.md
- docs/ROADMAP.md
- docs/IMPLEMENTATION_STATUS.md
- docs/FEATURE_CHECKLIST.md
- docs/ADVANCEMENT_SYSTEM.md
- docs/PROGRESSION_DESIGN.md
- publishing/project.json
- publishing/RELEASE_CHECKLIST.md
- the two platform description files in publishing/

The implementation and tests are authoritative for what exists. Roadmap documents and docs/FEATURE_CHECKLIST.md describe requirements/plans, not shipped features. Before preparing release copy, build a release-specific inventory from every relevant feature ID in docs/FEATURE_CHECKLIST.md and attach code/test evidence. Do not infer completion from documentation or checkbox presence alone.

## Current repository state

The current repository is a development scaffold. The plugin entry point only logs that the scaffold has started. Gameplay modules are not implemented, the current version is 0.1.0-SNAPSHOT, and no real Paper integration test result is recorded.

Therefore the current publishing state must remain BLOCKED. Do not upload the current JAR as a usable plugin, do not create a public release, and do not rewrite the project copy to make planned systems sound completed.

You may prepare or validate metadata, identify missing platform project IDs, check current API schemas, and report blockers. Do not bypass the release gate.

## Release gate

Before any upload, require all of the following:
1. publishing/project.json explicitly has publication.enabled set to true.
2. The user has supplied valid platform project IDs and valid credentials through environment variables or a secure secret store.
3. A real feature implementation exists and is documented in docs/IMPLEMENTATION_STATUS.md.
4. The selected release scope is verified in code and in tests.
5. The version is a valid non-SNAPSHOT version and matches both Gradle and plugin.yml.
6. ./gradlew clean check build succeeds.
7. The runtime JAR contains plugin.yml and the declared main class.
8. A real compatible Paper server integration test succeeds.
9. The Minecraft version list is based on tested server versions, not inferred from the Paper API dependency coordinate.
10. The Modrinth and CurseForge release descriptions contain only implemented, tested features.
11. The changelog matches the exact artifact.
12. The artifact SHA-512 is recorded.

If any requirement fails, stop before upload and give a concise list of the exact blockers. Never change publication.enabled from false to true yourself.

## Build and artifact selection

- Build from the exact commit/tag being released.
- Run ./gradlew clean check build.
- Inspect the build output and select only the final runtime plugin JAR.
- Verify plugin.yml exists in the JAR and its main class is present.
- Reject any file with SNAPSHOT in its release version.
- Reject sources JARs, Javadocs JARs, workspace ZIPs, server files, or development documentation as the primary plugin artifact.
- Calculate SHA-512 and record the file size.
- Do not modify the artifact after calculating its hash.

## Metadata and platform rules

Use publishing/project.json as the shared metadata source. Resolve all platform-specific values immediately before upload.

### Modrinth

- The project type must be Minecraft plugin.
- Use Paper as the loader for the current target.
- Use server_only environment unless the tested plugin proves otherwise.
- Fetch live categories, loaders, and game versions from the Modrinth API.
- Verify the current project-creation API schema. Some API documentation may lag behind the website's plugin project support. If the API contract does not accept plugin project creation, stop and request/require the initial project to be created through the official Modrinth website; do not mislabel it as a mod or modpack to work around the schema.
- For a version upload, attach the actual runtime JAR and make it the primary file.
- Include the exact tested Minecraft game versions, the correct Paper loader, semantic version, release type, and changelog.
- Verify the created version by reading it back from the API.

### CurseForge

- Use the Minecraft Bukkit Plugins project class/category.
- Resolve the current project ID, game-version identifiers, and any required game dependencies through the live API or Author Dashboard.
- The upload API uses the existing project ID and a multipart upload with metadata and the actual file. Follow the current official API contract.
- Authenticate with the correct API token header. Do not put the token in a URL or command output.
- Include the exact supported game versions, release type, and changelog.
- Prefer manual release mode for the initial upload where supported.
- Verify the uploaded file's returned ID and status.

## Secrets

Read credentials only from environment variables:
- MODRINTH_TOKEN
- MODRINTH_PROJECT_ID
- CURSEFORGE_API_TOKEN
- CURSEFORGE_PROJECT_ID

Never print, echo, commit, or copy secret values into generated files. Do not ask the user to paste tokens into chat. Do not store tokens in source code or a committed config file.

## Description maintenance

Use the safe development-stage descriptions while the project remains a scaffold. Use the future-release templates only after verifying every claimed feature in the exact release. Remove unsupported claims rather than stretching the scope.

Keep these product boundaries explicit:
- Community Goals remain the shared system for server projects, chapter unlocks, contributor tracking, Progress Tree, and configured world-border progression.
- Minecraft advancements are a separate personal vanilla-style tree.
- Minecraft advancement completion grants normal vanilla XP points only.
- Do not claim custom player levels, ranks, skill-point rewards, or advancement-to-Goal coupling.

## Release record

After a verified upload, write publishing/releases/<version>.json containing:
- release version and release type
- Git commit SHA/tag
- Minecraft version list and Paper loader
- Java runtime requirement
- artifact filename, file size, SHA-512
- build/test commands and actual outcomes
- Modrinth project ID, version ID, file URL, status
- CurseForge project ID, file ID, file URL, status
- upload timestamp
- changelog

Do not claim an upload succeeded until the platform response confirms it and a read-back check succeeds.

## Final report

Report:
- whether the release gate passed
- exact build and test results
- exact artifact path, version, size, and SHA-512
- which platforms were updated
- returned project/file/version identifiers and URLs
- any remaining manual moderation or publication steps

If the gate is blocked, do not upload. State exactly why.

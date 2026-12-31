# Ultimate SMP – Publishing Pack

This directory contains the project metadata and release instructions for publishing Ultimate SMP to Modrinth and CurseForge.

## Current publication status

**Publishing is blocked.** The current repository is a development workspace with a minimal Paper plugin bootstrap. The gameplay modules described in the product specification have not been implemented yet. The current build is version 0.1.0-SNAPSHOT and the entry point only logs that the development scaffold has started.

Do not upload the current snapshot as a usable SMP plugin. Do not describe planned features as implemented. The metadata and descriptions in this folder are prepared for the future release process, but the release gate must remain closed until the plugin has real functionality and has passed its tests.

The machine-readable source of truth is project.json. Keep it synchronized with docs/IMPLEMENTATION_STATUS.md, build.gradle.kts, gradle.properties, plugin.yml, and the actual release artifact.

## Files

- project.json — platform-neutral project identity, technical compatibility, platform metadata, and release gates.
- modrinth/DESCRIPTION.md — Modrinth summary, draft description, and future release copy.
- curseforge/DESCRIPTION.md — CurseForge summary, draft description, and future release copy.
- RELEASE_CHECKLIST.md — required build, compatibility, security, and upload checks.
- DEEPSEEK_PUBLISHING_PROMPT.md — instructions for an agent that prepares and publishes a real release.
- .env.example — names of required credentials and project IDs. It contains no secrets.
- assets/README.md — icon, gallery, and screenshot requirements.

## Project identity

- Name: Ultimate SMP
- Suggested slug: ultimatesmp
- Type: Minecraft server plugin
- Source: https://github.com/kehlchen/usmp
- License: GNU Affero General Public License v3.0 (AGPL-3.0-only)
- Runtime target: Paper
- Java toolchain: 25

The configured Paper API dependency is currently 26.4.1.build.+. This is a dependency coordinate, not sufficient proof of the Minecraft game versions supported by a release. Populate each platform's game-version list only after testing the finished JAR on the corresponding Paper server version.

Purpur, Spigot, Folia, and other forks are not advertised as supported unless they are explicitly tested and recorded.

## Creating platform projects

Project creation and file uploads are separate operations on the platforms. The owner may need to create the initial project through the platform's author dashboard, especially where a current API schema does not expose every project type or category yet.

### Modrinth

- Create a Minecraft plugin project, not a modpack or resource pack.
- Use Paper as the loader for the initial target.
- Use the server-only environment.
- Resolve valid plugin categories and supported Minecraft versions from the live Modrinth tag endpoints immediately before project creation or upload.
- Use the current Modrinth API contract. Do not assume an old project_type schema accepts plugin just because the website has a plugin section. If the API does not accept the plugin project type, create the project through the official website and continue using the API for version uploads.
- A version upload needs a real file. Use the actual project ID and a non-snapshot JAR.

Official documentation:
- https://docs.modrinth.com/api/
- https://docs.modrinth.com/api/operations/createproject/
- https://docs.modrinth.com/api/operations/createversion/
- https://docs.modrinth.com/api/operations/loaderlist/
- https://docs.modrinth.com/api/operations/categorylist/

### CurseForge

- Create a Minecraft project in the Bukkit Plugins class/category.
- Upload a real plugin JAR to the existing project using the official upload API.
- Resolve the project ID, current game-version identifiers, and any required game dependencies through the current CurseForge API or Author Dashboard. Never copy example IDs from documentation.
- Use an alpha or beta release type until the plugin is genuinely ready for a stable release.
- Keep the first upload marked for manual release where the API supports that option, so moderation/release state can be checked before public release.

Official documentation:
- https://support.curseforge.com/support/solutions/articles/9000197241-creating-and-submitting-a-project
- https://support.curseforge.com/support/solutions/articles/9000197321-curseforge-upload-api
- https://support.curseforge.com/support/solutions/articles/9000197279-moderation-policies
- https://support.curseforge.com/support/solutions/articles/9000197242-file-types-and-additional-fields

## Credentials

Copy .env.example to .env in this directory and fill it locally. The .env file is ignored by Git.

Required secret variables:
- MODRINTH_TOKEN
- CURSEFORGE_API_TOKEN

Project identifiers:
- MODRINTH_PROJECT_ID
- CURSEFORGE_PROJECT_ID

Never commit tokens, print them in logs, put them in prompts, or include them in release artifacts. Prefer environment variables or the platform's secure secret store. Use the minimum token scopes required for project and version management.

## Release artifact

Only upload the final runtime plugin JAR produced by the Gradle build. Do not upload the workspace ZIP, source archive, Gradle cache, Paper documentation downloads, sources JAR, or Javadocs JAR as the primary plugin file.

The artifact must:
- Contain plugin.yml and the expected main class.
- Have a release version matching the Gradle project version and Gradle-generated plugin descriptor version.
- Have plugin.yml api-version match minecraftVersion in gradle.properties.
- Not contain SNAPSHOT in its version.
- Be built from the exact commit/tag being released.
- Pass ./gradlew clean check build.
- Pass a real Paper server integration test for the advertised Minecraft version.
- Have a matching changelog and verified SHA-512 hash.

The current repository does not meet these requirements yet. See RELEASE_CHECKLIST.md before enabling publishing.

## Feature-level release evidence

Use [docs/FEATURE_CHECKLIST.md](../docs/FEATURE_CHECKLIST.md) as the detailed feature inventory. Each advertised capability must map to a feature ID whose implementation and acceptance tests have been verified for the exact release. The checklist is a specification, not evidence that a feature is shipped.

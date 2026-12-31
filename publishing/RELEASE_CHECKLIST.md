# Release checklist

A release is publishable only when every required gate below is satisfied. Planned roadmap items are never evidence that a feature exists.

## 1. Implementation gate

- [ ] docs/IMPLEMENTATION_STATUS.md identifies the functionality included in this release as implemented.
- [ ] No planned, stubbed, placeholder, or TODO-only feature is described as available.
- [ ] The actual plugin entry point does more than log that the development scaffold started.
- [ ] Commands, permissions, configuration, defaults, and installation instructions match the built JAR.
- [ ] README and platform descriptions distinguish community Goals from personal Minecraft advancements.
- [ ] The Minecraft advancement system remains separate from community Goals.
- [ ] Advancement rewards are normal vanilla XP points only; no custom levels are claimed or implemented.
- [ ] The release description lists only features included in this exact release.

## 2. Version and build gate

- [ ] Choose a valid semantic version. Use a pre-release suffix for alpha/beta builds.
- [ ] Set the Gradle project version; plugin.yml version is generated from project.version during resource processing.
- [ ] Confirm plugin.yml api-version matches minecraftVersion in gradle.properties.
- [ ] The version contains no SNAPSHOT suffix.
- [ ] Build from the exact commit intended for release.
- [ ] Run ./gradlew clean check build successfully.
- [ ] Inspect the JAR and confirm plugin.yml exists.
- [ ] Confirm the plugin.yml main class exists inside the JAR.
- [ ] Confirm the JAR is the runtime artifact, not a sources or Javadocs artifact.
- [ ] Compute and record SHA-512 and file size.

## 3. Compatibility gate

- [ ] Resolve the exact Minecraft game version(s) supported by the tested Paper server.
- [ ] Start the plugin on every advertised Paper version.
- [ ] Verify enable/disable, startup logs, commands, permissions, configuration, and persistence.
- [ ] Run feature-specific integration tests on a real Paper server.
- [ ] Test restart and upgrade behavior for persistent data.
- [ ] Advertise Purpur, Spigot, Folia, or other forks only after separate compatibility tests.
- [ ] Use Java 25 only where required by the actual build/runtime target; list the runtime requirement clearly.

Do not infer the Minecraft game version from the Paper API dependency string. The configured coordinate 26.4.1.build.+ is not, on its own, a compatibility test.

## 4. Documentation and assets

- [ ] Changelog describes only changes in this artifact.
- [ ] Installation and configuration instructions are accurate.
- [ ] Project icon is ready and meets platform image requirements.
- [ ] Gallery images show real, current features from the release.
- [ ] Screenshots do not depict features that are absent from the JAR.
- [ ] License is set to AGPL-3.0-only and matches the repository LICENSE file.
- [ ] Source repository URL is correct.
- [ ] No unrelated third-party assets are included without permission and attribution.

## 5. Modrinth

- [ ] Confirm the project is a Minecraft plugin project.
- [ ] Resolve project categories and Paper loader compatibility from the live Modrinth tag endpoints.
- [ ] Resolve exact Minecraft game version names from the live game-version endpoint.
- [ ] Use server_only environment unless the implementation proves a different environment.
- [ ] Set a meaningful version name and semantic version number.
- [ ] Set version_type to alpha, beta, or release according to actual stability.
- [ ] Attach the built runtime JAR as the primary file.
- [ ] Add a changelog for that exact version.
- [ ] Verify the returned project/version status and file metadata.
- [ ] Never send an unsupported project_type value. The plugin project type and upload contract must be checked against the current API; use the website to create the initial project if required by the current API schema.

## 6. CurseForge

- [ ] Confirm the project uses the Minecraft Bukkit Plugins project class/category.
- [ ] Resolve the current project ID and supported game-version IDs using the Author Dashboard or API.
- [ ] Resolve any required game dependency IDs at upload time; never reuse sample IDs.
- [ ] Upload the exact same tested runtime JAR used for Modrinth.
- [ ] Provide the correct release type and changelog.
- [ ] Use manual release mode for the first upload where supported.
- [ ] Verify the uploaded file and its moderation/release status.

## 7. Secret and upload safety

- [ ] Credentials are supplied through environment variables or an approved secret store.
- [ ] No token is stored in Git, logs, prompts, release notes, or artifacts.
- [ ] Tokens have only the required scopes.
- [ ] Upload target project IDs are explicitly configured.
- [ ] Publishing is enabled intentionally; the current default is disabled.
- [ ] Upload response is checked and the final public/draft listing is verified.
- [ ] A release record is written with commit SHA, version, artifact hash, platform file IDs, and URLs.

## Current status

**BLOCKED.** The current repository state is a development scaffold, the project version is 0.1.0-SNAPSHOT, gameplay implementation has not started, and no real Paper integration test result is recorded. Do not publish the current artifact as a playable plugin.

## 8. Feature-by-feature release evidence

- [ ] Read docs/FEATURE_CHECKLIST.md and identify every feature included in this release.
- [ ] Create a release-specific feature inventory using the feature IDs from that file.
- [ ] For every advertised feature, record implementation/code evidence.
- [ ] For every advertised feature, record passing unit and/or real Paper integration test evidence as appropriate.
- [ ] Verify optional features are explicitly included or excluded; unchecked optional items are not shipped.
- [ ] Resolve every SPEC REQUIRED item before claiming the corresponding feature exists.
- [ ] Confirm the release description does not imply that any unchecked, partial, missing, or N/A feature is available.
- [ ] Attach the release-specific feature inventory to the release record.

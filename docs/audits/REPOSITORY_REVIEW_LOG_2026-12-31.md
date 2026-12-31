# Repository Review Log — 2026-12-31

This log records the repository-wide review work and every change prepared in the associated pull request. A proposed fix is not marked verified until its CI or runtime check passes.

## Review scope

- Repository: https://github.com/kehlchen/usmp
- Base branch: main
- Tracked-file inventory: 116 files in the final reviewed branch tree (including 45 directory entries in the Git tree response; 116 blobs/files).
- Areas reviewed: build configuration, plugin bootstrap and descriptor, tests, setup scripts, local hooks, GitHub Actions, Claude agents/skills/rules, all 31 implementation prompts, product and technical specifications, feature checklist, roadmap, publishing materials, integrations, and repository hygiene.
- Runtime state: development scaffold only. The plugin entry point logs startup/shutdown; gameplay modules are not implemented.
- Feature checklist baseline: 95 feature IDs, no duplicate IDs, all acceptance boxes unchecked. The checklist is a specification, not implementation evidence.

## Findings and actions

| ID | Severity | Finding | Action taken | Verification status |
|---|---|---|---|---|
| AUD-01 | High | Bootstrap importer had contents: write, reconstructed an archive, and pushed generated files directly to main. Archive chunks were absent from the tracked tree. | Remove importer workflow and bootstrap script; maintain source files directly; add read-only build/test CI. | Workflow definition reviewed; CI run pending. |
| AUD-02 | High | Vanilla advancement replacement had no viable Paper API strategy. advancementIterator cannot remove entries; deprecated UnsafeValues removal only deletes entries previously loaded through its own load API. | Add ADR 0005 and align advancement spec, architecture, roadmap, skill, and checklist around a managed datapack. Prohibit NMS/reflection/packet interception/iterator mutation shortcuts. | Paper 26.4.1 Javadocs checked. Runtime/client compatibility unverified. |
| AUD-03 | High | XP exactly-once behavior crossed player-data and plugin-database stores without a crash protocol. | Require a durable grant journal/marker and recovery/reconciliation tests. State that a database transaction alone cannot guarantee exactly-once delivery across both stores. | Design requirement documented; no runtime implementation or crash test exists. |
| AUD-04 | High | External dependency docs allowed approved-manifest background downloads, conflicting with manual approval and Terralith optionality. | Default artifact policy is manual. Metadata checks may run, but every download/install/update needs explicit admin action and confirmation. Terralith is optional and never auto-installed. | Documentation aligned; no dependency installer exists. |
| AUD-05 | Medium | Plugin descriptor omitted api-version and its version was separate from Gradle. | Generate descriptor version from project.version and api-version from minecraftVersion; extend descriptor smoke test. | CI passed in run 52971065848, including the descriptor test. |
| AUD-06 | Medium | Linux and Windows setup behavior differed; shell setup could attempt Gradle without Java and Windows setup omitted parts of the setup report/hook flow. | Align setup behavior, skip Gradle/Javadocs when Java 25 is unavailable, write setup status, configure Git hooks when inside the repo. | Bash syntax and Windows PowerShell parsing passed in CI; full setup execution remains untested. |
| AUD-07 | Medium | Local pre-commit hook blocked commits when no wrapper was present, even if no local Gradle existed. | Use wrapper or system Gradle when available; otherwise warn and defer hard validation to required CI. | Static review only; hooks not executed on Linux/Windows. |
| AUD-08 | Medium | goal-system-design contained Minecraft advancement guidance. | Split community Goal and personal Minecraft advancement skills; update CLAUDE instructions and Goal prompts. | File/path consistency reviewed; Claude skill loading not executed. |
| AUD-09 | Medium | README/setup docs described a workspace ZIP, new repository creation, and initial push although this is already a normal Git repo. | Rewrite instructions around cloning the existing repo, feature branches/PRs, and rerunning setup after installing JDK 25. | Cross-checked against repository tree. |
| AUD-10 | Medium | No read-only PR build/test workflow existed despite docs requiring a build-and-test check. | Add CI with contents: read, JDK 25, Gradle 9.2.1, and clean check build. | Linux and Windows jobs passed in run 52971065848. |
| AUD-11 | Low | The initial CI workflow only built/tested Java and did not statically validate repository scripts or release metadata. | Add Bash syntax checks, Python compilation checks, and JSON parsing of publishing/project.json before Gradle. | Run 52969559843 passed all script/metadata checks and Gradle build/tests. |
| AUD-12 | Medium | Publishing had a second PUBLISHING_ENABLED environment flag in addition to publication.enabled in project.json. | Remove the environment flag; project.json remains the only publication gate. | JSON parsed before metadata edits; template reviewed. |
| AUD-13 | Low | .gitignore contained duplicate entries and did not consistently ignore local setup status. | Consolidate ignore rules and ignore docs/reference/SETUP_STATUS.md. | File content reviewed. |
| AUD-14 | Low | Agent task board lacked focused tasks for datapack replacement and XP crash safety. | Add ADV-T03 and ADV-T04 with scope, dependencies, and acceptance criteria. | References checked against existing ADV IDs. |
| AUD-15 | Low | Linux setup parsed the first line of `gradle --version`, which is not the version line in standard Gradle output, so a matching system Gradle was incorrectly rejected. | Parse the explicit `Gradle x.y.z` line with `awk` before comparing against the pinned version. | Bash syntax and full CI passed in run 52971065848. |
| AUD-16 | Low | Test strategy documentation still described the descriptor test as checking only the bootstrap class and omitted the Windows PowerShell parser CI job. | Update the CI description and document the exact descriptor assertions. | Documentation cross-checked against the current Gradle test and workflow. |
| AUD-17 | Low | Publishing metadata mislabeled the plugin project version as gradle_version. | Rename the field to project_version and add gradle_distribution_version=9.2.1; keep Minecraft API/game version facts explicit. | Updated JSON parsed and serialized successfully.
| AUD-18 | Medium | First CI run compiled and packaged successfully but could not start JUnit because the JUnit Platform launcher was absent from the test runtime classpath. | Add junit-platform-launcher as testRuntimeOnly, version-managed by the existing JUnit BOM. | Follow-up CI run 52968798763 passed on commit 63abca3; build, check, unit tests, and packaging succeeded. |
| AUD-19 | Low | Setup scripts accepted any system Gradle version even though the workspace/CI uses 9.2.1. | Use system Gradle only when its version is exactly 9.2.1; otherwise bootstrap the pinned local distribution. | PowerShell syntax parser and Bash syntax checks passed in CI; full setup execution remains untested. |

## Files changed

### Build, setup, and automation
- build.gradle.kts; gradle.properties; src/main/resources/plugin.yml; src/test/java/dev/kehlchen/ultimatesmp/PluginDescriptorTest.java
- setup.sh (including Gradle version parsing); setup.ps1; .gitignore; .githooks/pre-commit; scripts/quick-check.sh; scripts/claude-pre-commit-check.py
- .github/workflows/ci.yml (Linux build/test and Windows PowerShell parser jobs); docs/TEST_STRATEGY.md

### Agent instructions and task delegation
- AGENTS.md; CLAUDE.md; .claude/rules/paper-api.md
- .claude/skills/goal-system-design/SKILL.md; .claude/skills/minecraft-advancement-design/SKILL.md; .claude/skills/managed-dependencies/SKILL.md
- docs/AGENT_TASKS.md; prompts/06_GOAL_ENGINE.md; prompts/07_CHAPTERS_AND_GOAL_TREE.md; prompts/09_CONTRIBUTIONS_AND_ACHIEVEMENTS.md; prompts/10_SECRET_AND_RECURRING_GOALS.md; prompts/31_MANAGED_EXTERNAL_DEPENDENCIES.md; prompts/README.md

### Product, architecture, and release documentation
- README.md; DEVELOPMENT_CHECKLIST.md; CONTRIBUTING.md; CHANGELOG.md
- docs/SETUP_MANUAL_STEPS.md; docs/IMPLEMENTATION_STATUS.md; docs/CONFIGURATION_DESIGN.md; docs/PRODUCT_SPEC.md; docs/TECHNICAL_ARCHITECTURE.md; docs/ROADMAP.md; docs/ADVANCEMENT_SYSTEM.md; docs/FEATURE_CHECKLIST.md; docs/TEST_STRATEGY.md
- docs/decisions/0002-paper-api-only.md; docs/decisions/0005-datapack-based-advancement-replacement.md; docs/integrations/MANAGED_DEPENDENCIES.md
- publishing/.env.example; publishing/project.json; publishing/README.md; publishing/RELEASE_CHECKLIST.md

### Added
- .github/workflows/ci.yml
- .claude/skills/minecraft-advancement-design/SKILL.md
- docs/decisions/0005-datapack-based-advancement-replacement.md
- docs/audits/BASELINE_AUDIT_2026-12-31.md
- docs/audits/REPOSITORY_REVIEW_LOG_2026-12-31.md

### Removed
- .github/workflows/bootstrap-import.yml
- bootstrap-workspace.sh

## External API verification

- Paper 26.4.1 Server Javadocs: https://jd.papermc.io/paper/26.4.1/org/bukkit/Server.html
- Paper 26.4.1 UnsafeValues Javadocs: https://jd.papermc.io/paper/26.4.1/org/bukkit/UnsafeValues.html
- Paper plugin.yml documentation: https://docs.papermc.io/paper/dev/plugin-yml/

## Verification record

- Repository tree inventory: 116 tracked files (the final recursive Git tree contains 116 blobs and 45 directory entries).
- Feature checklist: 95 stable IDs, no duplicates; 733 acceptance checkboxes remain unchecked. Newly added criteria remain unchecked; no completion claim was added.
- publishing/project.json parsed before edits and after the metadata correction; updated JSON was serialized from a parsed object.
- Paper API constraints verified against official Paper 26.4.1 Javadocs.
- First GitHub Actions run (52968514570) compiled Java, processed resources, built the JAR, and compiled tests, then failed at test startup because junit-platform-launcher was missing. The failure was fixed by adding the launcher to testRuntimeOnly; the next run passed.
- Added junit-platform-launcher to testRuntimeOnly.
- Follow-up GitHub Actions run (52968798763) on commit 63abca367cccb911e7e48f792b94f356a5b38ff0 completed successfully: Gradle clean check build passed, including the descriptor test.
- Final code/setup CI run (52969559843) passed Bash syntax checks, Python compilation, publishing JSON parsing, Gradle clean check build, unit tests, and packaging.
- Bash syntax is checked in Linux CI; PowerShell syntax is checked by the Windows PowerShell parser job. The setup scripts themselves and Git hooks were not executed end-to-end on their target operating systems.
- Real Paper server/client integration was not run; no integration harness exists.
- Follow-up GitHub Actions run (52968798763) passed on commit 63abca367cccb911e7e48f792b94f356a5b38ff0. Final code/setup CI run (52969559843) passed on commit dc142d305ec8695a71ffa7ff6a88108fd71477d6.
- Earlier branch-head PR CI run (52969792950) passed on commit a6d68acb5fc4252f7c20c17d1e0a8d07eae35b3c.
- Final Linux + Windows CI run (52970242060) passed on commit 8c537d1834e336db899ab3d6f7d005e02a1f462c. Linux build/test and Windows PowerShell parsing both succeeded.
- Follow-up AUD-15 correction: the shell setup now extracts the explicit Gradle version line with `awk` rather than reading the banner's first line. Final Linux + Windows CI run 52970733185 passed on commit 665041dce827d4b0d1bb257fffd27f609622c029.
- AUD-16 documentation correction: TEST_STRATEGY.md now matches the actual descriptor test and includes the Windows PowerShell parser job.
- Final branch-head CI run (52970733185) passed after the Gradle version parsing fix and test-strategy documentation correction. Both Linux and Windows jobs succeeded.
- Added a Windows CI job that parses setup.ps1 with the Windows PowerShell parser. Both jobs passed in PR workflow run 52970242060 on commit 8c537d1834e336db899ab3d6f7d005e02a1f462c.

## Remaining open risks

1. Managed datapack strategy is an implementation direction, not a proven runtime solution. Verify 26.4.1 datapack format, vanilla recipe unlocks, third-party namespace conflicts, module disable, rollback, and live reload/restart.
2. Exactly-once XP delivery may not be provable across separate player-data and plugin-database persistence. Do not claim it until crash-injection tests prove the chosen protocol.
3. paperApiVersion=26.4.1.build.+ is dynamic. Record the resolved Paper build for every release; consider dependency locking/pinning.
4. Gradle wrapper files are not committed. Local setup generates them; CI installs Gradle 9.2.1 directly.
5. CI checks compilation, unit tests, and packaging only. It does not start a Paper server or verify client-visible behavior.
6. TEAM-01 (Teams) and SHOP-01 (Player Shops) remain SPEC REQUIRED.
7. The repository remains a scaffold. No gameplay feature in the checklist should be advertised as implemented.

## Commit/activity timeline

| Commit | Work recorded |
|---|---|
| a1be645 | Initial repository-wide hardening, specs, skills, setup, audit, and CI foundation. |
| 0ad0e92 | Require both Java 25 runtime and javac 25 in shell setup. |
| a2df1ec | Clarify publishing metadata version fields. |
| 63abca3 | Add the JUnit Platform launcher after the first CI run exposed the missing runtime dependency. |
| af4e181 | Record successful CI verification. |
| 2db4770 | Pin local setup to the CI Gradle distribution version. |
| dc142d3 | Add shell/Python/publishing metadata validation to CI. |
| a6d68ac | Correct repository inventory and record CI results. |
| 6ed13be | Add/refresh audit inventory and CI verification details. |
| 8c537d1 | Add a Windows PowerShell parser job to CI. |
| 8d12e81 | Record successful Linux and Windows CI. |
| f601206 | Correct Linux system Gradle version parsing. |
| 665041d | Align test-strategy documentation with the actual tests and CI jobs. |


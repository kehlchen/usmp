# Initial Repository Audit — Ultimate SMP

## Architecture overview

- **Project**: `UltimateSMP`, group `dev.kehlchen`, version `0.1.0-SNAPSHOT`.
- **Stack**: Paper plugin (Java, Kotlin Gradle DSL), target Minecraft `26.4.1`, Paper API `26.4.1.build.+` (dynamic), Java toolchain 25, Gradle 9.2.1 (CI) / 9.9.4 locally.
- **Runtime entry point**: `dev.kehlchen.ultimatesmp.UltimateSMPPlugin` (minimal bootstrap only — logs enable/disable, no modules).
- **Architecture style**: modular Paper plugin with separate Community Goals vs. Minecraft Advancements systems; SQLite default, MySQL/MariaDB optional (planned).
- **Specs/docs**: extensive — `docs/FEATURE_CHECKLIST.md` (95 feature IDs, 733 acceptance criteria), `docs/AGENT_TASKS.md`, `docs/IMPLEMENTATION_STATUS.md`, ADRs, technical architecture, security, test strategy.
- **Build/CI**: read-only GitHub Actions `ci.yml` (Linux build + Windows PowerShell parse) and `source-build.yml`; permissions `contents: read`.

## Build status

- **Local build**: `gradle --no-daemon clean check build` → **BUILD SUCCESSFUL** (Java 25, Gradle 9.9.4). Required setting `TMPDIR`/`java.io.tmpdir` to a writable directory; `GradleUserHome` in scratch.
- **Unit tests**: `PluginDescriptorTest` passes (plugin.yml generated metadata check).
- **CI**: configured for compilation, unit tests, packaging, shell/Python/publishing metadata validation; not a live Paper integration test.
- **Warnings**: deprecation warnings from `paperJavadocs` configuration delegate (Gradle 10 incompatibility); dynamic `build.+` version.

## Existing functionality

- Paper plugin bootstrap (enable/disable logging).
- Plugin descriptor generation (`version`, `api-version` from Gradle properties).
- One unit test: `PluginDescriptorTest`.
- Specification, documentation, ADRs, feature checklist, agent tasks, CI workflows, publishing metadata.
- No gameplay modules implemented.

## Missing functionality

- All gameplay: module manager, persistence, setup wizard, goal engine, chapter/goal tree, unlocks/worldborder, contributions, secret/recurring goals, museum/progress tree/starter crate, events, AFK/sleep/death protection, PvP/world rules/NoAdmin, essentials/QoL, statistics/economy/trade, web dashboard.
- Real Paper integration harness and client-visible verification.
- Database layer (SQLite/MySQL).
- Advancement datapack replacement strategy implementation and verification.
- Crash-injection proof for XP delivery.

## Bugs and risks

- Dynamic Paper API version (`26.4.1.build.+`) — non-reproducible builds; record resolved build per release.
- Gradle deprecation warnings (Gradle 10 incompatibility) in `paperJavadocs` config.
- No `/tmp` in environment; builds require explicit tmpdir.
- CI does not verify live Paper/client behavior.
- TEAM-01 and SHOP-01 specs still required.
- No proven datapack replacement/recipe-unlock/third-party compatibility.

## Prioritized recommendations

1. Implement core module manager + persistence (highest priority).
2. Add real Paper integration test harness.
3. Pin Paper API version and record resolved build.
4. Fix Gradle deprecation warnings.
5. Implement Community Goals engine and chapter progression.
6. Implement advancement datapack strategy with verification.
7. Add crash-injection tests for XP delivery.
8. Keep publishing gate closed until implementation complete.

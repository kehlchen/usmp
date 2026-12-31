# Baseline Audit — 2026-12-31

## Overall status

The repository is a specification and development scaffold, not a playable Ultimate SMP plugin. The only Java runtime class is a minimal Paper plugin bootstrap. The current unit test is a plugin descriptor smoke test. Gameplay modules and a real Paper integration harness are not implemented.

The final reviewed repository tree contains 116 tracked files. The feature checklist contains 95 stable feature IDs and 733 unchecked acceptance criteria. It is the detailed acceptance source of truth and must remain in the repository. Checklist boxes describe requirements, not delivered functionality.

## Main findings

1. The old bootstrap importer granted workflow write access and pushed assembled archive contents directly to main. It has been removed; source files are maintained directly in the repository.
2. The repository now has a read-only GitHub Actions build/test workflow. It runs Gradle 9.2.1 with JDK 25 and performs clean check build; it is not a live Paper integration test.
3. The plugin descriptor now generates its version and API version from Gradle properties. The descriptor test checks those generated values.
4. Paper's public advancement iterator cannot remove built-in definitions, and deprecated UnsafeValues removal is limited to advancements loaded through that API. ADR 0005 records a managed datapack direction; real Paper/client verification remains mandatory.
5. Advancement XP delivery crosses player-data and plugin-database persistence boundaries. A durable grant journal/reconciliation protocol and crash-window tests are required before exactly-once claims are made.
6. External dependency installs default to manual approval. Terralith remains optional and must never be auto-downloaded or auto-installed.
7. Community Goals and personal Minecraft advancements now have separate Claude Code skills and explicit prompt guidance.
8. Setup, contribution, and development instructions now describe the existing Git repository and feature-branch/PR workflow rather than a workspace archive import.
9. Publishing has one enablement gate: publication.enabled in publishing/project.json.

## Remaining release blockers

- No gameplay implementation.
- No real Paper server/client integration harness or result.
- No proven datapack replacement/recipe-unlock/third-party compatibility.
- No crash-injection proof for XP reward delivery.
- No resolved/pinned Paper build record for a release.
- TEAM-01 and SHOP-01 still require product specifications.

The current branch-head GitHub Actions run (52969792950) passed. This validates compilation, the descriptor unit test, shell/Python syntax checks, publishing metadata parsing, and packaging; it does not validate live Paper/client behavior. The updated workflow's Linux build/test job and Windows PowerShell parser job both passed in run 52970242060 on commit 8c537d1834e336db899ab3d6f7d005e02a1f462c. The final branch-head run 52970733185 also passed on commit 665041dce827d4b0d1bb257fffd27f609622c029 after the Gradle version parsing correction and test-strategy update.

See [REPOSITORY_REVIEW_LOG_2026-12-31.md](REPOSITORY_REVIEW_LOG_2026-12-31.md) for the detailed file-by-file change record and verification status.

---
name: release-and-maintenance
description: Use when preparing a release, changelog, version bump, migration, or compatibility update.
---


# Release workflow

- Confirm working tree and target branch.
- Run full `./gradlew clean check` and Paper integration suite.
- Verify JAR contents and plugin metadata.
- Review permissions/config defaults and migration behavior.
- Update CHANGELOG, version, README, compatibility matrix, and upgrade notes.
- Test upgrade from previous release with a copy of existing data.
- Create a release candidate tag only with user approval.
- Never publish or push without explicit user approval.

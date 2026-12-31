# Contributing

Read CLAUDE.md, AGENTS.md, and the relevant product/architecture documents. Choose one bounded task from docs/AGENT_TASKS.md or an issue with explicit acceptance criteria.

Work on a feature branch and open a focused pull request against main. Do not push directly to main, merge your own PR, publish a release, or change the publication gate without explicit project-owner approval.

Include:
- Summary and scope.
- Related task/feature IDs.
- Tests run and exact outcomes.
- Paper integration coverage or why it is not applicable.
- Data/migration, security/permission, and documentation impact.
- Known limitations and unresolved product decisions.

Run ./gradlew clean check where the wrapper is available. The build-and-test GitHub Actions workflow must pass before merge. Never claim a test passed if it was not run. Use Conventional Commits. Do not commit generated Paper docs/Javadocs, server worlds, local databases, secrets, or credentials.

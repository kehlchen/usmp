# Changelog

## Unreleased
- Added the persistence layer (CORE-05, without backup/restore): SQLite by default, optional MySQL/MariaDB, versioned migrations, transactions and bounded asynchronous execution, configured in `config.yml`. The plugin JAR now bundles both JDBC drivers.
- Added repository-wide build/test CI and hardened local setup behavior.
- Generate Paper plugin descriptor version and API version from Gradle project properties.
- Removed the archive-import bootstrap workflow; source files are maintained directly in the repository.
- Added a documented managed-datapack direction for vanilla advancement replacement and strengthened release evidence requirements.
- Ultimate SMP gameplay modules are not implemented yet.

# Manual Setup Steps

## Required local tools

- JDK 25 (verify with `java -version` and `javac -version`).
- Git.
- Python 3.10+.
- Claude Code installed and authenticated.
- IntelliJ IDEA or another Java IDE (optional but recommended).

The setup scripts do not install global developer tools or modify system package managers.

## Paper API target

The workspace currently targets `paperApiVersion=26.4.1.build.+` with Java 25 based on the current official Paper project setup example. Confirm this matches your intended server version before coding. Edit `gradle.properties` to change it.

## GitHub

1. Create an empty repository on GitHub.
2. Run `git init` if this workspace is not already a Git repository.
3. Add your remote: `git remote add origin <your-repository-url>`.
4. Create the first branch/commit after reviewing the scaffold.
5. Push manually.
6. In GitHub Settings, enable a Ruleset/branch protection for `main`:
   - require pull requests (optional for solo development but recommended)
   - require status checks (`build-and-test`)
   - block force pushes
   - block branch deletion
7. Configure repository Actions permissions to the minimum needed.

Do not put a GitHub token in this repository. Use `gh auth login` or Git Credential Manager.

## Claude Code

1. Install Claude Code using the official current instructions for your OS.
2. Run `claude` from the workspace root.
3. Approve the project-level `paper-docs` MCP server when prompted.
4. Run `/mcp` and check `paper-docs` tools.
5. If the server is not available, run `scripts/run-paper-docs-mcp.sh` manually to inspect Python errors; then restart Claude Code.
6. Start with `prompts/00_MASTER_BOOTSTRAP.md`.

## IntelliJ IDEA

1. Open the workspace as a Gradle project.
2. Set Project SDK to JDK 25.
3. Ensure Gradle JVM also uses JDK 25.
4. Reload Gradle.
5. Run `./gradlew printPaperConfiguration`, `./gradlew test`, and `./gradlew build`.

## Real Paper integration server

Create a separate local test server using a Paper build matching `paperApiVersion`. Never use a production world for tests. Accept the EULA only after reviewing Minecraft's EULA. Store test server data outside Git or under ignored paths.

## Web dashboard (later)

The plugin must work without the dashboard. When the dashboard is implemented, provision a separate host/service, TLS, backups, authentication secrets, and a database deployment plan. Do not expose a server's local database file directly to the internet.

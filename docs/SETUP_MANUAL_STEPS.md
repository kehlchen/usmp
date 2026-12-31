# Manual Setup Steps

## Required local tools

- JDK 25 (verify with `java -version` and `javac -version`).
- Git.
- Python 3.10+ (Paper Docs MCP).
- IntelliJ IDEA or another Java IDE (optional but recommended).
- Claude Code is optional; the repository prompts can be used by other coding agents.

The setup scripts do not install global developer tools or modify system package managers. If JDK 25 is missing, documentation setup continues but Gradle/Javadoc setup is skipped. Install/select JDK 25 and rerun the setup script.

## Clone and setup

```bash
git clone https://github.com/kehlchen/usmp.git
cd usmp
./setup.sh
```

On Windows PowerShell:

```powershell
git clone https://github.com/kehlchen/usmp.git
Set-Location .\usmp
.\setup.ps1
Copy-Item .mcp.windows.json .mcp.json -Force
```

The repository already contains the plain source files. Do not unpack a workspace archive, run a bootstrap importer, initialize a second repository, or create a new remote for the canonical project.

## Version configuration

- `minecraftVersion` is the intended Minecraft game version used for plugin metadata.
- `paperApiVersion` is the Paper API dependency coordinate used by Gradle.
- `javaVersion` is the Java toolchain version.

These values are related but not interchangeable. The dependency coordinate alone is not proof of supported server versions. Change the values together only after checking the matching Paper documentation and running a compatible server test.

## GitHub workflow

1. Work on a feature branch.
2. Open a pull request against `main`.
3. Require the `build-and-test` check before merge.
4. Keep Actions permissions read-only unless a workflow has a separately reviewed need.
5. Do not add a workflow that imports archives and pushes generated content directly to `main`.

Do not put a GitHub token in this repository. Use GitHub's authenticated CLI or credential manager if needed.

## Claude Code and other agents

For Claude Code:
1. Start Claude Code from the repository root.
2. Approve the project-level `paper-docs` MCP server if prompted.
3. Run `/mcp` and verify the Paper documentation tools.
4. Start with `prompts/00_MASTER_BOOTSTRAP.md` only if you want an overall repository plan.

Other coding agents can use `AGENTS.md`, `docs/AGENT_TASKS.md`, and the focused prompt files. Delegate one bounded task at a time.

## IntelliJ IDEA

1. Open the repository as a Gradle project.
2. Set Project SDK to JDK 25.
3. Ensure Gradle JVM also uses JDK 25.
4. Reload Gradle.
5. Run `./gradlew clean check`.

## Real Paper integration server

Create a separate local test server using a Paper build matching the target Minecraft version. Never use a production world for tests. Store test server data outside Git or under ignored paths. Accept the EULA only after reviewing Minecraft's EULA.

The current CI workflow runs the Gradle build and unit tests. It does not start a Paper server. Real Paper integration testing remains a separate release requirement.

## Web dashboard (later)

The plugin must work without the dashboard. When the dashboard is implemented, provision a separate host/service, TLS, backups, authentication secrets, and a database deployment plan. Do not expose a server's local database file directly to the internet.

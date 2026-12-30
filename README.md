# Ultimate SMP – Claude Code Workspace

This repository contains the complete Ultimate SMP development workspace, packaged as a bootstrap archive so the full multi-file project can be imported in one operation.

## Quick start

Clone the repository:

```bash
git clone https://github.com/kehlchen/usmp.git
cd usmp
chmod +x bootstrap-workspace.sh
./bootstrap-workspace.sh
```

The bootstrap script reconstructs the complete workspace (Claude Code instructions, 31 prompts, skills, agents, Paper Docs MCP, Gradle skeleton, tests, CI workflows and documentation) into the repository root.

Alternatively, open **Actions → Bootstrap workspace import → Run workflow** on GitHub to let GitHub Actions expand it and commit the files.

After expansion, follow the full setup guide in `README.md` from the workspace. The archive is a transport/bootstrap mechanism; the extracted workspace is the actual development environment.

## External integrations

The workspace includes a managed external dependency design for Modrinth. Terralith is treated as a world-generation datapack on Paper, not as a plugin JAR. Its world-generation warning, version filtering, checksum validation, approval flow and restart/staging rules are documented in `docs/integrations/MANAGED_DEPENDENCIES.md` after extraction.

Repository: https://github.com/kehlchen/usmp

# Ultimate SMP – Development Workspace

<!-- REPOSITORY_STATS_START -->
![Commits](https://img.shields.io/badge/commits-165-blue) ![Open Pull Requests](https://img.shields.io/badge/open%20PRs-0-purple) ![Open Issues](https://img.shields.io/badge/open%20issues-0-green)
<!-- REPOSITORY_STATS_END -->

Dieses Repository enthält den Entwicklungs-Workspace für **Ultimate SMP**. Es ist ein Projektstartpunkt mit Spezifikationen, Entwicklungswerkzeugen und einem minimalen Paper-Plugin-Grundgerüst – noch kein fertiges SMP-Plugin.

**Für Coding-Agenten:** Beginne mit [WORKSPACE.md](WORKSPACE.md) und [docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md). Diese Dateien liefern eine kompakte Projektübersicht und verhindern unnötige vollständige Repository-Analysen. Verbindliche Regeln stehen weiterhin in [CLAUDE.md](CLAUDE.md) und [AGENTS.md](AGENTS.md).

Die Dateien liegen direkt im Git-Repository. Es gibt keinen Workspace-Import und kein ZIP-Bootstrap-Verfahren.

## Inhalt

- Paper-Plugin-Grundgerüst mit Gradle Kotlin DSL
- Produkt-, Architektur-, Sicherheits- und Test-Spezifikationen
- Feature-Checklist mit stabilen IDs und prüfbaren Akzeptanzkriterien
- 31 Implementierungs-Prompts und kleine agentenfreundliche Aufgaben in `docs/AGENT_TASKS.md`
- Claude Code Agents, Skills und Rules
- Lokaler Paper Docs MCP-Server
- Veröffentlichungsunterlagen für Modrinth und CurseForge
- Git-Hook und GitHub Actions Build-/Test-CI

## Technische Zielkonfiguration

| Einstellung | Wert |
|---|---|
| Minecraft-Zielversion | `26.4.1` |
| Paper API Dependency | `26.4.1.build.+` |
| Java Toolchain | `25` |
| Build | Gradle Kotlin DSL, Gradle 9.2.1 |
| Package | `dev.kehlchen.ultimatesmp` |
| Group | `dev.kehlchen` |
| Datenbankziel | SQLite standardmäßig, MySQL/MariaDB optional |

Die Minecraft-Zielversion und die Paper-API-Abhängigkeit sind getrennte Angaben. Die Dependency-Koordinate beweist nicht, dass eine bestimmte Minecraft-Version unterstützt wird. Release-Kompatibilität wird erst nach Tests auf einem passenden Paper-Server eingetragen.

## Voraussetzungen

- Git
- JDK 25
- Python 3.10+ für den lokalen Paper Docs MCP-Server
- Claude Code optional; die Prompts und Dokumentation können auch mit anderen Coding-Agenten verwendet werden
- Internetzugang für Paper-Dokumentation und Build-Abhängigkeiten

## Setup

Klone das bestehende Repository:

```bash
git clone https://github.com/kehlchen/usmp.git
cd usmp
./setup.sh
```

Unter Windows PowerShell:

```powershell
git clone https://github.com/kehlchen/usmp.git
Set-Location .\\usmp
.\\setup.ps1
Copy-Item .mcp.windows.json .mcp.json -Force
```

Das Setup richtet die lokale Python-Umgebung für Paper Docs MCP ein, lädt die offizielle Paper-Dokumentation und versucht mit JDK 25 die passenden Javadocs sowie den Gradle Wrapper einzurichten. Wenn JDK 25 fehlt oder nicht aktiv ist, werden Gradle-Aufgaben übersprungen; installiere/aktiviere JDK 25 und führe das Setup erneut aus.

Danach:

```bash
./gradlew clean check
```

Wenn lokal kein Gradle Wrapper erzeugt werden konnte, installiere JDK 25 und führe das Setup erneut aus. GitHub Actions verwendet Gradle 9.2.1 direkt.

## Tests

```bash
gradle test                  # Unit-Tests
gradle harnessTest           # Selbsttests der Test-Infrastruktur (ohne Paper)
gradle paperIntegrationTest -PpaperIt.acceptEula=true   # echter Paper-Server
```

Der letzte Befehl akzeptiert die [Minecraft EULA](https://aka.ms/MinecraftEULA) für den temporären Testserver. Alle Optionen und die Fehlersuche stehen in der [Test-Strategie](docs/TEST_STRATEGY.md#paper-integration-harness).

## Entwicklungsworkflow

1. Lies [WORKSPACE.md](WORKSPACE.md), [docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md), `AGENTS.md` und `CLAUDE.md`.
2. Prüfe `docs/IMPLEMENTATION_STATUS.md` und die passenden IDs in `docs/FEATURE_CHECKLIST.md`.
3. Wähle genau eine begrenzte Aufgabe aus `docs/AGENT_TASKS.md` oder einen einzelnen Prompt aus `prompts/`.
4. Prüfe Abhängigkeiten, bestehenden Code und Paper-API-Verhalten, bevor du implementierst.
5. Ergänze fokussierte Tests und Dokumentation.
6. Führe `./gradlew clean check` aus, sofern der lokale Wrapper verfügbar ist.
7. Öffne einen Pull Request. Nicht direkt auf `main` arbeiten und nicht selbst mergen.

ChatGPT, DeepSeek, Kimi, Copilot und Claude können unterschiedliche Aufgaben übernehmen. Die Aufgabenliste enthält Umfang, Abhängigkeiten und Akzeptanzkriterien. Ein Agent darf keine nicht vorhandene Architektur oder Funktion voraussetzen.

## Produktgrenzen

Ultimate SMP hat zwei getrennte Progressionssysteme:

- **Community Goals** sind gemeinsame Serverprojekte. Sie steuern Kapitel, Beitragszuordnung, Progress Tree und konfigurierte Worldborder-Erweiterungen.
- **Minecraft Advancements** sind persönliche, vanilla-artige Fortschritte. Sie vergeben ausschließlich normale Minecraft-XP-Punkte und bilden kein eigenes Levelsystem.

Terralith ist eine optionale Datapack-Integration. Es wird niemals automatisch heruntergeladen oder installiert. Jede Installation erfordert eine ausdrückliche Admin-Auswahl und Bestätigung.

## Status

Die Gameplay-Implementierung hat noch nicht begonnen. Der Plugin-Einstiegspunkt ist derzeit nur ein Bootstrap. Die Feature-Checklist ist eine Spezifikation, kein Nachweis implementierter Funktionen. Der Publishing-Gate bleibt geschlossen.

- [Feature Checklist](docs/FEATURE_CHECKLIST.md)
- [Agent Task Board](docs/AGENT_TASKS.md)
- [Implementation Status](docs/IMPLEMENTATION_STATUS.md)
- [Roadmap](docs/ROADMAP.md)
- [Repository Review Log](docs/audits/REPOSITORY_REVIEW_LOG_2026-12-31.md)
- [Publishing Guide](publishing/README.md)

## Paper references

Paper documentation is downloaded locally into ignored directories during setup. It is not copied into project-owned documentation. Respect the source repository's license and attribution requirements when referencing it.

## Publishing

See [publishing/README.md](publishing/README.md). The current `0.1.0-SNAPSHOT` scaffold must not be uploaded as a usable plugin.

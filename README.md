# Ultimate SMP – Claude Code Development Workspace

Dieses Paket ist ein vorbereiteter Entwicklungs-Workspace für **Ultimate SMP**. Es enthält keine fertige SMP-Implementierung, sondern das komplette Arbeitsumfeld, mit dem Claude Code das Plugin systematisch entwickeln kann:

- Projektregeln und technische Spezifikation
- 30+ einzelne, direkt nutzbare Implementierungs-Prompts
- Claude Code Skills, Subagents und Rules
- Paper-Dokumentations-MCP-Server für lokale PaperMC-Dokumentation und Javadocs
- Managed External Dependencies: Modrinth-Integration für freigegebene Paper-Plugins und Datapacks (inkl. Terralith)
- Setup-Scripts für Linux/macOS und Windows PowerShell
- Gradle-/Java-Projektgerüst
- Git-Hooks, Testskelett und GitHub Actions
- Roadmap, Architektur-, Security- und Teststrategie

> **Wichtig:** Das ZIP enthält eine Entwicklungsumgebung und einen Projekt-Startpunkt. Die Plugin-Features selbst werden danach mit den Prompts implementiert. Claude soll nicht versuchen, alle Module in einem einzigen Durchlauf zu erstellen.

## Technische Defaults

| Einstellung | Default |
|---|---|
| Plattform | Paper API |
| Paper API Dependency | `26.4.1.build.+` |
| Java | 25 |
| Build | Gradle Kotlin DSL |
| Package | `dev.kehlchen.ultimatesmp` |
| Group | `dev.kehlchen` |
| Artifact | `UltimateSMP` |
| Datenbank | SQLite standardmäßig, MySQL/MariaDB optional |
| Tests | JUnit 5; echte Paper-Integrationstests zusätzlich |

Die Paper-Version ist absichtlich zentral in `gradle.properties` konfiguriert. Die offiziellen Paper-Projektsetup-Unterlagen zeigen derzeit `26.4.1.build.+` und Java 25 als Beispiel. Falls du stattdessen eine andere Minecraft-/Paper-Version targeten willst, ändere `paperApiVersion` und prüfe die passende Java-Version anhand der offiziellen Dokumentation.

## Managed external dependencies (Modrinth)

Der Workspace enthält jetzt eine Spezifikation, einen Claude Skill und einen Implementierungs-Prompt für ein sicheres Dependency-Management direkt im späteren Ultimate-SMP-Plugin. Ziel ist, dass Server-Admins unterstützte Inhalte wie Terralith aus Modrinth suchen, prüfen und freigegeben installieren können.

Wichtig: Terralith ist auf Paper ein **Datapack**, kein Paper-Plugin. Es muss als Datapack-Artefakt für die exakte Minecraft-Version installiert werden. Terralith warnt davor, es aus einer bereits generierten Welt zu entfernen; die Einrichtung sollte daher vor der Welterstellung erfolgen. Normale Paper-Plugin-JARs werden nur in einen Pending-Ordner gestaged und erst nach einem Serverneustart aktiv – niemals per Hot-Load.

Details: `docs/integrations/MANAGED_DEPENDENCIES.md` und der Prompt `prompts/31_MANAGED_EXTERNAL_DEPENDENCIES.md`.

## 1. Voraussetzungen

Installiere manuell:

1. **JDK 25** (nicht nur eine JRE).
2. **Git**.
3. **Python 3.10+** (für den lokalen Paper Docs MCP-Server).
4. **Claude Code**.
5. Eine Internetverbindung für Paper-Dokumentation, Javadocs und Gradle-Abhängigkeiten.

Optional: GitHub CLI (`gh`) für komfortablere Repository- und PR-Verwaltung.

Offizielle Links:

- Paper Project Setup: https://docs.papermc.io/paper/dev/project-setup/
- Paper Javadocs: https://jd.papermc.io/paper/
- Paper API Maven Repository: https://repo.papermc.io/repository/maven-public/
- Claude Code: https://code.claude.com/docs/
- Claude Code Skills: https://code.claude.com/docs/en/skills
- Claude Code MCP: https://code.claude.com/docs/en/mcp
- Claude Code Hooks: https://code.claude.com/docs/en/hooks

## 2. Setup ausführen

### Linux / macOS

```bash
unzip UltimateSMP-Claude-Workspace.zip
cd UltimateSMP-Claude-Workspace
chmod +x setup.sh scripts/*.sh .githooks/pre-commit
./setup.sh
```

Das Setup-Script:

- prüft vorhandene Tools und Java-Version
- erstellt eine lokale Python-venv für den Paper-Docs-MCP-Server
- lädt das offizielle PaperMC-Dokumentations-Repository nach `docs/reference/papermc-docs/`
- lädt die Paper API Javadocs über die offizielle Paper Maven-Registry mit Gradle herunter
- extrahiert die Javadocs nach `docs/reference/paper-javadocs/`
- erzeugt bei Bedarf den Gradle Wrapper
- richtet den lokalen Git-Pre-Commit-Hook ein, wenn das Verzeichnis bereits ein Git-Repository ist
- schreibt einen Setup-Bericht

### Windows PowerShell

```powershell
Expand-Archive .\UltimateSMP-Claude-Workspace.zip
cd .\UltimateSMP-Claude-Workspace
.\setup.ps1
```

Für Windows wird `.mcp.windows.json` bereitgestellt. Nach dem Setup kopiere sie als `.mcp.json`:

```powershell
Copy-Item .mcp.windows.json .mcp.json -Force
```

## 3. Was du selbst erledigen musst

Diese Dinge können nicht sicher automatisch für dich eingerichtet werden:

- JDK 25 installieren und in IntelliJ/IDEA als Project SDK auswählen.
- Claude Code installieren und dich anmelden.
- Bei Bedarf ein GitHub-Repository erstellen.
- GitHub-Remote konfigurieren und initialen Push selbst ausführen.
- In GitHub Branch Protection / Rulesets für `main` aktivieren.
- Entscheiden, ob das Ziel wirklich Paper `26.4.1` ist oder eine andere Version.
- Später einen echten Testserver bzw. CI-Server für Paper-Integrationstests bereitstellen.
- Optional MySQL/MariaDB und einen Webserver für das Dashboard bereitstellen.

Details: `docs/SETUP_MANUAL_STEPS.md`.

## 4. Claude Code starten

Nach erfolgreichem Setup:

```bash
claude
```

Beim ersten Start den MCP-Server in Claude Code freigeben, falls Claude danach fragt. Mit `/mcp` prüfen, ob `paper-docs` verbunden ist. Danach die Master-Bootstrap-Anweisung ausführen:

`prompts/00_MASTER_BOOTSTRAP.md`

Nicht alle weiteren Prompts direkt hintereinander ausführen. Erst Architektur und Core stabilisieren, dann abhängige Features einzeln implementieren.

## 5. Empfohlene Reihenfolge

1. `00_MASTER_BOOTSTRAP.md`
2. `01_REPOSITORY_AUDIT.md`
3. `02_ARCHITECTURE_AND_ADRS.md`
4. `03_CORE_MODULE_MANAGER.md`
5. `04_DATABASE_AND_MIGRATIONS.md`
6. `05_SETUP_WIZARD.md`
7. `06_GOAL_ENGINE.md`
8. `07_CHAPTERS_AND_GOAL_TREE.md`
9. `08_UNLOCKS_AND_WORLD_BORDER.md`
10. `09_CONTRIBUTIONS_AND_ACHIEVEMENTS.md`
11. `10_SECRET_AND_RECURRING_GOALS.md`
12. Danach die Feature-Prompts abhängig von den festgelegten APIs.

Die komplette Reihenfolge steht in `docs/ROADMAP.md`.

## 6. Wichtige Arbeitsregeln

- Claude muss zuerst die Repository-Regeln lesen.
- Eine Aufgabe = ein begrenzter Implementierungsumfang.
- Vor Änderungen bestehende Architektur und Tests untersuchen.
- Paper-API-Symbole mit dem lokalen Paper Docs MCP oder offiziellen Javadocs verifizieren.
- Keine erfundenen API-Methoden, keine ungeprüften NMS-/Reflection-Hacks.
- Nach jeder abgeschlossenen Implementation Tests ausführen.
- Tests müssen echte Assertions enthalten.
- Vor jedem Commit muss der lokale Pre-Commit-Hook erfolgreich sein.
- Commits klein und nach Conventional Commits strukturieren.
- **Nicht automatisch pushen.** Pushes und Releases benötigen deine ausdrückliche Freigabe.
- Keine TODO-/Stub-Implementierung als fertig melden.

## 7. Was nicht automatisch installiert wird

Das Setup-Script installiert keine globale Java- oder Claude-Code-Installation, erstellt keine GitHub-Repositories und legt keine GitHub-Tokens an. Es fordert auch keine API-Schlüssel an. Das ist absichtlich so.

## 8. Lizenzhinweis zu heruntergeladenen Referenzen

Die PaperMC-Dokumentation wird beim Setup aus dem offiziellen `PaperMC/docs`-Repository geladen. Deren Dokumentationsinhalte stehen unter CC-BY-SA-4.0; das Repo enthält außerdem Code unter BSD-2-Clause. Die Inhalte werden nicht in dieses ZIP kopiert, sondern erst lokal beim Setup geklont. Beachte die jeweiligen Lizenzhinweise bei Weitergabe.

## Publishing to Modrinth and CurseForge

The project includes a publishing pack with platform descriptions, release metadata, asset requirements, and instructions for automated releases. See publishing/README.md.

**Current status:** the plugin is still a development scaffold. The publishing gate is disabled until gameplay features are implemented and tested on a real Paper server. Do not distribute the current SNAPSHOT build as a functional plugin.

## Complete feature checklist

The detailed implementation and acceptance checklist is maintained in `docs/FEATURE_CHECKLIST.md`. It covers every planned feature with stable IDs, required behavior, and testable acceptance criteria. The checklist is a specification, not proof that the features already exist. Update it alongside `docs/IMPLEMENTATION_STATUS.md`; release descriptions must include only items verified as implemented and tested.

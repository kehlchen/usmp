# Modrinth project copy

## Project title

Ultimate SMP

## Suggested slug

ultimatesmp

Confirm availability before creating the project.

## Summary

An open-source Paper plugin project for long-term SMP progression, shared community goals, and modular server features. Currently in development and not ready for production servers.

## Description – safe development-stage draft

# Ultimate SMP

Ultimate SMP is an open-source Minecraft server plugin project focused on long-term survival progression and community-driven gameplay.

**Development status: Work in progress.** The current public repository contains a minimal Paper plugin bootstrap and a development workspace. The gameplay systems described below are planned, not implemented in the current build. Do not install the current snapshot on a production server.

## Project direction

Ultimate SMP is being designed around two separate progression systems.

### Shared community Goals

Community Goals represent server-wide projects and milestones. They are intended to drive chapter progression through the Overworld, Nether, and End, while keeping an optional Quality of Life branch configurable.

The planned community system includes:
- Major, Minor, Optional, Secret, and Recurring Goals.
- Chapter gates and a shared progression state inherited by new players.
- Contributor tracking and review workflows.
- A visual Progress Tree at spawn.
- Configurable, persistent world-border expansion tied to eligible community Goal completions.

### Redesigned Minecraft advancements

The familiar Minecraft advancement experience is planned to be redesigned as a separate, personal tree. It will use criteria, parent-child relationships, hidden discoveries, and vanilla-style task, goal, and challenge frames.

Advancement completion is intended to award normal Minecraft XP points only. It will not add custom player levels, ranks, items, money, or skill-point rewards. This system is independent from community Goals.

### Planned optional modules

The wider roadmap also includes optional systems such as a museum, starter supplies, timed events, AFK and sleep management, persistent death recovery, consent-based PvP, statistics, and quality-of-life utilities.

These are roadmap items. A feature must not be considered available unless it is implemented, tested, and listed in the changelog for the exact release being downloaded.

## Compatibility

The project is being developed against the Paper API with Java 25. The repository currently configures Paper API 26.4.1.build.+, but that dependency coordinate does not by itself establish the Minecraft versions supported by a release.

The supported Minecraft version list will be populated only after a real integration test on the matching Paper server version. Other server implementations are not claimed as supported until tested.

## Installation

There is no production-ready release at this stage. Do not install the current development snapshot on a live server.

When a tested release is available:
1. Download the matching server-plugin JAR.
2. Place it in the server's plugins directory.
3. Restart the Paper server.
4. Read the release notes and configuration guide before enabling optional modules.

## Source and license

Source code: https://github.com/kehlchen/usmp

License: GNU Affero General Public License v3.0 (AGPL-3.0-only).

---

## Future release description – use only after implementation

The following copy is a launch template, not a statement about the current build. Before using it, remove every feature that is not included and tested in that exact release.

# Ultimate SMP

Build a survival world that grows with its community.

Ultimate SMP is a modular Paper plugin for servers that want more than a standard survival loop. It gives players shared projects to complete, chapters to unlock, and a persistent world that reflects the community's progress.

## Shared progression

Organize community progress into structured Goals and chapters. Work together across the Overworld, Nether, and End, with an optional Quality of Life progression branch. Major milestones can unlock new stages, while optional and secret content gives players more to discover.

## A world shaped by its players

Track contributions to community projects, record important milestones, and let the Progress Tree and configured world border reflect completed Goals.

## A separate advancement experience

Redesign the familiar Minecraft advancement tree with personal criteria, discoveries, and vanilla-style progression. Completing an advancement awards normal Minecraft XP points only — no custom levels or unrelated reward systems.

## Modular by design

Enable only the systems your server needs. Optional modules can cover collections, community events, player activity, recovery, PvP consent, statistics, and server utilities.

## Compatibility and setup

Requires a compatible Paper server and the Java version listed for the selected release. Check the version file and changelog for the exact supported Minecraft version and included modules.

Source code and issue tracking: https://github.com/kehlchen/usmp

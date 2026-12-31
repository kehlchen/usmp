# CurseForge project copy

## Project name

Ultimate SMP

## Suggested slug

ultimatesmp

Confirm availability in the CurseForge Author Dashboard.

## Summary

An open-source Paper plugin project for long-term SMP progression and shared community goals. Currently in development; not ready for production servers.

## Description – safe development-stage draft

# Ultimate SMP

Ultimate SMP is an open-source Minecraft server plugin project focused on long-term survival progression and community-driven gameplay.

**Development status: Work in progress.** The current public repository contains a minimal Paper plugin bootstrap and a development workspace. The gameplay systems described below are planned, not implemented in the current build. Do not install the current snapshot on a production server.

## Project direction

Ultimate SMP is designed around two separate systems:

### Shared community Goals

Community Goals are server-wide projects and milestones. They are intended to control shared chapter progression across the Overworld, Nether, and End, with an optional Quality of Life branch.

The planned system includes Major, Minor, Optional, Secret, and Recurring Goals, contribution tracking, review workflows, a visual Progress Tree, and configurable world-border expansion linked to eligible community Goal completions.

### Redesigned Minecraft advancements

The vanilla Minecraft advancement experience is planned to be redesigned separately as a personal advancement tree. It will use criteria, parent-child relationships, hidden discoveries, and vanilla-style task, goal, and challenge frames.

Advancement completion is intended to award normal Minecraft XP points only. There will be no custom player-level system or advancement rewards such as items, money, ranks, or skill points. Minecraft advancements do not replace or complete community Goals.

### Planned optional systems

The wider roadmap includes optional modules for a museum, starter supplies, timed events, AFK and sleep management, persistent death recovery, consent-based PvP, statistics, and quality-of-life utilities.

These features are not included in the current scaffold. Only features implemented, tested, and listed in the changelog for a specific release should be treated as available.

## Compatibility

Ultimate SMP is being developed for Paper and Java 25. The current build configuration references Paper API 26.4.1.build.+; the exact Minecraft game version supported by a release will be listed only after testing on a matching Paper server.

Purpur, Spigot, Folia, and other forks are not claimed as supported unless they are explicitly tested.

## Installation

There is no production-ready release at this stage. Do not install the current development snapshot on a live server.

For a future tested release:
1. Download the plugin JAR that matches your Minecraft server version.
2. Place it into the server's plugins directory.
3. Restart the server.
4. Review the release notes and configuration documentation.

## Source and license

Source code: https://github.com/kehlchen/usmp

License: GNU Affero General Public License v3.0 (AGPL-3.0-only).

---

## Future release description – use only after implementation

This is a launch template only. Remove any system that is not implemented and tested in the exact file being published.

# Ultimate SMP

Give your survival server a reason to keep progressing together.

Ultimate SMP is a modular Paper plugin focused on long-term community progression. Players work together on shared Goals, unlock new chapters, contribute to server-wide projects, and shape the world as their community advances.

## Community Goals and chapters

Build a shared progression path through the Overworld, Nether, and End. Configure major milestones, optional challenges, secret discoveries, and recurring projects. New players inherit the community's current chapter progress.

## Persistent community progress

Track who contributed to each project, review manual submissions, and connect eligible Goal completions to a visual Progress Tree and configurable world-border growth.

## Redesigned vanilla advancements

Give players a separate personal advancement tree using familiar Minecraft criteria and presentation. Completion awards vanilla XP points only. The advancement system remains separate from community Goals and does not add custom levels.

## Modular server features

Use only the optional modules your server needs. Depending on the release, these may include collections, events, AFK and sleep management, death recovery, PvP consent, statistics, and utilities.

## Requirements

Requires a compatible Paper server and the Java runtime specified by the selected release. Check the file's supported Minecraft version and changelog before installing.

Source code and issue tracking: https://github.com/kehlchen/usmp

# Module Catalog

| Module | Required? | Main responsibility | Dependencies |
|---|---:|---|---|
| Core | Yes | lifecycle, services, events, config, commands | none |
| Persistence | Yes for durable features | repositories, migrations, transactions | Core |
| Setup | Recommended | GUI/console setup | Core |
| Goals / Progression | Optional product pillar | community Goals, chapters, goal graph, state machine | Core, Persistence |
| Goal Review | Optional submodule | manual Goal submissions, publication, and review decisions | Goals / Progression |
| Goal Contributions | Optional submodule | contributor attribution for community Goals | Goals / Progression |
| Minecraft Advancements | Optional | redesigned vanilla-style per-player advancement tree and XP-point rewards | Core, Persistence |
| Unlock Engine | Optional | item/mechanic/dimension/QOL unlock adapters | Core; Advancements integration optional |
| World Border | Optional | per-world expansion | Core; Advancements integration optional |
| Progress Tree | Optional | blueprint-based spawn monument | Core; Advancements integration optional |
| Museum | Optional | donations, registrations, tracker | Core, Persistence |
| Starter Support | Optional | recurring donated starter packages | Core, Persistence |
| Events | Optional | timed/region-bound events | Core, Persistence |
| Dragon Challenge | Optional | configurable Ender Dragon encounter | Core, optional Advancements integration |
| Player Activity | Optional | AFK and active-player service | Core |
| Sleep | Optional | active-player sleep quota | Core, Player Activity |
| Death Protection | Optional | persistent protected death caches | Core, Persistence |
| World Rules | Optional | mob griefing and explosion behavior | Core |
| CoreProtect Integration | Optional | hook into installed CoreProtect | Core, optional CoreProtect API |
| Consent PvP | Optional | mutual PvP consent | Core, Player Activity optional |
| Messaging | Baseline | `/msg`, `/r`, `/reply` | Core |
| Notebook | Baseline | persistent private notebook | Core, Persistence |
| Essentials | Optional submodules | homes, tpa, warps, rtp, utility commands | Core |
| Statistics | Optional | lifetime/seasonal metrics and leaderboards | Core, Persistence |
| Economy | Optional | currency and ledger | Core, Persistence |
| Trade | Optional | player-to-player atomic trade | Core, Persistence; Economy optional |
| Teams | Optional | social grouping | Core, Persistence |
| Cosmetics | Optional | cosmetic-only progression | Core |
| Web API | Optional | read-only public / authenticated admin API | Core, Persistence |
| Web Dashboard | Optional | browser UI | Web API |
| NoAdmin / Audit | Recommended | administrative integrity and audit | Core, Persistence |
| Backup | Recommended | database/config backup and restore | Core, Persistence |

Modules may be packaged in the same JAR. Runtime independence is about lifecycle, API boundaries, configuration, and data ownership, not necessarily separate plugin JARs.

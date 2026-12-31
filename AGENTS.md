# Repository-wide Agent Rules

## Product rules

- The server-wide progression is shared. A new player inherits already unlocked chapters and does not replay completed community requirements.
- Read docs/ADVANCEMENT_SYSTEM.md and ADR 0005 before changing Minecraft advancement behavior.
- Vanilla advancement replacement must use the versioned, plugin-managed datapack strategy. Do not attempt to remove built-in vanilla definitions through advancement iterator mutation, deprecated UnsafeValues removal methods, NMS, reflection, or packet interception.
- Preserve vanilla recipe unlocks and unrelated third-party namespaces; verify install, disable, rollback, and client-visible behavior on the target server.
- Minecraft advancements are vanilla-style personal milestones, completely redesigned for Ultimate SMP; they are not community Goals.
- Minecraft advancement progress is per player UUID. There is no global SERVER advancement scope in this system.
- Minecraft advancement completion grants vanilla XP points only, once per player per advancement.
- Do not add item, money, permission, rank, skill-point, custom-level, or other advancement rewards.
- Vanilla XP points naturally contribute to the vanilla XP bar; do not build a separate level system.
- The default vanilla advancement content must be replaced in the player-facing experience without breaking vanilla gameplay or unrelated third-party advancements.
- Advancement criteria are event-driven and definitions are validated before activation; never execute arbitrary code from configuration.
- Hidden advancements must not leak through GUI, chat, tab completion, logs visible to players, errors, or public API.
- Community Goals and chapter progression are separate systems. Goals may unlock chapters, affect the Progress Tree/world border, and track contributors; Minecraft advancements do not do these things by default.
- An advancement completion does not complete a Goal, and a Goal completion does not complete an advancement, unless a specific explicit integration is configured.
- World-border expansion is monotonic. Normal advancement completion cannot shrink a border.
- Physical Museum donations transfer the item; registration-only entries must never remove the player's item.
- Death Protection is not Keep Inventory and must not add an automatic /back teleport. The player must return to the recovery location.
- PvP damage between players is allowed only when both players have PvP enabled; state changes must not be exploitable during combat.
- AFK state is centralized and reused by sleep, active-player scaling, and optional statistics.
- /msg, /r, /reply, and the personal notebook are baseline QoL. Ignore is optional.
- Kits are optional and disabled by default.

## Engineering rules

- Prefer composition and explicit interfaces over global static managers.
- Runtime module lifecycle must clean up listeners, tasks, commands, services, GUI sessions, and resources.
- Module dependencies must be declared and validated before enable/disable.
- A module being disabled must not delete its persisted data.
- Use stable IDs for Advancements, Chapters, Unlocks, Events, Museum entries, and module identifiers.
- Persist event/advancement transitions transactionally or with an equivalent idempotent design.
- Make event handlers idempotent where duplicate event delivery/recovery is possible.
- Use UTC instants for stored event timestamps; convert to configured server timezone for display.
- Keep config parsing/validation separate from runtime state.
- Validate configuration at startup and report actionable errors.
- Never swallow exceptions silently.
- Avoid static mutable state and hidden cross-module dependencies.
- No blocking I/O on the server thread.
- No unbounded scheduler loops or world scans.
- Use Adventure components for messages; respect MiniMessage parsing/sanitization.
- Use NamespacedKey/PersistentDataContainer for plugin-owned item identity where appropriate.
- Never rely on display name or lore alone as an identity/security check for custom items.
- Do not use item-stack equality as the sole proof of a Museum or Economy transaction.
- Treat player input, config files, web API requests, and persisted records as untrusted.

## Testing rules

- Every bug fix gets a regression test where practical.
- Test business logic without a server using unit tests.
- Test Bukkit/Paper events, inventory behavior, entity behavior, chunk unloads, death drops, and scheduler behavior on a real Paper integration server.
- Do not assume MockBukkit supports the configured Paper version; verify before adoption.
- Tests must use isolated temporary databases and worlds.
- No live production database or world may be used in tests.
- Assert both successful outcomes and failure/rollback paths.

## Documentation rules

- Update docs/IMPLEMENTATION_STATUS.md after each feature task.
- Record significant architectural choices in docs/decisions/ as ADRs.
- Document new config options and defaults.
- Add migration notes for persisted schema changes.
- Do not copy PaperMC documentation into project-owned prose without attribution and license review.

## External dependency safety

- Treat downloaded plugin JARs as executable code and never install them silently or hot-load them.
- Prefer pinned, owner-approved Modrinth versions; verify compatibility, project type, license metadata and SHA-512.
- Datapacks are world-scoped. World-generation datapacks must be installed before world creation/chunk generation whenever possible.
- Terralith is optional, never required, and must never be auto-downloaded or auto-installed. Installation always requires explicit administrator selection and confirmation.
- Terralith is a Paper datapack and has an explicit non-removal warning for generated worlds. Preserve this warning in every UI/command flow.
- External artifact installation policy defaults to manual. Metadata checks may run, but downloads/staging/installs/updates require explicit administrator action and confirmation.
- Apply bounded downloads, HTTPS/redirect validation, SSRF protection, archive traversal/decompression-bomb defenses, atomic writes, backups and audit logs.

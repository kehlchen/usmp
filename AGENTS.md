# Repository-wide Agent Rules

## Product rules

- The server-wide progression is shared. A new player inherits already unlocked chapters and does not replay completed community requirements.
- Read docs/ADVANCEMENT_SYSTEM.md before changing advancement, chapter, contribution, achievement, or reward behavior.
- PLAYER advancements are per UUID. SERVER advancements have one global progress record.
- Server completion, contributor attribution, personal achievements, and reward grants are distinct concepts.
- Only SERVER advancements may be referenced by chapter requirements.
- Chapter completion requires every required advancement and every configured N-of-M quota group to complete.
- Personal advancements never block a shared chapter.
- Advancement scope, kind, visibility, repeat policy, and chapter role are independent properties.
- Criteria use registered typed triggers and validated predicates; never evaluate arbitrary code from configuration.
- Hidden advancements must not leak through GUI, chat, tab completion, logs, errors, or public API.
- Automatic server advancements grant contributor achievements only to qualifying players, not every online player.
- Manual submissions require approval by a permission holder; submitters must not approve their own submission by default.
- Admin-created/edited advancement definitions require validation and publication approval before affecting live progression unless explicitly configured otherwise.
- Repeatable/event instances have unique immutable IDs and retain previous history.
- Completion and reward grants must be idempotent and transactional/recoverable.
- A completed server advancement does not grant late joiners retroactive contributor credit.
- A completion may trigger configured unlocks, tree visuals, history, rewards, and world-border expansion.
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
- Terralith is a Paper datapack and has an explicit non-removal warning for generated worlds. Preserve this warning in every UI/command flow.
- Apply bounded downloads, HTTPS/redirect validation, SSRF protection, archive traversal/decompression-bomb defenses, atomic writes, backups and audit logs.

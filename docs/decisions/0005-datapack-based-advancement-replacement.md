# ADR 0005 – Datapack-based vanilla advancement replacement

- Status: Accepted implementation direction; runtime compatibility proof pending
- Date: 2026-12-31

## Context

Ultimate SMP must replace the player-facing vanilla advancement content while preserving vanilla gameplay and unrelated third-party advancements.

Paper's public API does not expose a supported way to remove built-in vanilla advancement definitions through the server advancement iterator. The Paper Server Javadocs state that advancements cannot be removed from the iterator. The deprecated UnsafeValues.removeAdvancement method is not a general vanilla-namespace removal API; it only removes advancements previously loaded through UnsafeValues.loadAdvancement(s).

References:
- https://jd.papermc.io/paper/26.4.1/org/bukkit/Server.html
- https://jd.papermc.io/paper/26.4.1/org/bukkit/UnsafeValues.html

## Decision

Use a versioned, plugin-managed Minecraft datapack for the intended vanilla advancement namespace overrides and Ultimate SMP advancement definitions.

- Do not use NMS, reflection, packet interception, iterator mutation, or deprecated UnsafeValues removal methods to remove vanilla advancements.
- Keep Ultimate SMP definitions in an Ultimate SMP-owned namespace.
- Override only the intended minecraft advancement definitions. Preserve unrelated third-party namespaces.
- Preserve vanilla recipe-unlock behavior. Recipe advancements may need to remain hidden/non-player-facing or be replaced by an equivalent tested unlock mechanism; the implementation must prove recipes still unlock normally.
- Store a manifest of every datapack file Ultimate SMP owns, including version and hash. Never overwrite or delete files owned by another datapack/plugin.
- Validate the complete candidate datapack before activation. Back up the current managed pack before updates and retain rollback information.
- When the advancement module is disabled, remove only the Ultimate SMP-owned override and restore vanilla advancement behavior.
- Use the normal server datapack lifecycle. A live data reload may be used only after it is proven on the exact target Paper version; otherwise require a restart and report the pending state.
- Treat datapack format changes as versioned migrations and test them against the exact target Minecraft version.

## Consequences

- Full vanilla replacement is not complete until a real Paper server and real Minecraft client verify the screen, triggers, recipe unlocks, third-party compatibility, restart/reload, disable, and rollback paths.
- The implementation remains within normal Minecraft datapack content and supported Paper APIs; no NMS/reflection shortcut is permitted.
- Datapack installation and ownership become part of backup, migration, diagnostics, and release acceptance.
- The advancement module is optional but enabled by default. Disabling it must restore vanilla behavior rather than leave a partially replaced tree.

## Open verification work

- Confirm the exact datapack directory/schema and pack format for Minecraft 26.4.1.
- Verify whether Paper's supported reload API can safely activate/deactivate the managed pack at runtime.
- Verify that recipe unlock advancements can be preserved without displaying duplicate player-facing tabs.
- Verify third-party datapacks that add to or override the minecraft namespace and define the conflict policy.

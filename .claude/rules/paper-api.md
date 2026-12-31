# Paper API Rules

- Verify API symbols and behavior against the configured version's Javadocs.
- Do not assume Bukkit examples are compatible with modern Paper.
- Avoid NMS, CraftBukkit internals, reflection, and version hacks.
- Normal datapack files may be managed as versioned data resources; follow ADR 0005 for vanilla advancement replacement. Do not mutate Paper's advancement iterator or use deprecated UnsafeValues removal methods.
- Treat Bukkit/Paper world, entity, player, inventory, and chunk state as main-thread-affine unless explicitly documented otherwise.
- Unregister listeners and cancel owned tasks when a module disables.

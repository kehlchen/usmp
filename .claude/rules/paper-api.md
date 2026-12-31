# Paper API Rules

- Verify API symbols and behavior against the configured version's Javadocs.
- Do not assume Bukkit examples are compatible with modern Paper.
- Avoid NMS, CraftBukkit internals, reflection, and version hacks.
- Treat Bukkit/Paper world, entity, player, inventory, and chunk state as main-thread-affine unless explicitly documented otherwise.
- Unregister listeners and cancel owned tasks when a module disables.

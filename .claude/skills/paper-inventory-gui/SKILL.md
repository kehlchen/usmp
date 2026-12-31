---
name: paper-inventory-gui
description: Use for Paper inventory menus, setup wizards, goal GUIs, museum trackers, and trade menus.
---


# Inventory GUI rules

- Verify the relevant Paper/Bukkit API and event semantics.
- Use a custom InventoryHolder or explicit immutable session identity.
- Validate viewer UUID, inventory/session, slot, action, click type, and current state.
- Handle shift-click, number keys, offhand swap, double click, drag, collect-to-cursor, creative mode, and close/quit paths.
- Cancel unsafe transfers; do not trust titles or lore as identity.
- Revalidate permissions and state in service methods when a click occurs.
- Close sessions and unregister state on module disable/player quit.
- Use Adventure components and centralized localization.
- Test with real Paper integration tests for item movement/dupe paths.

# Security and Abuse Model

## General

- Treat all player input, GUI actions, config files, web payloads, and database records as untrusted.
- Enforce authorization in services, not only command/GUI presentation.
- Use UUIDs as player identities.
- Use NamespacedKey/PersistentDataContainer for plugin-owned item identities where appropriate.
- Do not trust custom item display names/lore as authenticity proof.
- Audit privileged actions and data corrections.

## Important exploit surfaces

- Inventory GUI shift-click/drag/number key/offhand paths.
- Hopper intake and automation races.
- Death cache entity removal/reconciliation.
- Simultaneous trade confirmations and inventory changes.
- Duplicate event callbacks or restart replay.
- Goal approval/self-approval and fabricated contributors.
- PvP projectile ownership and indirect damage.
- Web admin API auth, CSRF, rate limits, input validation, replay protection.
- Economy double-spend and rounding/precision.
- Notebook item copying and unauthorized editing.

## Admin integrity

- NoAdmin/Audit records admin-mode activation, gamemode changes, teleports, item grants, inventory inspection/modification, world edits, and configured bypass operations.
- Never claim total prevention of admin abuse. Provide transparent logs and clear controls.
- Use a separate permission for bypass, default deny.
- Do not silently exclude admin actions from audit logs.

## Web

- Public endpoint is read-only by default.
- Admin endpoint requires authenticated sessions/API tokens with least privilege.
- Do not expose hidden Secret Goal IDs/details before discovery.
- Rate-limit write endpoints.
- Log administrative changes with actor and request ID.
- Never expose local filesystem paths, secrets, database URLs, or stack traces to public clients.

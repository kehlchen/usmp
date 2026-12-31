---
name: performance-and-threading
description: Use for performance reviews, scheduler work, async persistence, scans, or large player/data sets.
---


# Performance and threading rules

- No blocking I/O on the main thread.
- Capture immutable snapshots on the main thread before async work.
- Do not access Bukkit/Paper players, worlds, entities, inventories, or chunks async unless explicitly documented safe.
- Use bounded executors and bounded queues.
- Prefer event-driven counters to scans.
- Do not add repeating per-tick tasks without a measured requirement.
- Avoid loading all player/goal records into memory without limits.
- Add metrics or debug timings for expensive operations.
- Test with realistic data and multiple concurrent participants.

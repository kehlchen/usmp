# ADR 0008 – Asynchronous Persistence Startup and Bounded Shutdown Drain

- Status: Proposed
- Date: 2027-01-01
- Context: Module lifecycle callbacks are synchronous, connecting and migrating must not block the
  server thread, and modules must not become active before the database is ready. Paper closes a
  plugin's class loader directly after `onDisable`, and the dedicated server exits the JVM at the
  end of a stop, so database work still running then cannot be relied on to finish.
- Decision:
  - `PersistenceModule.prepare()` starts the database in the background. `onEnable` only succeeds
    for a ready database. `CoreBootstrap` registers it and its dependents on the server thread
    afterwards. `ModuleManager` is unchanged.
  - `onDisable` waits at most `storage.shutdown.drain-timeout-seconds` (default 10, 0 disables) for
    accepted database work, including a migration statement still running.
- Consequences: a slow database can delay shutdown by up to the timeout. Without the wait, queued
  writes could silently be lost.
- Alternatives considered: not waiting (data loss); a JVM shutdown hook (does not help a plugin
  disable while the server keeps running, and classes can no longer be loaded); making the module
  lifecycle asynchronous (large change to tested concurrency code).

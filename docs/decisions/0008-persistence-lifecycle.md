# ADR 0008 – Asynchronous Persistence Startup and Nonblocking Shutdown

- Status: Accepted
- Date: 2027-01-02
- Context: Module lifecycle callbacks are synchronous, connecting and migrating must not block the
  server thread, and modules must not become active before the database is ready. Paper closes a
  plugin's class loader directly after `onDisable`, and the dedicated server exits the JVM at the
  end of a stop, so database work still running then cannot be relied on to finish.
- Decision:
  - `PersistenceModule.prepare()` starts the database in the background. `onEnable` only succeeds
    for a ready database. `CoreBootstrap` registers it and its dependents on the server thread
    afterwards. `ModuleManager` is unchanged.
  - `onDisable` rejects new database operations immediately and starts a dedicated daemon shutdown
    thread. That thread drains accepted work for at most `storage.shutdown.drain-timeout-seconds`
    (default 10, 0 disables), then rejects queued work and interrupts active work.
  - JDBC calls may ignore interruption. The shutdown thread therefore waits for worker termination
    before closing pooled connections; this wait never happens on the server thread.
- Consequences: plugin disable is nonblocking. If a JDBC call does not respond to interruption,
  daemon cleanup and its connection remain alive until that call returns. Work exceeding the drain
  deadline may fail; already-running writes can still finish after plugin disable.
- Alternatives considered: blocking the server thread (violates the server-thread I/O rule);
  immediately closing connections after interruption (can race active JDBC calls); a JVM shutdown
  hook (does not help a plugin disable while the server keeps running, and classes can no longer be
  loaded); making the module lifecycle asynchronous (large change to tested concurrency code).

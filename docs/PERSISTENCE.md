# Persistence

Infrastructure for CORE-05. It contains no gameplay tables and no backup/restore yet.

## Architecture

Package `dev.kehlchen.ultimatesmp.persistence`:

| Part | Responsibility |
|---|---|
| `api` | `Database`, `Transaction`, exceptions. The only types domain code needs. |
| `repository` | `SqlRepository`, the base for SQL implementations of domain repository interfaces. |
| `transaction` | One connection per unit of work: begin, commit or rollback, cleanup. |
| `connection` | Configuration, SQL dialect, SQLite and MySQL/MariaDB providers, connection cache. |
| `migration` | Versioned schema changes and history validation. |
| `async` | Fixed worker threads with a bounded queue. |
| `PersistenceModule` | Puts the database under the existing `ModuleManager`. |

## Configuration

`plugins/UltimateSMP/config.yml`; every key is commented in
[`config.yml`](../src/main/resources/config.yml). The file is read strictly: invalid YAML, an
invalid value or an unknown key under `storage` disables the plugin. Restart after changes.

## Backends

- **SQLite (default).** One file inside the plugin folder. Foreign keys on, WAL journal,
  `synchronous=FULL`, write transactions start with `BEGIN IMMEDIATE`. A file that is not SQLite,
  a path leaving the folder, or a database deleted while running is an error; nothing is replaced.
- **MySQL / MariaDB.** An administrator creates the database and a user with rights on it
  (`CREATE, ALTER, INDEX, REFERENCES, SELECT, INSERT, UPDATE, DELETE, DROP`). There is no fallback
  to SQLite. Connections are validated before reuse and reopened after an outage.
  `ssl-mode` defaults to `disable`; use `verify-full` for a remote database.

### Drivers and pooling

- `org.xerial:sqlite-jdbc` 3.49.1.0 and `org.mariadb.jdbc:mariadb-java-client` 3.5.11 are copied
  into the plugin JAR (see `META-INF/THIRD_PARTY_NOTICES.txt`).
- Paper ships sqlite-jdbc itself and its class loader asks the server first, so **on a server
  Paper's copy is used**. Keep `sqliteJdbcVersion` equal to Paper's.
- No pooling library: only the fixed database workers use connections, so the number of
  connections is already bounded. A small cache handles reuse, expiry and reconnects.

## Using it from a module

Declare `ModuleDependency.required(PersistenceModule.ID)`, add the module to the dependent list in
`UltimateSMPPlugin`, and take `Database` from the service registry.

```java
// Domain side: no SQL types.
interface Wallets {
    long balance(Transaction tx, UUID player);
}

// Infrastructure side.
final class SqlWallets extends SqlRepository implements Wallets {
    @Override
    public long balance(Transaction tx, UUID player) {
        return queryOne(tx, row -> row.getLong(1),
                "SELECT balance FROM wallets WHERE player = ?" + dialect(tx).forUpdate(), player)
                .orElse(0L);
    }
}
```

## Transactions

- `transaction(work)` commits when `work` returns and rolls back on any exception or error.
- `read(work)` is read-only; the database rejects writes.
- Nested calls are rejected. Pass the same `Transaction` to every repository that must be atomic.
- The handle is valid only on its thread while the work runs.
- Nothing is retried automatically. `PersistenceException.kind()` distinguishes
  `CONSTRAINT_VIOLATION` and `TRANSIENT`. After a transient repository error the transaction is
  rollback-only, because MySQL may already have discarded it.
- `TransactionOutcomeUnknownException`: the connection broke during COMMIT. Check by idempotency
  key before repeating.
- Economy transfers, goal completion, achievements and donations need a unique constraint on a
  request or completion key, and `forUpdate()` for read-modify-write.
- Upsert syntax differs between the backends; branch on `dialect(tx)`.

## Migrations

Add a `Migration(version, description, sqliteStatements, mysqlStatements)` to `CoreMigrations`
with the next number. One statement per list entry.

- Never edit or renumber a released migration: its checksum is stored.
- Duplicate versions, unknown applied versions (downgrade), out-of-order versions and checksum
  differences stop startup without changing anything.
- SQLite: each migration is atomic. Rebuilding a referenced table needs `foreign_keys` off, which
  the runner does not support yet.
- MySQL/MariaDB: DDL commits implicitly and **cannot be rolled back**. A failed migration leaves a
  history row with `success = 0` that blocks startup until repaired. Prefer one DDL statement per
  migration, `ENGINE=InnoDB`, and table-level `FOREIGN KEY` (MySQL ignores inline `REFERENCES`).
- An advisory lock keeps two servers from migrating one MySQL database at the same time.

## Async execution

- A full queue fails the future with `DatabaseRejectedException`; SQL never runs on the caller.
- Never `join()`/`get()` on the server thread. Work callbacks and plain continuations run on
  database threads: no Bukkit access, and no blocking on another database future.

## Startup and shutdown

1. `onEnable` reads the configuration, starts core modules and starts the database in the
   background. It does not wait.
2. When connecting and migrating succeed, the persistence module and its dependents are enabled on
   the server thread. On failure the plugin disables itself. Modules that need persistence are
   therefore never active before it; players may join a moment earlier.
3. On disable, new operations are rejected immediately. A dedicated daemon shutdown thread drains
   accepted work for up to `shutdown.drain-timeout-seconds`, then rejects queued work and interrupts
   active work. The server thread never waits. Connections are closed only after all worker threads
   have actually exited, because JDBC drivers may ignore interruption; a stuck driver can therefore
   leave a daemon cleanup thread and its connection alive until the call returns.

## Failure recovery

| Symptom | Action |
|---|---|
| Configuration error | Fix the named key or YAML position, restart. |
| Cannot connect | Check host, port, user, password, TLS; restart. |
| Not a SQLite database | The file was left untouched; restore or move it. |
| Partially applied migration (MySQL) | Check the schema, then follow the logged instruction. |
| Newer database than plugin | Install the newer plugin version. |

## Known limitations

- **No backup or restore** (still open for CORE-05). Back up before plugin upgrades: for SQLite
  stop the server and copy the database with its `-wal` and `-shm` files if present.
- No live configuration reload.
- If the drain timeout expires, queued work is rejected and interrupted work may fail; writes already
  in progress may still complete after plugin disable.
- `socket-timeout-ms` also limits each migration statement.
- A plain Java 25 process prints a native-access warning when SQLite loads.

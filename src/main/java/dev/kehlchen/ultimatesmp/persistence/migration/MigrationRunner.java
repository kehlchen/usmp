package dev.kehlchen.ultimatesmp.persistence.migration;

import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Validates the history, then applies pending migrations in version order.
 *
 * <p>SQLite DDL is transactional: a failed migration leaves no trace. MySQL/MariaDB commit DDL
 * implicitly and cannot undo it, so a marker row with success = 0 is written first; while such a
 * row exists, startup is refused until an administrator has checked the schema. Never drops or
 * overwrites data on its own.
 */
public final class MigrationRunner {
    /** Serializes same-JVM SQLite migration attempts before they contend for SQLite's file lock. */
    private static final ConcurrentHashMap<String, ReentrantLock> SQLITE_MIGRATION_LOCKS =
            new ConcurrentHashMap<>();

    private record Applied(String checksum, boolean success) {
    }

    private final List<Migration> migrations;
    private final SqlDialect dialect;
    private final Duration lockTimeout;
    private final Clock clock;
    private final Logger logger;

    /** @throws MigrationException on duplicate versions or a missing version 1 */
    public MigrationRunner(
            List<Migration> migrations, SqlDialect dialect, Duration lockTimeout, Clock clock, Logger logger) {
        List<Migration> sorted = new ArrayList<>(migrations);
        sorted.sort(Comparator.comparingInt(Migration::version));
        for (int i = 1; i < sorted.size(); i++) {
            if (sorted.get(i - 1).version() == sorted.get(i).version()) {
                throw new MigrationException("Duplicate migration version " + sorted.get(i).version());
            }
        }
        if (sorted.isEmpty() || sorted.getFirst().version() != 1) {
            throw new MigrationException("Migration 1 (schema history) is required");
        }
        this.migrations = List.copyOf(sorted);
        this.dialect = Objects.requireNonNull(dialect, "dialect");
        this.lockTimeout = Objects.requireNonNull(lockTimeout, "lockTimeout");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Brings the schema up to date on an auto-commit connection.
     *
     * @param abort checked before each migration, so shutdown starts no further step
     * @return the versions applied by this call
     */
    public List<Integer> migrate(Connection connection, BooleanSupplier abort) {
        ReentrantLock sqliteLock = null;
        try {
            if (dialect == SqlDialect.SQLITE) {
                sqliteLock = SQLITE_MIGRATION_LOCKS.computeIfAbsent(
                        connection.getMetaData().getURL(), ignored -> new ReentrantLock());
                sqliteLock.lockInterruptibly();
            }
            lock(connection);
            try {
                Map<Integer, Applied> applied = historyExists(connection) ? history(connection) : Map.of();
                List<Integer> done = new ArrayList<>();
                for (Migration migration : validate(applied)) {
                    if (abort.getAsBoolean()) {
                        throw new MigrationException(
                                "Migration stopped by shutdown before version " + migration.version());
                    }
                    apply(connection, migration);
                    done.add(migration.version());
                    logger.info("Applied database migration " + migration.version() + " ("
                            + migration.description() + ")");
                }
                return done;
            } finally {
                unlock(connection);
            }
        } catch (SQLException ex) {
            throw new MigrationException("Database migration failed [SQLState " + ex.getSQLState()
                    + ", code " + ex.getErrorCode() + "]: " + ex.getMessage(), ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new MigrationException("Interrupted while waiting for the SQLite migration lock", ex);
        } finally {
            if (sqliteLock != null && sqliteLock.isHeldByCurrentThread()) {
                sqliteLock.unlock();
            }
        }
    }

    private List<Migration> validate(Map<Integer, Applied> applied) {
        Map<Integer, Migration> known = new LinkedHashMap<>();
        migrations.forEach(migration -> known.put(migration.version(), migration));
        int highest = 0;
        for (Map.Entry<Integer, Applied> entry : applied.entrySet()) {
            int version = entry.getKey();
            if (!entry.getValue().success()) {
                throw new MigrationException("Migration " + version + " was only partially applied. Check "
                        + "the schema (restore a backup if unsure). Then delete its row from "
                        + CoreMigrations.HISTORY_TABLE + " to run it again, or set success = 1 if the "
                        + "schema is complete.");
            }
            Migration migration = known.get(version);
            if (migration == null) {
                throw new MigrationException("The database contains migration " + version + ", which this "
                        + "plugin version does not know. Use the newer plugin; nothing was changed.");
            }
            if (!migration.checksum(dialect).equals(entry.getValue().checksum())) {
                throw new MigrationException("Checksum mismatch for applied migration " + version + " ("
                        + migration.description() + "); released migrations must not be edited.");
            }
            highest = Math.max(highest, version);
        }
        List<Migration> pending = new ArrayList<>();
        for (Migration migration : migrations) {
            if (!applied.containsKey(migration.version())) {
                if (migration.version() < highest) {
                    throw new MigrationException("Migration " + migration.version() + " is older than the "
                            + "applied version " + highest + "; out-of-order migrations are not supported.");
                }
                pending.add(migration);
            }
        }
        return pending;
    }

    private void apply(Connection connection, Migration migration) throws SQLException {
        int statementNumber = 0;
        boolean markerWritten = false;
        try {
            if (dialect == SqlDialect.SQLITE) {
                dialect.begin(connection, false);
                // Inside the write lock: another process may have applied it meanwhile.
                if (historyExists(connection) && history(connection).containsKey(migration.version())) {
                    SqlDialect.execute(connection, "COMMIT");
                    return;
                }
            } else {
                if (historyExists(connection)) {
                    insert(connection, migration, false);
                    markerWritten = true;
                }
                // Makes data-only migrations atomic; DDL still commits implicitly.
                dialect.begin(connection, false);
            }
            for (String sql : migration.statements(dialect)) {
                statementNumber++;
                SqlDialect.execute(connection, sql);
            }
            if (markerWritten) {
                markSucceeded(connection, migration);
            } else {
                insert(connection, migration, true);
            }
            SqlDialect.execute(connection, "COMMIT");
        } catch (SQLException ex) {
            try {
                SqlDialect.execute(connection, "ROLLBACK");
            } catch (SQLException rollbackFailure) {
                ex.addSuppressed(rollbackFailure);
            }
            throw new MigrationException("Migration " + migration.version() + " (" + migration.description()
                    + ") failed at statement " + statementNumber + " of "
                    + migration.statements(dialect).size() + " [SQLState " + ex.getSQLState() + ", code "
                    + ex.getErrorCode() + "]: " + ex.getMessage()
                    + (dialect == SqlDialect.SQLITE
                            ? ". It was rolled back."
                            : ". MySQL/MariaDB cannot roll back DDL; check the schema before restarting."), ex);
        }
    }

    private void insert(Connection connection, Migration migration, boolean success) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO usmp_schema_history (version, description, checksum, installed_at, success) "
                        + "VALUES (?, ?, ?, ?, ?)")) {
            statement.setInt(1, migration.version());
            statement.setString(2, migration.description());
            statement.setString(3, migration.checksum(dialect));
            statement.setLong(4, clock.instant().toEpochMilli());
            statement.setInt(5, success ? 1 : 0);
            statement.executeUpdate();
        }
    }

    private static void markSucceeded(Connection connection, Migration migration) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE usmp_schema_history SET success = 1 WHERE version = ?")) {
            statement.setInt(1, migration.version());
            statement.executeUpdate();
        }
    }

    private boolean historyExists(Connection connection) throws SQLException {
        String sql = dialect == SqlDialect.SQLITE
                ? "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?"
                : "SELECT 1 FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, CoreMigrations.HISTORY_TABLE);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private static Map<Integer, Applied> history(Connection connection) throws SQLException {
        Map<Integer, Applied> applied = new LinkedHashMap<>();
        try (Statement statement = connection.createStatement();
                ResultSet rows = statement.executeQuery(
                        "SELECT version, checksum, success FROM usmp_schema_history ORDER BY version")) {
            while (rows.next()) {
                applied.put(rows.getInt(1), new Applied(rows.getString(2), rows.getInt(3) == 1));
            }
        }
        return applied;
    }

    /** MySQL advisory lock: two servers sharing a database must not migrate at the same time. */
    private void lock(Connection connection) throws SQLException {
        if (dialect != SqlDialect.MYSQL) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT GET_LOCK(CONCAT('usmp:', MD5(DATABASE())), ?)")) {
            statement.setLong(1, lockTimeout.toSeconds());
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next() || result.getInt(1) != 1) {
                    throw new MigrationException("Another server holds the migration lock");
                }
            }
        }
    }

    private void unlock(Connection connection) {
        if (dialect != SqlDialect.MYSQL) {
            return;
        }
        try {
            SqlDialect.execute(connection, "SELECT RELEASE_LOCK(CONCAT('usmp:', MD5(DATABASE())))");
        } catch (SQLException ex) {
            // The server releases the lock when the connection closes.
            logger.log(Level.WARNING, "Could not release the migration lock", ex);
        }
    }
}

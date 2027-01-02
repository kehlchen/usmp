package dev.kehlchen.ultimatesmp.persistence.connection;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** The few places where the backends differ. */
public enum SqlDialect {
    SQLITE,
    /** MySQL and MariaDB. */
    MYSQL;

    /**
     * Starts a transaction on an auto-commit connection. SQLite writers use IMMEDIATE: a deferred
     * transaction upgrading from read to write can fail at once despite the busy timeout.
     */
    public void begin(Connection connection, boolean readOnly) throws SQLException {
        if (this == SQLITE) {
            if (readOnly) {
                execute(connection, "PRAGMA query_only = ON");
            }
            execute(connection, readOnly ? "BEGIN" : "BEGIN IMMEDIATE");
        } else {
            execute(connection, readOnly ? "START TRANSACTION READ ONLY" : "START TRANSACTION");
        }
    }

    /** Restores per-connection state after a read-only transaction. */
    public void endReadOnly(Connection connection) throws SQLException {
        if (this == SQLITE) {
            execute(connection, "PRAGMA query_only = OFF");
        }
    }

    /**
     * Suffix for a SELECT whose row will be updated in the same transaction. Without it MySQL
     * allows lost updates; SQLite already holds the single write lock.
     */
    public String forUpdate() {
        return this == MYSQL ? " FOR UPDATE" : "";
    }

    public static void execute(Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}

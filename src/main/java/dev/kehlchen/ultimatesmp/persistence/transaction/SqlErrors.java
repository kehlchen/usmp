package dev.kehlchen.ultimatesmp.persistence.transaction;

import dev.kehlchen.ultimatesmp.persistence.api.PersistenceException;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import java.sql.SQLException;

/** Maps vendor error codes to PersistenceException.Kind. */
public final class SqlErrors {
    private SqlErrors() {
    }

    public static PersistenceException wrap(SqlDialect dialect, String action, SQLException ex) {
        return new PersistenceException(
                classify(dialect, ex),
                action + " [SQLState " + ex.getSQLState() + ", code " + ex.getErrorCode() + "]: "
                        + ex.getMessage(),
                ex);
    }

    static PersistenceException.Kind classify(SqlDialect dialect, SQLException ex) {
        if (dialect == SqlDialect.SQLITE) {
            int primary = ex.getErrorCode() & 0xff;
            if (primary == 19) { // SQLITE_CONSTRAINT
                return PersistenceException.Kind.CONSTRAINT_VIOLATION;
            }
            return primary == 5 || primary == 6 // SQLITE_BUSY, SQLITE_LOCKED
                    ? PersistenceException.Kind.TRANSIENT
                    : PersistenceException.Kind.OTHER;
        }
        String state = ex.getSQLState() == null ? "" : ex.getSQLState();
        if (state.startsWith("23")) {
            return PersistenceException.Kind.CONSTRAINT_VIOLATION;
        }
        boolean retryable = state.startsWith("08") || state.equals("40001")
                || ex.getErrorCode() == 1205 || ex.getErrorCode() == 1213; // lock wait, deadlock
        return retryable ? PersistenceException.Kind.TRANSIENT : PersistenceException.Kind.OTHER;
    }
}

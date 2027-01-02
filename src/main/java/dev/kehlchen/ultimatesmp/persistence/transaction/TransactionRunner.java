package dev.kehlchen.ultimatesmp.persistence.transaction;

import dev.kehlchen.ultimatesmp.persistence.api.PersistenceException;
import dev.kehlchen.ultimatesmp.persistence.api.TransactionOutcomeUnknownException;
import dev.kehlchen.ultimatesmp.persistence.api.TransactionWork;
import dev.kehlchen.ultimatesmp.persistence.connection.ConnectionPool;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

/**
 * Runs one unit of work on its own connection: begin, work, commit or rollback, release. Failed
 * work is never retried automatically.
 */
public final class TransactionRunner {
    private final ConnectionPool pool;
    private final SqlDialect dialect;

    public TransactionRunner(ConnectionPool pool, SqlDialect dialect) {
        this.pool = Objects.requireNonNull(pool, "pool");
        this.dialect = Objects.requireNonNull(dialect, "dialect");
    }

    /** Blocking; call only on a database thread. */
    public <T> T run(boolean readOnly, TransactionWork<T> work) {
        ConnectionPool.Lease lease;
        try {
            lease = pool.borrow();
        } catch (SQLException ex) {
            throw SqlErrors.wrap(dialect, "Could not obtain a database connection", ex);
        }
        Connection connection = lease.connection();
        JdbcTransaction transaction = new JdbcTransaction(connection, dialect, readOnly);
        boolean healthy = false;
        try {
            try {
                dialect.begin(connection, readOnly);
            } catch (SQLException ex) {
                throw SqlErrors.wrap(dialect, "Could not start the transaction", ex);
            }

            T result;
            try {
                result = work.execute(transaction);
                if (transaction.isRollbackOnly()) {
                    throw new PersistenceException(PersistenceException.Kind.TRANSIENT,
                            "Rolled back: an earlier statement failed with a transient error", null);
                }
            } catch (Throwable failure) {
                transaction.finish();
                healthy = rollback(connection, failure);
                throw propagate(failure);
            }

            boolean closedCleanly = transaction.finish();
            try {
                SqlDialect.execute(connection, "COMMIT");
            } catch (SQLException ex) {
                if (dialect == SqlDialect.MYSQL && (ex.getSQLState() == null || ex.getSQLState().startsWith("08"))) {
                    throw new TransactionOutcomeUnknownException(
                            "The connection failed during COMMIT; the outcome is unknown", ex);
                }
                rollback(connection, ex);
                throw SqlErrors.wrap(dialect, "Commit failed", ex);
            }
            healthy = closedCleanly;
            return result;
        } finally {
            transaction.finish();
            if (readOnly) {
                try {
                    dialect.endReadOnly(connection);
                } catch (SQLException ex) {
                    healthy = false;
                }
            }
            pool.release(lease, healthy);
        }
    }

    private static boolean rollback(Connection connection, Throwable failure) {
        try {
            SqlDialect.execute(connection, "ROLLBACK");
            return true;
        } catch (SQLException ex) {
            // The connection is discarded, which also ends the transaction on the server.
            failure.addSuppressed(ex);
            return false;
        }
    }

    private RuntimeException propagate(Throwable failure) {
        if (failure instanceof RuntimeException runtime) {
            return runtime;
        }
        if (failure instanceof Error error) {
            throw error;
        }
        if (failure instanceof SQLException sql) {
            return SqlErrors.wrap(dialect, "Database statement failed", sql);
        }
        return new PersistenceException("Transaction work failed", failure);
    }
}

package dev.kehlchen.ultimatesmp.persistence.repository;

import dev.kehlchen.ultimatesmp.persistence.api.PersistenceException;
import dev.kehlchen.ultimatesmp.persistence.api.Transaction;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import dev.kehlchen.ultimatesmp.persistence.transaction.SqlErrors;
import dev.kehlchen.ultimatesmp.persistence.transaction.SqlTransaction;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Base class for SQL repositories. Declare a domain interface that takes Transaction, implement
 * it by extending this class, and inject the interface.
 *
 * <p>All values are bound as parameters. UUIDs are stored as 36-character text and Instants as
 * UTC epoch milliseconds on every backend.
 */
public abstract class SqlRepository {

    /** Returns the number of matched rows. */
    protected final int update(Transaction transaction, String sql, Object... parameters) {
        SqlTransaction sqlTransaction = sql(transaction);
        try (PreparedStatement statement = prepare(sqlTransaction, sql, parameters)) {
            return statement.executeUpdate();
        } catch (SQLException ex) {
            throw failed(sqlTransaction, ex);
        }
    }

    protected final <T> List<T> queryList(
            Transaction transaction, RowMapper<T> mapper, String sql, Object... parameters) {
        SqlTransaction sqlTransaction = sql(transaction);
        try (PreparedStatement statement = prepare(sqlTransaction, sql, parameters);
                ResultSet rows = statement.executeQuery()) {
            List<T> result = new ArrayList<>();
            while (rows.next()) {
                result.add(mapper.map(rows));
            }
            return List.copyOf(result);
        } catch (SQLException ex) {
            throw failed(sqlTransaction, ex);
        }
    }

    protected final <T> Optional<T> queryOne(
            Transaction transaction, RowMapper<T> mapper, String sql, Object... parameters) {
        List<T> rows = queryList(transaction, mapper, sql, parameters);
        if (rows.size() > 1) {
            throw new PersistenceException("Expected at most one row, got " + rows.size());
        }
        return rows.stream().findFirst();
    }

    protected final SqlDialect dialect(Transaction transaction) {
        return sql(transaction).dialect();
    }

    private static SqlTransaction sql(Transaction transaction) {
        if (transaction instanceof SqlTransaction sqlTransaction) {
            return sqlTransaction;
        }
        throw new IllegalArgumentException("This repository needs an SQL transaction");
    }

    private static PreparedStatement prepare(SqlTransaction transaction, String sql, Object[] parameters)
            throws SQLException {
        PreparedStatement statement = transaction.prepare(sql);
        for (int i = 0; i < parameters.length; i++) {
            Object value = parameters[i];
            if (value instanceof UUID uuid) {
                statement.setString(i + 1, uuid.toString());
            } else if (value instanceof Instant instant) {
                statement.setLong(i + 1, instant.toEpochMilli());
            } else {
                statement.setObject(i + 1, value);
            }
        }
        return statement;
    }

    private static PersistenceException failed(SqlTransaction transaction, SQLException ex) {
        PersistenceException failure = SqlErrors.wrap(transaction.dialect(), "Repository statement failed", ex);
        // MySQL rolls back the whole transaction on a deadlock: never commit the remainder.
        if (failure.kind() == PersistenceException.Kind.TRANSIENT) {
            transaction.markRollbackOnly();
        }
        return failure;
    }
}

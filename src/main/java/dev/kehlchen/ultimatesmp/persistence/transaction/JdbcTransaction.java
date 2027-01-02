package dev.kehlchen.ultimatesmp.persistence.transaction;

import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Thread-confined transaction state. */
final class JdbcTransaction implements SqlTransaction {
    private final Connection connection;
    private final SqlDialect dialect;
    private final boolean readOnly;
    private final Thread owner = Thread.currentThread();
    private final List<PreparedStatement> statements = new ArrayList<>();
    private volatile boolean open = true;
    private boolean rollbackOnly;

    JdbcTransaction(Connection connection, SqlDialect dialect, boolean readOnly) {
        this.connection = connection;
        this.dialect = dialect;
        this.readOnly = readOnly;
    }

    @Override
    public boolean isReadOnly() {
        return readOnly;
    }

    @Override
    public SqlDialect dialect() {
        return dialect;
    }

    @Override
    public PreparedStatement prepare(String sql) throws SQLException {
        requireUsable();
        PreparedStatement statement = connection.prepareStatement(sql);
        statements.add(statement);
        return statement;
    }

    @Override
    public void markRollbackOnly() {
        requireUsable();
        rollbackOnly = true;
    }

    boolean isRollbackOnly() {
        return rollbackOnly;
    }

    private void requireUsable() {
        if (!open || Thread.currentThread() != owner) {
            throw new IllegalStateException(
                    "A transaction may only be used on its own thread while its work is running");
        }
    }

    /** Invalidates the handle and closes all statements; false if one failed to close. */
    boolean finish() {
        open = false;
        boolean clean = true;
        for (PreparedStatement statement : statements) {
            try {
                statement.close();
            } catch (SQLException ex) {
                clean = false;
            }
        }
        statements.clear();
        return clean;
    }
}

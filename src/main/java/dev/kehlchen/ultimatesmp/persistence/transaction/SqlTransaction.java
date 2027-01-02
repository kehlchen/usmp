package dev.kehlchen.ultimatesmp.persistence.transaction;

import dev.kehlchen.ultimatesmp.persistence.api.Transaction;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** What SQL repositories see. No Connection is exposed, so they cannot commit, close or keep it. */
public interface SqlTransaction extends Transaction {
    SqlDialect dialect();

    /** Prepares a statement; it is closed automatically when the transaction ends. */
    PreparedStatement prepare(String sql) throws SQLException;

    /** Forces a rollback even if the work later returns normally. */
    void markRollbackOnly();
}

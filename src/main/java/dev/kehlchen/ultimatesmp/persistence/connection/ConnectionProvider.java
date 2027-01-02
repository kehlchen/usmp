package dev.kehlchen.ultimatesmp.persistence.connection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;

/** Creates and checks physical connections of one backend. Used only on database threads. */
public interface ConnectionProvider {
    SqlDialect dialect();

    /** One-time preparation before the first open(). */
    void prepare() throws SQLException;

    /** Opens a configured auto-commit connection. Error messages contain no credentials. */
    Connection open() throws SQLException;

    /** Whether a pooled connection can be reused. */
    boolean isUsable(Connection connection);

    /** Maximum age of a pooled connection; zero means unlimited. */
    default Duration maxLifetime() {
        return Duration.ZERO;
    }
}

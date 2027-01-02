package dev.kehlchen.ultimatesmp.persistence.connection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Objects;
import java.util.Properties;
import org.mariadb.jdbc.Driver;

/** MySQL and MariaDB through MariaDB Connector/J. */
public final class MariaDbConnectionProvider implements ConnectionProvider {
    private final StorageConfig.MySql config;

    public MariaDbConnectionProvider(StorageConfig.MySql config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public SqlDialect dialect() {
        return SqlDialect.MYSQL;
    }

    @Override
    public void prepare() {
        // Nothing to create: the administrator sets up the database and its user.
    }

    @Override
    public Connection open() throws SQLException {
        String host = config.host().contains(":") && !config.host().startsWith("[")
                ? "[" + config.host() + "]"
                : config.host();
        // Credentials go into properties, never into the URL.
        Properties properties = new Properties();
        properties.setProperty("user", config.username());
        properties.setProperty("password", config.password().reveal());
        properties.setProperty("sslMode", config.sslMode());
        properties.setProperty("allowPublicKeyRetrieval", Boolean.toString(config.allowPublicKeyRetrieval()));
        properties.setProperty("connectTimeout", Long.toString(config.connectTimeout().toMillis()));
        properties.setProperty("socketTimeout", Long.toString(config.socketTimeout().toMillis()));

        String target = host + ":" + config.port() + "/" + config.database();
        Connection connection = null;
        try {
            connection = new Driver().connect("jdbc:mariadb://" + target, properties);
            connection.setTransactionIsolation(switch (config.isolation()) {
                case "read-committed" -> Connection.TRANSACTION_READ_COMMITTED;
                case "serializable" -> Connection.TRANSACTION_SERIALIZABLE;
                default -> Connection.TRANSACTION_REPEATABLE_READ;
            });
            // Fail instead of silently truncating stored values.
            SqlDialect.execute(connection, "SET SESSION sql_mode = CONCAT(@@sql_mode, ',STRICT_ALL_TABLES')");
            return connection;
        } catch (SQLException ex) {
            if (connection != null) {
                connection.close();
            }
            // No cause on purpose: driver exceptions may echo connection details.
            throw new SQLException(
                    "Cannot connect to MySQL/MariaDB at " + target + " [SQLState " + ex.getSQLState()
                            + ", code " + ex.getErrorCode() + "]: " + config.password().redact(ex.getMessage()),
                    ex.getSQLState(),
                    ex.getErrorCode());
        }
    }

    @Override
    public boolean isUsable(Connection connection) {
        try {
            return connection.isValid(2);
        } catch (SQLException ex) {
            return false;
        }
    }

    @Override
    public Duration maxLifetime() {
        return config.maxConnectionLifetime();
    }
}

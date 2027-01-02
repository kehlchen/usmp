package dev.kehlchen.ultimatesmp.persistence.connection;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Objects;
import java.util.Properties;
import java.util.logging.Logger;
import org.sqlite.JDBC;

/** SQLite database inside the plugin data folder. Never deletes or replaces a file. */
public final class SqliteConnectionProvider implements ConnectionProvider {
    private static final byte[] HEADER = "SQLite format 3\0".getBytes(StandardCharsets.US_ASCII);
    /** Serializes connection initialization for the same SQLite file inside this JVM. */
    private static final ConcurrentHashMap<Path, Object> OPEN_LOCKS = new ConcurrentHashMap<>();

    private final Path dataDirectory;
    private final StorageConfig.Sqlite config;
    private final Logger logger;
    private volatile Path file;
    private volatile boolean created;

    public SqliteConnectionProvider(Path dataDirectory, StorageConfig.Sqlite config, Logger logger) {
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory").toAbsolutePath();
        this.config = Objects.requireNonNull(config, "config");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public SqlDialect dialect() {
        return SqlDialect.SQLITE;
    }

    @Override
    public void prepare() throws SQLException {
        try {
            Files.createDirectories(dataDirectory);
            Path root = dataDirectory.toRealPath();
            Path target = root.resolve(config.file().replace('\\', '/')).normalize();

            // Check symlinks BEFORE creating directories, so nothing is created outside.
            Path existing = target;
            while (!Files.exists(existing, LinkOption.NOFOLLOW_LINKS)) {
                existing = existing.getParent();
            }
            if (!target.startsWith(root) || !existing.toRealPath().startsWith(root)) {
                throw new SQLException("storage.sqlite.file leaves the plugin data folder (symbolic link?)");
            }
            if (target.toString().contains("?")) {
                throw new SQLException("The plugin data folder path must not contain '?'");
            }
            Files.createDirectories(target.getParent());

            if (Files.exists(target) && !Files.isRegularFile(target)) {
                throw new SQLException("storage.sqlite.file is not a regular file: " + target);
            }
            if (Files.exists(target) && Files.size(target) > 0) {
                requireSqliteHeader(target);
            } else {
                logger.info("Creating a new SQLite database at " + target);
            }
            this.file = target;
        } catch (IOException ex) {
            throw new SQLException("Cannot prepare the SQLite database file: " + ex, ex);
        }
    }

    private static void requireSqliteHeader(Path target) throws IOException, SQLException {
        try (InputStream in = Files.newInputStream(target)) {
            if (!Arrays.equals(in.readNBytes(HEADER.length), HEADER)) {
                throw new SQLException(target + " is not a SQLite database. It was left untouched; "
                        + "move it away or change storage.sqlite.file.");
            }
        }
    }

    @Override
    public Connection open() throws SQLException {
        Path database = Objects.requireNonNull(file, "prepare() must run first");
        if (created && !Files.exists(database)) {
            // SQLite would silently create an empty replacement.
            throw new SQLException("The SQLite database file disappeared while running: " + database);
        }
        Object openLock = OPEN_LOCKS.computeIfAbsent(database, ignored -> new Object());
        synchronized (openLock) {
            Connection connection = new JDBC().connect("jdbc:sqlite:" + database, new Properties());
            boolean configured = false;
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA busy_timeout = " + config.busyTimeout().toMillis());
                statement.execute("PRAGMA foreign_keys = ON");
                requirePragma(statement, "PRAGMA foreign_keys", "1");
                requirePragma(statement, "PRAGMA journal_mode = " + config.journalMode(), config.journalMode());
                statement.execute("PRAGMA synchronous = " + config.synchronous());
                configured = true;
                created = true;
                return connection;
            } finally {
                if (!configured) {
                    connection.close();
                }
            }
        }
    }

    private static void requirePragma(Statement statement, String sql, String expected) throws SQLException {
        try (ResultSet result = statement.executeQuery(sql)) {
            String actual = result.next() ? result.getString(1) : "<nothing>";
            if (!expected.equalsIgnoreCase(actual)) {
                throw new SQLException("SQLite refused '" + sql + "' (got " + actual + ")");
            }
        }
    }

    @Override
    public boolean isUsable(Connection connection) {
        try {
            return !connection.isClosed() && Files.exists(file);
        } catch (SQLException ex) {
            return false;
        }
    }
}

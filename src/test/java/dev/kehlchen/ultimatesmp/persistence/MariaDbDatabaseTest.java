package dev.kehlchen.ultimatesmp.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.persistence.connection.MariaDbConnectionProvider;
import dev.kehlchen.ultimatesmp.persistence.connection.Secret;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfig;
import dev.kehlchen.ultimatesmp.persistence.migration.Migration;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * The same contract against a real server. Run with {@code ./gradlew mysqlTest}; it drops its own
 * tables, so the database name must end in {@code _test}.
 */
@Tag("mysql")
class MariaDbDatabaseTest extends DatabaseContractTest {
    private static String env(String name, String fallback) {
        return System.getenv().getOrDefault("USMP_TEST_MYSQL_" + name, fallback);
    }

    private static StorageConfig.MySql settings(int port, String password) {
        String database = env("DATABASE", "ultimatesmp_test");
        if (!database.endsWith("_test")) {
            throw new IllegalStateException("Refusing to use '" + database + "': name must end in _test");
        }
        return new StorageConfig.MySql(env("HOST", "localhost"), port, database,
                env("USER", "ultimatesmp"), new Secret(password),
                env("SSL_MODE", "disable"), Boolean.parseBoolean(env("ALLOW_KEY_RETRIEVAL", "true")),
                Duration.ofSeconds(5), Duration.ofSeconds(30), "repeatable-read",
                Duration.ofMinutes(30), Duration.ofSeconds(2));
    }

    private static StorageConfig.MySql settings() {
        return settings(Integer.parseInt(env("PORT", "3306")), env("PASSWORD", ""));
    }

    private static PersistentDatabase create(StorageConfig.MySql mysql, List<Migration> migrations, int workers) {
        StorageConfig config = new StorageConfig(SqlDialect.MYSQL, null, mysql,
                new StorageConfig.Executor(workers, 200), Duration.ofSeconds(15));
        return PersistentDatabase.create(config, null, migrations, Clock.systemUTC(), LOGGER);
    }

    @Override
    PersistentDatabase create(List<Migration> migrations, int workers) {
        return create(settings(), migrations, workers);
    }

    private static Connection raw() throws SQLException {
        return new MariaDbConnectionProvider(settings()).open();
    }

    @BeforeEach
    void dropTestTables() throws SQLException {
        try (Connection connection = raw()) {
            for (String table : List.of("test_deposits", "test_accounts", "test_five", "test_extra",
                    "usmp_schema_history")) {
                SqlDialect.execute(connection, "DROP TABLE IF EXISTS " + table);
            }
        }
    }

    @Test
    void aPartiallyAppliedMigrationBlocksStartupUntilRepaired() {
        open().close();
        String create = "CREATE TABLE test_extra (id INTEGER)";
        List<Migration> broken = new ArrayList<>(Accounts.migrations());
        broken.add(new Migration(3, "broken", List.of("SELECT 1"), List.of(create, "THIS IS NOT SQL")));

        assertStartFails(broken, "cannot roll back DDL");
        assertStartFails(broken, "only partially applied");
    }

    @Test
    void waitsForAndThenGivesUpOnAHeldMigrationLock() throws SQLException {
        try (Connection other = raw()) {
            SqlDialect.execute(other, "SELECT GET_LOCK(CONCAT('usmp:', MD5(DATABASE())), 0)");
            assertStartFails(Accounts.migrations(), "migration lock");
        }
        open();
    }

    @Test
    void replacesAConnectionTheServerDropped() throws SQLException {
        PersistentDatabase database = open(Accounts.migrations(), 1);
        String id = await(database.read(tx -> accounts.single(tx, "SELECT CONNECTION_ID()")));
        try (Connection other = raw()) {
            SqlDialect.execute(other, "KILL " + Long.parseLong(id));
        }
        assertFalse(id.equals(await(database.read(tx -> accounts.single(tx, "SELECT CONNECTION_ID()")))));
    }

    @Test
    void failsWithoutFallbackAndWithoutLeakingThePassword() {
        String password = "s3cret-Pa55word";
        for (StorageConfig.MySql wrong : List.of(
                settings(Integer.parseInt(env("PORT", "3306")), password), settings(1, password))) {
            PersistentDatabase database = track(create(wrong, Accounts.migrations(), 1));
            Throwable failure = failureOf(database.start());
            for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
                assertFalse(cause.toString().contains(password), cause.toString());
            }
            assertTrue(failure.getMessage().contains("Cannot connect to MySQL/MariaDB"), failure.getMessage());
            assertFalse(database.isReady());
        }
        assertEquals("********", settings(1, password).password().toString());
        assertFalse(settings(1, password).toString().contains(password));
    }
}

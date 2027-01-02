package dev.kehlchen.ultimatesmp.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.persistence.api.DatabaseClosedException;
import dev.kehlchen.ultimatesmp.persistence.api.DatabaseRejectedException;
import dev.kehlchen.ultimatesmp.persistence.async.BoundedDatabaseExecutor;
import dev.kehlchen.ultimatesmp.persistence.connection.ConfigSource;
import dev.kehlchen.ultimatesmp.persistence.connection.ConnectionPool;
import dev.kehlchen.ultimatesmp.persistence.connection.ConnectionProvider;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfig;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfigException;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfigParser;
import dev.kehlchen.ultimatesmp.persistence.migration.CoreMigrations;
import dev.kehlchen.ultimatesmp.persistence.migration.Migration;
import dev.kehlchen.ultimatesmp.persistence.migration.MigrationException;
import dev.kehlchen.ultimatesmp.persistence.migration.MigrationRunner;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests that need no database. */
class PersistenceUnitTest {
    private static final Logger LOGGER = Logger.getLogger("persistence-unit-test");

    @Nested
    class Configuration {
        private StorageConfig parse(Map<String, Object> values) {
            ConfigSource source = new ConfigSource() {
                @Override
                public Object get(String path) {
                    return values.get(path);
                }

                @Override
                public Set<String> storageKeys() {
                    return values.keySet().stream().collect(Collectors.toSet());
                }
            };
            return StorageConfigParser.parse(source, name -> name.equals("DB_PASSWORD") ? "from-env" : null);
        }

        @Test
        void defaultsToSqlite() {
            StorageConfig config = parse(Map.of());
            assertEquals(SqlDialect.SQLITE, config.type());
            assertEquals("data/ultimatesmp.db", config.sqlite().file());
            assertEquals("WAL", config.sqlite().journalMode());
            assertEquals(new StorageConfig.Executor(4, 256), config.executor());
            assertEquals(Duration.ofSeconds(10), config.drainTimeout());
        }

        @Test
        void readsMysqlAndMariadbAliasAndEnvironmentPassword() {
            StorageConfig config = parse(Map.of("storage.type", "MariaDB",
                    "storage.mysql.password", "ignored", "storage.mysql.password-env", "DB_PASSWORD"));
            assertEquals(SqlDialect.MYSQL, config.type());
            assertEquals("from-env", config.mysql().password().reveal());
            assertFalse(config.toString().contains("from-env"));
        }

        @Test
        void rejectsInvalidValuesNamingTheKey() {
            List<Map<String, Object>> invalid = List.of(
                    Map.of("storage.type", "postgres"),
                    Map.of("storage.sqlite.file", "../outside.db"),
                    Map.of("storage.sqlite.file", "data/../../outside.db"),
                    Map.of("storage.sqlite.file", "/etc/passwd"),
                    Map.of("storage.sqlite.file", "x.db?mode=memory"),
                    Map.of("storage.sqlite.file", ":memory:"),
                    Map.of("storage.sqlite.file", "data/"),
                    Map.of("storage.sqlite.busy-timeout-ms", -1),
                    Map.of("storage.executor.worker-threads", 0),
                    Map.of("storage.executor.queue-capacity", "many"),
                    Map.of("storage.shutdown.drain-timeout-seconds", 301),
                    Map.of("storage.pasword", "typo"));
            for (Map<String, Object> values : invalid) {
                StorageConfigException error =
                        assertThrows(StorageConfigException.class, () -> parse(values), values.toString());
                assertTrue(error.getMessage().contains("storage."), error.getMessage());
            }
        }

        @Test
        void rejectsValuesThatWouldChangeTheJdbcUrl() {
            for (Map<String, Object> values : List.<Map<String, Object>>of(
                    Map.of("storage.mysql.host", "db/x?allowLocalInfile=true"),
                    Map.of("storage.mysql.database", "a?autocommit=false"),
                    Map.of("storage.mysql.port", 70000),
                    Map.of("storage.mysql.ssl-mode", "maybe"),
                    Map.of("storage.mysql.password-env", "NOT_SET"))) {
                Map<String, Object> mysql = new java.util.HashMap<>(values);
                mysql.put("storage.type", "mysql");
                assertThrows(StorageConfigException.class, () -> parse(mysql), values.toString());
            }
        }

        @Test
        void yamlErrorsKeepOnlyTheLocation() {
            String message = "while scanning\n in 'string', line 7, column 15:\n    password: @secret";
            assertEquals("line 7, column 15", StorageConfigParser.yamlErrorLocation(message));
        }
    }

    @Nested
    class Executor {
        private void block(CountDownLatch latch) throws InterruptedException {
            latch.await(10, TimeUnit.SECONDS);
        }

        private Throwable cause(CompletableFuture<?> future) {
            return assertThrows(CompletionException.class, future::join).getCause();
        }

        @Test
        void rejectsWhenSaturatedWithoutRunningOnTheCaller() {
            BoundedDatabaseExecutor executor = new BoundedDatabaseExecutor(1, 1);
            CountDownLatch release = new CountDownLatch(1);
            CompletableFuture<String> running = executor.submit(() -> {
                block(release);
                return Thread.currentThread().getName();
            });
            CompletableFuture<Integer> queued = executor.submit(() -> 2);
            List<Thread> ran = new ArrayList<>();

            CompletableFuture<Boolean> rejected = executor.submit(() -> ran.add(Thread.currentThread()));

            assertInstanceOf(DatabaseRejectedException.class, cause(rejected));
            assertTrue(ran.isEmpty());
            release.countDown();
            assertTrue(running.join().startsWith("usmp-database-"));
            assertEquals(2, queued.join());
            assertTrue(executor.shutdown(Duration.ofSeconds(5)));
            assertInstanceOf(DatabaseClosedException.class, cause(executor.submit(() -> 1)));
        }

        @Test
        void failsQueuedWorkWhenTheDrainTimesOut() {
            BoundedDatabaseExecutor executor = new BoundedDatabaseExecutor(1, 5);
            CountDownLatch never = new CountDownLatch(1);
            executor.submit(() -> {
                block(never);
                return 1;
            });
            CompletableFuture<Integer> queued = executor.submit(() -> 2);

            assertFalse(executor.shutdown(Duration.ofMillis(50)));

            assertInstanceOf(DatabaseClosedException.class, cause(queued));
        }

        @Test
        void passesExceptionsThroughAndSkipsCancelledWork() {
            BoundedDatabaseExecutor executor = new BoundedDatabaseExecutor(1, 5);
            IllegalStateException boom = new IllegalStateException("boom");
            assertSame(boom, cause(executor.submit(() -> {
                throw boom;
            })));

            CountDownLatch release = new CountDownLatch(1);
            executor.submit(() -> {
                block(release);
                return 1;
            });
            List<Integer> ran = new ArrayList<>();
            executor.submit(() -> ran.add(1)).cancel(false);
            release.countDown();
            assertTrue(executor.shutdown(Duration.ofSeconds(5)));
            assertTrue(ran.isEmpty());
        }
    }

    @Nested
    class Pool {
        private final List<Boolean> closed = new ArrayList<>();
        private boolean usable = true;
        private Instant now = Instant.EPOCH;

        private final ConnectionProvider provider = new ConnectionProvider() {
            @Override
            public SqlDialect dialect() {
                return SqlDialect.SQLITE;
            }

            @Override
            public void prepare() {
            }

            @Override
            public Connection open() {
                int index = closed.size();
                closed.add(false);
                return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
                        new Class<?>[] {Connection.class}, (proxy, method, args) -> {
                            if (method.getName().equals("close")) {
                                closed.set(index, true);
                            }
                            return null;
                        });
            }

            @Override
            public boolean isUsable(Connection connection) {
                return usable;
            }

            @Override
            public Duration maxLifetime() {
                return Duration.ofMinutes(1);
            }
        };

        private final Clock clock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now;
            }
        };

        @Test
        void reusesHealthyAndClosesBrokenExpiredAndRemainingConnections() throws Exception {
            ConnectionPool pool = new ConnectionPool(provider, clock, LOGGER);
            ConnectionPool.Lease first = pool.borrow();
            ConnectionPool.Lease second = pool.borrow();
            assertNotSame(first.connection(), second.connection());

            pool.release(first, true);
            assertSame(first.connection(), pool.borrow().connection());
            pool.release(first, false);
            assertTrue(closed.get(0));

            pool.release(second, true);
            usable = false;
            ConnectionPool.Lease third = pool.borrow();
            assertTrue(closed.get(1));

            usable = true;
            now = now.plus(Duration.ofMinutes(2));
            pool.release(third, true);
            assertTrue(closed.get(2));

            ConnectionPool.Lease leased = pool.borrow();
            pool.close();
            pool.release(leased, true);
            assertFalse(closed.contains(false));
            assertThrows(java.sql.SQLException.class, pool::borrow);
        }
    }

    @Nested
    class Migrations {
        private Migration migration(int version) {
            return new Migration(version, "m" + version, List.of("SELECT 1"), List.of("SELECT 1"));
        }

        private MigrationRunner runner(List<Migration> migrations) {
            return new MigrationRunner(
                    migrations, SqlDialect.SQLITE, Duration.ZERO, Clock.systemUTC(), LOGGER);
        }

        @Test
        void detectsDuplicatesAndAMissingFirstVersion() {
            assertThrows(MigrationException.class,
                    () -> runner(List.of(migration(1), migration(2), migration(2))));
            assertThrows(MigrationException.class, () -> runner(List.of(migration(2))));
        }

        @Test
        void checksumIgnoresLineEndings() {
            Migration unix = new Migration(2, "x", List.of("A\nB"), List.of("A"));
            Migration windows = new Migration(2, "x", List.of("A\r\nB\r\n"), List.of("A"));
            assertEquals(unix.checksum(SqlDialect.SQLITE), windows.checksum(SqlDialect.SQLITE));
        }

        /** Fails if anyone edits the released migration 1. */
        @Test
        void releasedChecksumsAreFrozen() {
            Migration first = CoreMigrations.all().getFirst();
            assertEquals("24ce2249843d5ab0ef41efdc96984209c488347b7f2430808e030fc655aae31c", first.checksum(SqlDialect.SQLITE));
            assertEquals("05257134d14e317cb5d79a9b4eb6ba4c3a6f88b1c51e4c04297fd83c406f08c1", first.checksum(SqlDialect.MYSQL));
        }
    }
}

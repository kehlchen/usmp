package dev.kehlchen.ultimatesmp.persistence;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.persistence.api.DatabaseClosedException;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfig;
import dev.kehlchen.ultimatesmp.persistence.migration.CoreMigrations;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PersistentDatabaseShutdownTest {
    private static final Logger LOGGER = Logger.getLogger("persistence-shutdown-test");

    @TempDir
    Path directory;

    @Test
    void closeReturnsImmediatelyAndDrainsAcceptedWorkInBackground() throws Exception {
        StorageConfig config = new StorageConfig(
                SqlDialect.SQLITE,
                new StorageConfig.Sqlite("data/test.db", Duration.ofSeconds(5), "WAL", "FULL"),
                null,
                new StorageConfig.Executor(1, 4),
                Duration.ofSeconds(5));
        PersistentDatabase database = PersistentDatabase.create(
                config, directory, CoreMigrations.all(), Clock.systemUTC(), LOGGER);
        database.start().get(10, TimeUnit.SECONDS);

        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        var accepted = database.read(transaction -> {
            started.countDown();
            release.await();
            return null;
        });
        assertTrue(started.await(5, TimeUnit.SECONDS));

        long beforeClose = System.nanoTime();
        database.close();
        long closeMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - beforeClose);
        assertTrue(closeMillis < 500, "close() blocked for " + closeMillis + " ms");

        CompletionException rejected = assertThrows(
                CompletionException.class, () -> database.read(transaction -> null).join());
        assertTrue(rejected.getCause() instanceof DatabaseClosedException);

        release.countDown();
        accepted.get(5, TimeUnit.SECONDS);
    }
}

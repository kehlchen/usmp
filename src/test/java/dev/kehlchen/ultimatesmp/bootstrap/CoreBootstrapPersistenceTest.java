package dev.kehlchen.ultimatesmp.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.module.ModuleState;
import dev.kehlchen.ultimatesmp.persistence.PersistenceModule;
import dev.kehlchen.ultimatesmp.persistence.PersistentDatabase;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfig;
import dev.kehlchen.ultimatesmp.persistence.migration.CoreMigrations;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The asynchronous startup path, with a hand-driven "server thread". */
class CoreBootstrapPersistenceTest {
    private static final Logger LOGGER = Logger.getLogger("bootstrap-persistence-test");

    @TempDir
    Path directory;

    private final BlockingQueue<Runnable> serverThread = new LinkedBlockingQueue<>();
    private final AtomicInteger disableRequests = new AtomicInteger();

    private CoreBootstrap bootstrap() {
        StorageConfig config = new StorageConfig(SqlDialect.SQLITE,
                new StorageConfig.Sqlite("data/test.db", Duration.ofSeconds(5), "WAL", "FULL"),
                null, new StorageConfig.Executor(1, 10), Duration.ofSeconds(5));
        PersistenceModule module = new PersistenceModule("1", () -> PersistentDatabase.create(
                config, directory, CoreMigrations.all(), Clock.systemUTC(), LOGGER));
        return new CoreBootstrap(LOGGER, "1", disableRequests::incrementAndGet, Clock.systemUTC(),
                new PersistenceStartup(module, serverThread::add, List.of()));
    }

    private void runNextServerTask() throws InterruptedException {
        Runnable task = serverThread.poll(20, TimeUnit.SECONDS);
        assertNotNull(task);
        task.run();
    }

    private long enabled(CoreBootstrap bootstrap) {
        return bootstrap.diagnostics().stream().filter(d -> d.state() == ModuleState.ENABLED).count();
    }

    @Test
    void enablesPersistenceOnlyOnTheServerThreadAfterTheDatabaseIsReady() throws InterruptedException {
        CoreBootstrap bootstrap = bootstrap();
        assertTrue(bootstrap.start());
        assertEquals(1, enabled(bootstrap));

        runNextServerTask();

        assertEquals(2, enabled(bootstrap));
        bootstrap.stop();
        assertEquals(0, enabled(bootstrap));
        assertEquals(0, disableRequests.get());
    }

    @Test
    void disablesThePluginWhenTheDatabaseFailsAndStartsCleanlyNextTime()
            throws InterruptedException, IOException {
        Path file = directory.resolve("data/test.db");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "not a database");
        CoreBootstrap failed = bootstrap();
        failed.start();
        runNextServerTask();
        assertEquals(1, disableRequests.get());
        assertEquals(0, enabled(failed));

        Files.delete(file);
        CoreBootstrap retried = bootstrap();
        retried.start();
        runNextServerTask();
        assertEquals(2, enabled(retried));
        retried.stop();
    }

    @Test
    void stoppingBeforeTheDatabaseIsReadyEnablesNothingLater() throws InterruptedException {
        CoreBootstrap bootstrap = bootstrap();
        bootstrap.start();
        bootstrap.stop();

        Runnable late = serverThread.poll(5, TimeUnit.SECONDS);
        if (late != null) {
            late.run();
        }

        assertEquals(0, enabled(bootstrap));
        assertEquals(0, disableRequests.get());
    }
}

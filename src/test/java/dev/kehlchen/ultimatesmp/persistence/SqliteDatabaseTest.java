package dev.kehlchen.ultimatesmp.persistence;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfig;
import dev.kehlchen.ultimatesmp.persistence.migration.Migration;
import dev.kehlchen.ultimatesmp.persistence.migration.MigrationException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqliteDatabaseTest extends DatabaseContractTest {
    @TempDir
    Path directory;

    static StorageConfig config(String file, int workers) {
        return new StorageConfig(SqlDialect.SQLITE,
                new StorageConfig.Sqlite(file, Duration.ofSeconds(10), "WAL", "FULL"),
                null, new StorageConfig.Executor(workers, 200), Duration.ofSeconds(10));
    }

    @Override
    PersistentDatabase create(List<Migration> migrations, int workers) {
        return PersistentDatabase.create(
                config("data/test.db", workers), directory, migrations, Clock.systemUTC(), LOGGER);
    }

    private Path file() {
        return directory.resolve("data/test.db");
    }

    @Test
    void createsParentFoldersAndAppliesSafetySettings() {
        PersistentDatabase database = open();
        assertTrue(Files.isRegularFile(file()));
        assertEquals("1", await(database.read(tx -> accounts.single(tx, "PRAGMA foreign_keys"))));
        assertEquals("wal", await(database.read(tx -> accounts.single(tx, "PRAGMA journal_mode"))));
    }

    @Test
    void leavesAForeignFileUntouched() throws IOException {
        Files.createDirectories(file().getParent());
        byte[] content = "important notes, not a database".getBytes(StandardCharsets.UTF_8);
        Files.write(file(), content);

        String message = failureOf(track(create(Accounts.migrations(), 1)).start()).getMessage();

        assertTrue(message.contains("not a SQLite database"), message);
        assertArrayEquals(content, Files.readAllBytes(file()));
    }

    @Test
    void rejectsSymlinksLeavingTheDataFolder(@TempDir Path outside) throws IOException {
        Files.createSymbolicLink(directory.resolve("data"), outside);

        String message = failureOf(track(create(Accounts.migrations(), 1)).start()).getMessage();

        assertTrue(message.contains("leaves the plugin data folder"), message);
        try (var files = Files.list(outside)) {
            assertEquals(0, files.count());
        }
    }

    @Test
    void doesNotRecreateADatabaseDeletedWhileRunning() throws IOException {
        PersistentDatabase database = open(Accounts.migrations(), 1);
        Files.delete(file());

        String message = failureOf(database.read(accounts::appliedVersions)).getMessage();

        assertTrue(message.contains("disappeared"), message);
        assertTrue(Files.notExists(file()));
    }

    @Test
    void rollsBackAFailedMigrationAndRecoversOnTheNextStart() {
        open().close();
        String create = "CREATE TABLE test_extra (id INTEGER)";
        List<Migration> broken = new ArrayList<>(Accounts.migrations());
        broken.add(new Migration(3, "broken", List.of(create, "THIS IS NOT SQL"), List.of("SELECT 1")));

        PersistentDatabase failed = track(create(broken, 1));
        Throwable failure = failureOf(failed.start());
        assertTrue(failure instanceof MigrationException && failure.getMessage().contains("statement 2 of 2"),
                failure.getMessage());
        failed.close();

        List<Migration> fixed = new ArrayList<>(Accounts.migrations());
        fixed.add(new Migration(3, "fixed", List.of(create), List.of(create)));
        assertEquals(List.of(1, 2, 3), await(open(fixed, 1).read(accounts::appliedVersions)));
    }

    /** A killed server process must keep committed data and lose the open transaction. */
    @Test
    void staysIntactWhenTheProcessDiesMidTransaction() throws Exception {
        UUID committed = UUID.randomUUID();
        UUID open = UUID.randomUUID();
        Process process = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", System.getProperty("java.class.path"),
                CrashingWriter.class.getName(),
                directory.toString(), committed.toString(), open.toString())
                .inheritIO()
                .start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS));
        assertEquals(CrashingWriter.EXIT_CODE, process.exitValue());

        PersistentDatabase database = open();
        assertEquals("ok", await(database.read(tx -> accounts.single(tx, "PRAGMA integrity_check"))));
        assertEquals(1L, (long) await(database.read(tx -> accounts.balance(tx, committed))));
        assertEquals(-1L, (long) await(database.read(tx -> accounts.balance(tx, open))));
    }
}

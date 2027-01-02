package dev.kehlchen.ultimatesmp.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.persistence.api.DatabaseClosedException;
import dev.kehlchen.ultimatesmp.persistence.api.PersistenceException;
import dev.kehlchen.ultimatesmp.persistence.api.Transaction;
import dev.kehlchen.ultimatesmp.persistence.api.TransactionWork;
import dev.kehlchen.ultimatesmp.persistence.migration.Migration;
import dev.kehlchen.ultimatesmp.persistence.migration.MigrationException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Behaviour every backend must provide. Subclasses supply the database. */
abstract class DatabaseContractTest {
    static final Logger LOGGER = Logger.getLogger("persistence-test");

    final Accounts accounts = new Accounts();
    private final List<PersistentDatabase> opened = new ArrayList<>();

    /** A new, not yet started database on the same storage each time. */
    abstract PersistentDatabase create(List<Migration> migrations, int workers);

    PersistentDatabase track(PersistentDatabase database) {
        opened.add(database);
        return database;
    }

    PersistentDatabase open() {
        return open(Accounts.migrations(), 4);
    }

    PersistentDatabase open(List<Migration> migrations, int workers) {
        PersistentDatabase database = track(create(migrations, workers));
        await(database.start());
        return database;
    }

    @AfterEach
    void closeAll() {
        opened.forEach(PersistentDatabase::close);
    }

    static <T> T await(CompletableFuture<T> future) {
        return future.orTimeout(20, TimeUnit.SECONDS).join();
    }

    static Throwable failureOf(CompletableFuture<?> future) {
        return assertThrows(CompletionException.class, () -> await(future)).getCause();
    }

    private UUID account(PersistentDatabase database, long balance) {
        UUID id = UUID.randomUUID();
        await(database.transaction(tx -> {
            accounts.create(tx, id, balance);
            return null;
        }));
        return id;
    }

    private long balance(PersistentDatabase database, UUID id) {
        return await(database.read(tx -> accounts.balance(tx, id)));
    }

    @Test
    void initializesSchemaAndDoesNotApplyTwice() {
        PersistentDatabase first = open();
        assertEquals(List.of(1, 2), await(first.read(accounts::appliedVersions)));
        first.close();
        assertEquals(List.of(1, 2), await(open().read(accounts::appliedVersions)));
    }

    @Test
    void commitsAndSurvivesReopen() {
        PersistentDatabase first = open();
        UUID id = account(first, 40);
        first.close();
        assertEquals(40, balance(open(), id));
    }

    @Test
    void rollsBackAndPropagatesEveryKindOfFailure() {
        PersistentDatabase database = open();
        UUID id = account(database, 10);
        RuntimeException runtime = new IllegalStateException("boom");
        Exception checked = new Exception("checked");
        Error error = new AssertionError("error");

        for (Throwable thrown : List.of(runtime, checked, error)) {
            Throwable seen = failureOf(database.transaction(tx -> {
                accounts.deposit(tx, UUID.randomUUID(), id, 5);
                if (thrown instanceof Error e) {
                    throw e;
                }
                throw (Exception) thrown;
            }));
            if (thrown == checked) {
                assertInstanceOf(PersistenceException.class, seen);
                assertSame(checked, seen.getCause());
            } else {
                assertSame(thrown, seen);
            }
            assertEquals(10, balance(database, id));
        }
    }

    @Test
    void repeatedRequestIsRejectedAndLeavesNoPartialWrite() {
        PersistentDatabase database = open();
        UUID id = account(database, 0);
        UUID request = UUID.randomUUID();
        TransactionWork<Void> deposit = tx -> {
            accounts.deposit(tx, request, id, 25);
            return null;
        };
        await(database.transaction(deposit));

        Throwable seen = failureOf(database.transaction(deposit));

        assertEquals(PersistenceException.Kind.CONSTRAINT_VIOLATION, ((PersistenceException) seen).kind());
        assertEquals(25, balance(database, id));
    }

    @Test
    void enforcesForeignKeys() {
        Throwable seen = failureOf(open().transaction(tx -> {
            accounts.rawDeposit(tx, UUID.randomUUID());
            return null;
        }));
        assertEquals(PersistenceException.Kind.CONSTRAINT_VIOLATION, ((PersistenceException) seen).kind());
    }

    @Test
    void readTransactionsRejectWritesAndLeaveTheConnectionWritable() {
        PersistentDatabase database = open(Accounts.migrations(), 1);
        UUID id = UUID.randomUUID();
        assertInstanceOf(PersistenceException.class, failureOf(database.read(tx -> {
            accounts.create(tx, id, 1);
            return null;
        })));
        await(database.transaction(tx -> {
            accounts.create(tx, id, 2);
            return null;
        }));
        assertEquals(2, balance(database, id));
    }

    @Test
    void rejectsNestedTransactionsAndStaleHandles() {
        PersistentDatabase database = open();
        UUID id = account(database, 1);

        Throwable nested = failureOf(database.transaction(tx -> {
            accounts.deposit(tx, UUID.randomUUID(), id, 1);
            return database.read(inner -> 1);
        }));
        assertInstanceOf(IllegalStateException.class, nested);
        assertEquals(1, balance(database, id));

        AtomicReference<Transaction> leaked = new AtomicReference<>();
        await(database.read(tx -> {
            leaked.set(tx);
            return null;
        }));
        assertThrows(IllegalStateException.class, () -> accounts.balance(leaked.get(), id));
    }

    @Test
    void concurrentDepositsAreNotLost() {
        PersistentDatabase database = open();
        UUID id = account(database, 0);
        List<CompletableFuture<Object>> all = new ArrayList<>();
        for (int i = 0; i < 60; i++) {
            all.add(database.transaction(tx -> {
                accounts.deposit(tx, UUID.randomUUID(), id, 1);
                return null;
            }));
        }
        all.forEach(DatabaseContractTest::await);
        assertEquals(60, balance(database, id));
    }

    @Test
    void uncommittedChangesAreInvisibleToOtherTransactions() throws InterruptedException {
        PersistentDatabase database = open();
        UUID id = account(database, 5);
        CountDownLatch written = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<Object> writer = database.transaction(tx -> {
            accounts.deposit(tx, UUID.randomUUID(), id, 5);
            written.countDown();
            release.await(10, TimeUnit.SECONDS);
            return null;
        });
        assertTrue(written.await(10, TimeUnit.SECONDS));

        long duringWrite = balance(database, id);
        release.countDown();
        await(writer);

        assertEquals(5, duringWrite);
        assertEquals(10, balance(database, id));
    }

    @Test
    void upgradesAnOlderSchemaWithoutLosingData() {
        PersistentDatabase old = open();
        UUID id = account(old, 7);
        old.close();

        List<Migration> newer = new ArrayList<>(Accounts.migrations());
        newer.add(new Migration(3, "add column",
                List.of("ALTER TABLE test_accounts ADD COLUMN note VARCHAR(20)"),
                List.of("ALTER TABLE test_accounts ADD COLUMN note VARCHAR(20)")));
        PersistentDatabase upgraded = open(newer, 2);

        assertEquals(List.of(1, 2, 3), await(upgraded.read(accounts::appliedVersions)));
        assertEquals(7, balance(upgraded, id));
    }

    @Test
    void refusesEditedMissingAndOutOfOrderMigrations() {
        Migration two = Accounts.migrations().get(1);
        Migration five = new Migration(5, "five", List.of("CREATE TABLE test_five (id INTEGER)"),
                List.of("CREATE TABLE test_five (id INTEGER)"));
        List<Migration> released = List.of(Accounts.migrations().get(0), two, five);
        open(released, 1).close();

        Migration edited = new Migration(2, two.description(), List.of("SELECT 1"), List.of("SELECT 1"));
        assertStartFails(List.of(released.get(0), edited, five), "Checksum mismatch");
        assertStartFails(Accounts.migrations(), "does not know");

        List<Migration> late = new ArrayList<>(released);
        late.add(new Migration(3, "late", List.of("SELECT 1"), List.of("SELECT 1")));
        assertStartFails(late, "out-of-order");
    }

    void assertStartFails(List<Migration> migrations, String expected) {
        PersistentDatabase database = track(create(migrations, 1));
        Throwable failure = failureOf(database.start());
        assertInstanceOf(MigrationException.class, failure);
        assertTrue(failure.getMessage().contains(expected), failure.getMessage());
        assertInstanceOf(DatabaseClosedException.class, failureOf(database.read(tx -> 1)));
    }

    @Test
    void serversStartingTogetherApplyEachMigrationOnce() {
        PersistentDatabase a = track(create(Accounts.migrations(), 1));
        PersistentDatabase b = track(create(Accounts.migrations(), 1));
        CompletableFuture<Void> first = a.start();
        CompletableFuture<Void> second = b.start();
        await(first);
        await(second);
        assertEquals(List.of(1, 2), await(a.read(accounts::appliedVersions)));
    }

    @Test
    void closeDrainsAcceptedWorkAndRejectsNewWork() {
        PersistentDatabase database = open(Accounts.migrations(), 1);
        List<CompletableFuture<Object>> accepted = new ArrayList<>();
        List<UUID> ids = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            UUID id = UUID.randomUUID();
            ids.add(id);
            accepted.add(database.transaction(tx -> {
                Thread.sleep(Duration.ofMillis(5));
                accounts.create(tx, id, 3);
                return null;
            }));
        }
        database.close();

        // close() is deliberately nonblocking; accepted work drains on the shutdown thread.
        accepted.forEach(DatabaseContractTest::await);
        accepted.forEach(future -> assertTrue(future.isDone() && !future.isCompletedExceptionally()));
        assertInstanceOf(DatabaseClosedException.class, failureOf(database.transaction(tx -> 1)));
        PersistentDatabase reopened = open();
        ids.forEach(id -> assertEquals(3, balance(reopened, id)));
    }
}

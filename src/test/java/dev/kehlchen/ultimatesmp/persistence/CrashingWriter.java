package dev.kehlchen.ultimatesmp.persistence;

import java.nio.file.Path;
import java.util.UUID;

/** Child process of the crash test: commits one row, then halts inside a second transaction. */
public final class CrashingWriter {
    static final int EXIT_CODE = 42;

    private CrashingWriter() {
    }

    public static void main(String[] args) {
        Accounts accounts = new Accounts();
        PersistentDatabase database = PersistentDatabase.create(SqliteDatabaseTest.config("data/test.db", 1),
                Path.of(args[0]), Accounts.migrations(), java.time.Clock.systemUTC(),
                DatabaseContractTest.LOGGER);
        database.start().join();
        database.transaction(tx -> {
            accounts.create(tx, UUID.fromString(args[1]), 1);
            return null;
        }).join();
        database.transaction(tx -> {
            accounts.create(tx, UUID.fromString(args[2]), 2);
            Runtime.getRuntime().halt(EXIT_CODE);
            return null;
        }).join();
    }
}

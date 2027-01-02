package dev.kehlchen.ultimatesmp.persistence.connection;

import java.time.Duration;

/** Validated, immutable storage settings. Only the selected backend's section is non-null. */
public record StorageConfig(
        SqlDialect type, Sqlite sqlite, MySql mysql, Executor executor, Duration drainTimeout) {

    public record Sqlite(String file, Duration busyTimeout, String journalMode, String synchronous) {
    }

    public record MySql(
            String host,
            int port,
            String database,
            String username,
            Secret password,
            String sslMode,
            boolean allowPublicKeyRetrieval,
            Duration connectTimeout,
            Duration socketTimeout,
            String isolation,
            Duration maxConnectionLifetime,
            Duration migrationLockTimeout) {
    }

    public record Executor(int workerThreads, int queueCapacity) {
    }
}

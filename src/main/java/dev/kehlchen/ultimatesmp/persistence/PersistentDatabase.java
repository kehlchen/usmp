package dev.kehlchen.ultimatesmp.persistence;

import dev.kehlchen.ultimatesmp.persistence.api.Database;
import dev.kehlchen.ultimatesmp.persistence.api.DatabaseClosedException;
import dev.kehlchen.ultimatesmp.persistence.api.PersistenceException;
import dev.kehlchen.ultimatesmp.persistence.api.TransactionWork;
import dev.kehlchen.ultimatesmp.persistence.async.BoundedDatabaseExecutor;
import dev.kehlchen.ultimatesmp.persistence.connection.ConnectionPool;
import dev.kehlchen.ultimatesmp.persistence.connection.ConnectionProvider;
import dev.kehlchen.ultimatesmp.persistence.connection.MariaDbConnectionProvider;
import dev.kehlchen.ultimatesmp.persistence.connection.SqlDialect;
import dev.kehlchen.ultimatesmp.persistence.connection.SqliteConnectionProvider;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfig;
import dev.kehlchen.ultimatesmp.persistence.migration.Migration;
import dev.kehlchen.ultimatesmp.persistence.migration.MigrationRunner;
import dev.kehlchen.ultimatesmp.persistence.transaction.TransactionRunner;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;

/**
 * One database lifetime: {@code start()} once, use, {@code close()}. After a failure or close,
 * create a new instance.
 */
public final class PersistentDatabase implements Database, AutoCloseable {
    private enum State {
        NEW, STARTING, READY, FAILED, CLOSED
    }

    private final ConnectionProvider provider;
    private final ConnectionPool pool;
    private final BoundedDatabaseExecutor executor;
    private final TransactionRunner transactions;
    private final MigrationRunner migrations;
    private final Duration drainTimeout;
    private final Logger logger;
    private final AtomicReference<State> state = new AtomicReference<>(State.NEW);
    /** Detects nested calls; per instance, never static. */
    private final ThreadLocal<Boolean> inTransaction = ThreadLocal.withInitial(() -> false);

    public PersistentDatabase(
            ConnectionProvider provider,
            StorageConfig.Executor executorConfig,
            List<Migration> migrations,
            Duration migrationLockTimeout,
            Duration drainTimeout,
            Clock clock,
            Logger logger) {
        this.provider = Objects.requireNonNull(provider, "provider");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.drainTimeout = Objects.requireNonNull(drainTimeout, "drainTimeout");
        this.migrations = new MigrationRunner(
                migrations, provider.dialect(), migrationLockTimeout, clock, logger);
        this.pool = new ConnectionPool(provider, clock, logger);
        this.transactions = new TransactionRunner(pool, provider.dialect());
        this.executor = new BoundedDatabaseExecutor(
                executorConfig.workerThreads(), executorConfig.queueCapacity());
    }

    /** Builds the configured backend. There is no fallback from MySQL to SQLite. */
    public static PersistentDatabase create(
            StorageConfig config, Path dataDirectory, List<Migration> migrations, Clock clock, Logger logger) {
        boolean sqlite = config.type() == SqlDialect.SQLITE;
        ConnectionProvider provider = sqlite
                ? new SqliteConnectionProvider(dataDirectory, config.sqlite(), logger)
                : new MariaDbConnectionProvider(config.mysql());
        if (!sqlite && config.mysql().sslMode().equals("disable") && !isLoopback(config.mysql().host())) {
            logger.warning("storage.mysql.ssl-mode is 'disable' for a remote host: database traffic is not "
                    + "encrypted. Use verify-full if possible.");
        }
        return new PersistentDatabase(
                provider,
                config.executor(),
                migrations,
                sqlite ? Duration.ZERO : config.mysql().migrationLockTimeout(),
                config.drainTimeout(),
                clock,
                logger);
    }

    private static boolean isLoopback(String host) {
        return host.equalsIgnoreCase("localhost") || host.startsWith("127.") || host.equals("::1")
                || host.equals("[::1]");
    }

    /** Connects and migrates on a database thread; returns immediately. */
    public CompletableFuture<Void> start() {
        if (!state.compareAndSet(State.NEW, State.STARTING)) {
            return CompletableFuture.failedFuture(
                    new IllegalStateException("start() may only be called once"));
        }
        return executor.submit(() -> {
            boolean ready = false;
            try {
                provider.prepare();
                ConnectionPool.Lease lease = pool.borrow();
                boolean healthy = false;
                try {
                    migrations.migrate(lease.connection(), () -> state.get() != State.STARTING);
                    healthy = true;
                } finally {
                    pool.release(lease, healthy);
                }
                ready = state.compareAndSet(State.STARTING, State.READY);
                if (!ready) {
                    throw new DatabaseClosedException("Closed while starting");
                }
                logger.info("Database ready (" + provider.dialect() + ")");
                return null;
            } catch (SQLException ex) {
                // The providers' messages contain no credentials.
                throw new PersistenceException(ex.getMessage(), ex);
            } finally {
                if (!ready) {
                    state.compareAndSet(State.STARTING, State.FAILED);
                }
            }
        });
    }

    public boolean isReady() {
        return state.get() == State.READY;
    }

    @Override
    public <T> CompletableFuture<T> transaction(TransactionWork<T> work) {
        return submit(false, work);
    }

    @Override
    public <T> CompletableFuture<T> read(TransactionWork<T> work) {
        return submit(true, work);
    }

    private <T> CompletableFuture<T> submit(boolean readOnly, TransactionWork<T> work) {
        Objects.requireNonNull(work, "work");
        if (inTransaction.get()) {
            throw new IllegalStateException(
                    "Nested transactions are not supported; pass the current Transaction on instead");
        }
        if (state.get() != State.READY) {
            return CompletableFuture.failedFuture(new DatabaseClosedException(
                    "The database is not available (" + state.get() + ")"));
        }
        return executor.submit(() -> transactions.run(readOnly, transaction -> {
            inTransaction.set(true);
            try {
                return work.execute(transaction);
            } finally {
                inTransaction.set(false);
            }
        }));
    }

    /**
     * Rejects new operations immediately. Draining and connection cleanup happen on a dedicated
     * daemon thread so plugin disable never waits on JDBC or the server thread.
         */
    @Override
    public void close() {
        if (state.getAndSet(State.CLOSED) == State.CLOSED) {
            return;
        }
        Thread shutdownThread = new Thread(() -> {
            boolean drained = executor.shutdown(drainTimeout);
            if (!drained) {
                logger.severe("Database work did not finish within " + drainTimeout.toSeconds()
                        + " s; queued work was rejected and active work was interrupted.");
                // Some JDBC calls ignore interruption. Do not close connections underneath them.
                executor.awaitTermination();
            }
            pool.close();
        }, "usmp-database-shutdown");
        shutdownThread.setDaemon(true);
        shutdownThread.start();
    }
}

package dev.kehlchen.ultimatesmp.persistence.connection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Small connection cache. It needs no own size limit: only the fixed database workers borrow and
 * each holds at most one connection. A borrowed connection belongs to exactly one operation.
 */
public final class ConnectionPool implements AutoCloseable {
    /** One leased connection and when it was opened. */
    public record Lease(Connection connection, Instant openedAt) {
    }

    private final ConnectionProvider provider;
    private final Clock clock;
    private final Logger logger;
    private final Deque<Lease> idle = new ArrayDeque<>();
    private boolean closed;

    public ConnectionPool(ConnectionProvider provider, Clock clock, Logger logger) {
        this.provider = Objects.requireNonNull(provider, "provider");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /** Reuses a healthy idle connection or opens a new one (this is how reconnects happen). */
    public Lease borrow() throws SQLException {
        while (true) {
            Lease lease;
            synchronized (this) {
                if (closed) {
                    throw new SQLException("Connection pool is closed");
                }
                lease = idle.pollFirst();
            }
            if (lease == null) {
                return new Lease(provider.open(), clock.instant());
            }
            if (!expired(lease) && provider.isUsable(lease.connection())) {
                return lease;
            }
            closeQuietly(lease);
        }
    }

    public void release(Lease lease, boolean healthy) {
        if (healthy && !expired(lease)) {
            synchronized (this) {
                if (!closed) {
                    idle.addFirst(lease);
                    return;
                }
            }
        }
        closeQuietly(lease);
    }

    /** Closes idle connections; leased ones are closed when released. */
    @Override
    public void close() {
        Deque<Lease> toClose;
        synchronized (this) {
            closed = true;
            toClose = new ArrayDeque<>(idle);
            idle.clear();
        }
        toClose.forEach(this::closeQuietly);
    }

    private boolean expired(Lease lease) {
        Duration lifetime = provider.maxLifetime();
        return !lifetime.isZero() && !lease.openedAt().plus(lifetime).isAfter(clock.instant());
    }

    private void closeQuietly(Lease lease) {
        try {
            lease.connection().close();
        } catch (SQLException ex) {
            logger.log(Level.WARNING, "Could not close a database connection", ex);
        }
    }
}

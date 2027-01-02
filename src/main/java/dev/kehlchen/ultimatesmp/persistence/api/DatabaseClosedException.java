package dev.kehlchen.ultimatesmp.persistence.api;

/** The database is not ready or shutting down. The operation was never started. */
public final class DatabaseClosedException extends PersistenceException {
    private static final long serialVersionUID = 1L;

    public DatabaseClosedException(String message) {
        super(message);
    }
}

package dev.kehlchen.ultimatesmp.persistence.api;

/** The bounded work queue is full. The operation was never started. */
public final class DatabaseRejectedException extends PersistenceException {
    private static final long serialVersionUID = 1L;

    public DatabaseRejectedException(String message) {
        super(Kind.TRANSIENT, message, null);
    }
}

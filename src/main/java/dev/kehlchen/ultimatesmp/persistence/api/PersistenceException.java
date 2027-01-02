package dev.kehlchen.ultimatesmp.persistence.api;

/** Base type of all persistence failures. */
public class PersistenceException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** Vendor-neutral failure category. */
    public enum Kind {
        /** A unique, foreign key or other constraint rejected the data (useful for idempotency). */
        CONSTRAINT_VIOLATION,
        /** Lock timeout, deadlock, full queue or lost connection; the caller may retry. */
        TRANSIENT,
        OTHER
    }

    private final Kind kind;

    public PersistenceException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public PersistenceException(String message, Throwable cause) {
        this(Kind.OTHER, message, cause);
    }

    public PersistenceException(String message) {
        this(Kind.OTHER, message, null);
    }

    public Kind kind() {
        return kind;
    }
}

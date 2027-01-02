package dev.kehlchen.ultimatesmp.persistence.api;

/**
 * The connection failed during COMMIT, so the transaction may or may not have been applied.
 * Check with an idempotency key before repeating the operation.
 */
public final class TransactionOutcomeUnknownException extends PersistenceException {
    private static final long serialVersionUID = 1L;

    public TransactionOutcomeUnknownException(String message, Throwable cause) {
        super(message, cause);
    }
}

package dev.kehlchen.ultimatesmp.persistence.migration;

import dev.kehlchen.ultimatesmp.persistence.api.PersistenceException;

/** The schema could not be brought up to date; persistence stays unavailable. */
public final class MigrationException extends PersistenceException {
    private static final long serialVersionUID = 1L;

    public MigrationException(String message) {
        super(message);
    }

    public MigrationException(String message, Throwable cause) {
        super(message, cause);
    }
}

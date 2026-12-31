package dev.kehlchen.ultimatesmp.api.event;

/**
 * Thrown when a re-entrant event dispatch, subscription change, or service registration is
 * attempted while an event dispatch is in progress on the same thread.
 */
public final class ReentrantOperationException extends IllegalStateException {
    public ReentrantOperationException(String message) {
        super(message);
    }
}

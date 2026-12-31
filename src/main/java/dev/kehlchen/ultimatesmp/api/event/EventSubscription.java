package dev.kehlchen.ultimatesmp.api.event;

/**
 * Handle for an event listener registration owned by a module.
 *
 * <p>Unsubscribing is idempotent and thread-safe. Calling {@link #close()} delegates to
 * {@link #unsubscribe()}.
 */
public interface EventSubscription extends AutoCloseable {
    /**
     * Returns whether this subscription is still active.
     */
    boolean isActive();

    /**
     * Removes the listener from future dispatches. Calling this more than once is a no-op.
     */
    void unsubscribe();

    @Override
    default void close() {
        unsubscribe();
    }
}

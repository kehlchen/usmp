package dev.kehlchen.ultimatesmp.core.runtime;

import dev.kehlchen.ultimatesmp.api.event.ReentrantOperationException;
import java.util.Objects;

/**
 * Per-runtime guard that rejects unsafe same-thread operations during synchronous event dispatch.
 *
 * <p>The guard tracks dispatch state per thread instances rather than in static state. Different
 * runtime instances therefore remain fully isolated.
 */
public final class ReentrancyGuard {
    private final ThreadLocal<Boolean> dispatching = new ThreadLocal<>();

    /**
     * Marks the current thread as dispatching or throws if it is already dispatching.
     */
    public void enterDispatch() {
        if (Boolean.TRUE.equals(dispatching.get())) {
            throw new ReentrantOperationException("Re-entrant event dispatch is not permitted");
        }
        dispatching.set(Boolean.TRUE);
    }

    /**
     * Clears dispatch state for the current thread.
     */
    public void exitDispatch() {
        dispatching.remove();
    }

    /**
     * Returns whether the current thread is inside an event dispatch.
     */
    public boolean isDispatching() {
        return Boolean.TRUE.equals(dispatching.get());
    }

    /**
     * Throws if the current thread is inside an event dispatch.
     */
    public void ensureNotDispatching(String operation) {
        if (isDispatching()) {
            Objects.requireNonNull(operation, "operation must not be null");
            throw new ReentrantOperationException(
                    "Cannot perform " + operation + " during event dispatch");
        }
    }
}

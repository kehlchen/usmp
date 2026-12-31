package dev.kehlchen.ultimatesmp.api.event;

import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import java.util.List;
import java.util.Objects;

/**
 * Immutable summary of a synchronous event dispatch.
 *
 * <p>{@code listenerCount} is the number of listeners invoked after concurrent unsubscriptions.
 */
public record DispatchResult(
        Class<? extends DomainEvent> eventType,
        int listenerCount,
        List<ListenerFailure> failures
) {
    public DispatchResult {
        Objects.requireNonNull(eventType, "eventType must not be null");
        if (listenerCount < 0) {
            throw new IllegalArgumentException("listenerCount must be non-negative");
        }
        failures = List.copyOf(Objects.requireNonNull(failures, "failures must not be null"));
    }

    /**
     * Returns {@code true} when every invoked listener completed without throwing.
     */
    public boolean isSuccessful() {
        return failures.isEmpty();
    }

    /**
     * Captures an isolated listener failure without aborting the dispatch loop.
     */
    public record ListenerFailure(
            ModuleId owner,
            long subscriptionSequence,
            Throwable cause
    ) {
        public ListenerFailure {
            Objects.requireNonNull(owner, "owner must not be null");
            Objects.requireNonNull(cause, "cause must not be null");
        }
    }
}

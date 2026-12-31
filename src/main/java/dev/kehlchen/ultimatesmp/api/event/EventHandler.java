package dev.kehlchen.ultimatesmp.api.event;

/**
 * Handles a typed domain event.
 *
 * <p>Handlers are invoked synchronously on the dispatching thread. Implementations must not block
 * on I/O, mutate the event, or perform re-entrant registration/dispatch operations.
 */
@FunctionalInterface
public interface EventHandler<E extends DomainEvent> {
    /**
     * Handles {@code event}. Exceptions are isolated by the dispatcher and reported through the
     * dispatch result and logger.
     */
    void handle(E event) throws Exception;
}

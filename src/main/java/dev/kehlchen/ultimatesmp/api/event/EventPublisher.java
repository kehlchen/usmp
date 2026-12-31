package dev.kehlchen.ultimatesmp.api.event;

/**
 * Publishes immutable domain events on behalf of an enabled module.
 *
 * <p>A publisher is scoped to one enable cycle. Calls that begin after the owning module is
 * disabled or unloaded are rejected. A publish already in progress when deactivation begins may
 * complete.
 */
@FunctionalInterface
public interface EventPublisher {
    /**
     * Synchronously publishes {@code event} to currently registered listeners.
     *
     * @throws IllegalStateException if the owning module is not enabled
     */
    <E extends DomainEvent> DispatchResult publish(E event);
}

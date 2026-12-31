package dev.kehlchen.ultimatesmp.api.event;

import dev.kehlchen.ultimatesmp.api.module.ModuleId;

/**
 * Synchronous, deterministic dispatcher for immutable domain events.
 *
 * <p>Listeners are invoked in global subscription registration order. Dispatch is serialized by
 * the implementation: re-entrant dispatch, subscription changes on the dispatching thread, and
 * service registration/removal while dispatching are rejected. Implementations must not hold
 * subscription-state locks while invoking listeners so module lifecycle cleanup cannot deadlock
 * against handlers that call back into module APIs. Listener exceptions are isolated so that
 * later listeners still run.
 */
public interface EventDispatcher {
    /**
     * Registers a listener for events assignable to {@code eventType}.
     *
     * <p>Subscriptions are owned by {@code owner} and should be removed by the owning module's
     * lifecycle cleanup. Registration order is deterministic and preserved across event types.
     */
    <E extends DomainEvent> EventSubscription subscribe(
            ModuleId owner,
            Class<E> eventType,
            EventHandler<? super E> handler);

    /**
     * Synchronously dispatches {@code event} to matching active listeners in registration order.
     */
    <E extends DomainEvent> DispatchResult dispatch(E event);

    /**
     * Removes every subscription owned by {@code owner}.
     *
     * @return the number of removed subscriptions
     */
    int removeAllOwnedBy(ModuleId owner);

    /**
     * Returns whether the current thread is inside a synchronous dispatch call.
     *
     * <p>Lifecycle transitions use this to reject same-thread teardown from inside a listener
     * before any cleanup starts.
     */
    boolean isDispatching();
}

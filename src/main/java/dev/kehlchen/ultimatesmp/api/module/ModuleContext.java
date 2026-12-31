package dev.kehlchen.ultimatesmp.api.module;

import dev.kehlchen.ultimatesmp.api.event.DispatchResult;
import dev.kehlchen.ultimatesmp.api.event.DomainEvent;
import dev.kehlchen.ultimatesmp.api.event.EventHandler;
import dev.kehlchen.ultimatesmp.api.event.EventPublisher;
import dev.kehlchen.ultimatesmp.api.event.EventSubscription;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Execution context passed to a {@link PluginModule} during lifecycle transitions.
 *
 * <p>Contexts are scoped to a single lifecycle callback and become unusable after that callback
 * returns or throws. Services and event subscriptions are owned by the module and automatically
 * removed when the module is disabled, rolled back, or unloaded.
 */
public interface ModuleContext {
    /**
     * Returns the descriptor of the module receiving this context.
     */
    ModuleDescriptor descriptor();

    /**
     * Returns a module-scoped logger.
     */
    Logger logger();

    /**
     * Registers a resource or cleanup callback owned by the current lifecycle phase (load or enable).
     *
     * <p>If the current phase throws an exception, already-registered resources for that phase
     * are closed immediately in reverse registration order. On {@code disable} (for enable-phase
     * resources) or {@code unload} (for load-phase resources), registered resources are closed
     * deterministically in reverse order.
     */
    void registerCleanup(AutoCloseable resource);

    /**
     * Registers a service owned by this module for the duration of its enable cycle.
     *
     * <p>Only available during {@link PluginModule#onEnable(ModuleContext)}. The service is
     * automatically removed on disable, rollback, or unload, and must be re-registered on
     * re-enable. Registration fails if the same exact service type is already registered.
     *
     * @throws dev.kehlchen.ultimatesmp.api.service.ServiceRegistrationException if the service
     *         type is already registered or the instance does not match the type
     */
    <T> void registerService(Class<T> serviceType, T service);

    /**
     * Finds a service by its exact registered type.
     */
    <T> Optional<T> findService(Class<T> serviceType);

    /**
     * Returns a service by its exact registered type or throws if it is unavailable.
     *
     * @throws dev.kehlchen.ultimatesmp.api.service.ServiceNotFoundException if unavailable
     */
    <T> T requireService(Class<T> serviceType);

    /**
     * Registers an event listener owned by this module for the duration of its enable cycle.
     *
     * <p>Only available during {@link PluginModule#onEnable(ModuleContext)}. The subscription is
     * automatically removed on disable, rollback, or unload, and must be re-registered on
     * re-enable.
     */
    <E extends DomainEvent> EventSubscription subscribe(
            Class<E> eventType,
            EventHandler<? super E> handler);

    /**
     * Returns a module-owned publisher that remains usable after this enable callback returns.
     *
     * <p>The publisher is active only while this module remains enabled. A publisher retained
     * across disable/re-enable cycles stays inactive; the module must obtain a new publisher
     * during each subsequent {@link PluginModule#onEnable(ModuleContext)} callback.
     */
    EventPublisher eventPublisher();

    /**
     * Synchronously publishes an immutable domain event during the current lifecycle callback.
     */
    <E extends DomainEvent> DispatchResult publish(E event);

    /**
     * Returns whether another module is currently in {@link ModuleState#ENABLED}.
     */
    boolean isModuleEnabled(ModuleId moduleId);

    /**
     * Convenience overload checking whether {@code moduleId} is currently enabled.
     */
    default boolean isModuleEnabled(String moduleId) {
        return isModuleEnabled(ModuleId.of(moduleId));
    }
}

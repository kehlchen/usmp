package dev.kehlchen.ultimatesmp.core.service;

import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.service.ServiceRegistration;
import dev.kehlchen.ultimatesmp.api.service.ServiceRegistry;

/**
 * Owner-aware service registry used by the module runtime to bind service lifecycles to modules.
 */
public interface ModuleServiceRegistry extends ServiceRegistry {
    /**
     * Registers {@code service} for its exact concrete service type.
     *
     * @throws dev.kehlchen.ultimatesmp.api.service.ServiceRegistrationException if a service is
     *         already registered for {@code serviceType} or if the instance does not implement it
     */
    <T> ServiceRegistration register(ModuleId owner, Class<T> serviceType, T service);

    /**
     * Removes the service registered for {@code serviceType} only when owned by {@code owner}.
     *
     * @return {@code true} if a service was removed; {@code false} if none was registered
     * @throws dev.kehlchen.ultimatesmp.api.service.ServiceRegistrationException if the service
     *         is owned by a different module
     */
    <T> boolean unregister(ModuleId owner, Class<T> serviceType);

    /**
     * Removes every service owned by {@code owner}.
     *
     * @return the number of removed services
     */
    int removeAllOwnedBy(ModuleId owner);
}

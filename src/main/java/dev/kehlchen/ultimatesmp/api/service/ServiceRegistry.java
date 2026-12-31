package dev.kehlchen.ultimatesmp.api.service;

import java.util.Optional;

/**
 * Read-only view of module-owned services keyed by their exact service type.
 *
 * <p>Implementations must be thread-safe. Registration and removal are performed through the
 * owning module's lifecycle context or the owner-aware registry implementation.
 */
public interface ServiceRegistry {
    /**
     * Finds the service registered for the exact type {@code serviceType}.
     *
     * @return the service if currently registered, otherwise an empty optional
     */
    <T> Optional<T> find(Class<T> serviceType);

    /**
     * Returns the service registered for {@code serviceType}.
     *
     * @throws ServiceNotFoundException if no service is currently registered for the type
     */
    <T> T require(Class<T> serviceType);

    /**
     * Returns whether a service is currently registered for the exact type {@code serviceType}.
     */
    <T> boolean isRegistered(Class<T> serviceType);
}

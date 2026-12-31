package dev.kehlchen.ultimatesmp.api.service;

import dev.kehlchen.ultimatesmp.api.module.ModuleId;

/**
 * Handle for a service registration owned by a module.
 *
 * <p>Closing a registration removes the service if it is still owned by this exact handle.
 * Closing is idempotent.
 */
public interface ServiceRegistration extends AutoCloseable {
    /**
     * Returns the module that owns this registration.
     */
    ModuleId owner();

    /**
     * Returns the exact service type key used for this registration.
     */
    Class<?> serviceType();

    /**
     * Returns whether this registration is still active.
     */
    boolean isActive();

    /**
     * Removes the service from the registry. Calling this more than once is a no-op.
     */
    @Override
    void close();
}

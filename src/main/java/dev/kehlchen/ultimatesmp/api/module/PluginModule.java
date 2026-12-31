package dev.kehlchen.ultimatesmp.api.module;

/**
 * Contract implemented by each runtime module inside the Ultimate SMP modular monolith.
 *
 * <p>Implementations must remain isolated behind explicit dependencies and release all owned
 * listeners, tasks, commands, services, GUI sessions, and resources during {@link #onDisable}
 * and {@link #onUnload}, either directly or via {@link ModuleContext#registerCleanup(AutoCloseable)}.
 */
public interface PluginModule {
    /**
     * Returns the immutable descriptor identifying this module and its dependencies.
     */
    ModuleDescriptor descriptor();

    /**
     * Prepares module state prior to activation.
     */
    default void onLoad(ModuleContext context) throws Exception {
    }

    /**
     * Activates the module. Any resources registered via {@link ModuleContext#registerCleanup}
     * are rolled back automatically if this method throws.
     */
    void onEnable(ModuleContext context) throws Exception;

    /**
     * Deactivates the module without deleting persisted data.
     */
    default void onDisable(ModuleContext context) throws Exception {
    }

    /**
     * Releases any remaining load-phase resources before shutdown completes.
     */
    default void onUnload(ModuleContext context) throws Exception {
    }
}

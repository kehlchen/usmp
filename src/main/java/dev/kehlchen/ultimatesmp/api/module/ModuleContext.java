package dev.kehlchen.ultimatesmp.api.module;

import java.util.Objects;
import java.util.logging.Logger;

/**
 * Execution context passed to a {@link PluginModule} during lifecycle transitions.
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
     * Registers a resource owned by the current lifecycle phase (load or enable).
     *
     * <p>If the current phase throws an exception, already-registered resources for that phase
     * are closed immediately in reverse registration order. On {@code disable} (for enable-phase
     * resources) or {@code unload} (for load-phase resources), registered resources are closed
     * deterministically in reverse order.
     */
    void registerCleanup(AutoCloseable resource);

    /**
     * Registers a cleanup callback owned by the current lifecycle phase.
     */
    default void registerCleanup(Runnable cleanupAction) {
        Objects.requireNonNull(cleanupAction, "cleanupAction must not be null");
        registerCleanup(cleanupAction::run);
    }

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

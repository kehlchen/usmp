package dev.kehlchen.ultimatesmp.api.module;

/**
 * Lifecycle states of a registered {@link PluginModule}.
 */
public enum ModuleState {
    /**
     * Module is registered in the manager and awaiting dependency validation and loading.
     */
    REGISTERED,

    /**
     * {@link PluginModule#onLoad(ModuleContext)} succeeded; module is ready to be enabled.
     */
    LOADED,

    /**
     * {@link PluginModule#onEnable(ModuleContext)} succeeded and the module is active.
     */
    ENABLED,

    /**
     * Module was cleanly disabled after being enabled and retains no active runtime registrations.
     */
    DISABLED,

    /**
     * Loading, enabling, or disabling failed; any partial registrations made during the failed step
     * were rolled back and an error message was recorded in diagnostics.
     */
    FAILED,

    /**
     * {@link PluginModule#onUnload(ModuleContext)} completed and all owned resources were released.
     */
    UNLOADED
}

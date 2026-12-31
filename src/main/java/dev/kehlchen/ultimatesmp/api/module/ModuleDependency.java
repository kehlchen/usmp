package dev.kehlchen.ultimatesmp.api.module;

import java.util.Objects;

/**
 * Declares a required or optional dependency on another module.
 */
public record ModuleDependency(ModuleId moduleId, boolean required) {
    public ModuleDependency {
        Objects.requireNonNull(moduleId, "Dependency moduleId must not be null");
    }

    /**
     * Declares a mandatory dependency on {@code moduleId}.
     */
    public static ModuleDependency required(ModuleId moduleId) {
        return new ModuleDependency(moduleId, true);
    }

    /**
     * Declares a mandatory dependency on the module identified by {@code moduleId}.
     */
    public static ModuleDependency required(String moduleId) {
        return new ModuleDependency(ModuleId.of(moduleId), true);
    }

    /**
     * Declares an optional dependency on {@code moduleId}.
     */
    public static ModuleDependency optional(ModuleId moduleId) {
        return new ModuleDependency(moduleId, false);
    }

    /**
     * Declares an optional dependency on the module identified by {@code moduleId}.
     */
    public static ModuleDependency optional(String moduleId) {
        return new ModuleDependency(ModuleId.of(moduleId), false);
    }
}

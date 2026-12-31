package dev.kehlchen.ultimatesmp.core.module;

import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Summary of a full module shutdown pass.
 */
public record ModuleShutdownResult(
        List<ModuleId> disabledModules,
        List<ModuleId> unloadedModules,
        Map<ModuleId, String> failedModules
) {
    public ModuleShutdownResult {
        disabledModules = List.copyOf(Objects.requireNonNull(disabledModules, "disabledModules must not be null"));
        unloadedModules = List.copyOf(Objects.requireNonNull(unloadedModules, "unloadedModules must not be null"));
        failedModules = Map.copyOf(Objects.requireNonNull(failedModules, "failedModules must not be null"));
    }

    /**
     * Returns {@code true} if all active modules disabled and unloaded without errors.
     */
    public boolean isClean() {
        return failedModules.isEmpty();
    }
}

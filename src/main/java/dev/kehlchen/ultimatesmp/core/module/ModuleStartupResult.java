package dev.kehlchen.ultimatesmp.core.module;

import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Summary of a deterministic startup pass over registered modules.
 */
public record ModuleStartupResult(
        List<ModuleId> startupOrder,
        List<ModuleId> enabledModules,
        Map<ModuleId, String> failedModules
) {
    public ModuleStartupResult {
        startupOrder = List.copyOf(Objects.requireNonNull(startupOrder, "startupOrder must not be null"));
        enabledModules = List.copyOf(Objects.requireNonNull(enabledModules, "enabledModules must not be null"));
        failedModules = Map.copyOf(Objects.requireNonNull(failedModules, "failedModules must not be null"));
    }

    /**
     * Returns {@code true} if no module failed during load or enable.
     */
    public boolean isSuccess() {
        return failedModules.isEmpty();
    }
}

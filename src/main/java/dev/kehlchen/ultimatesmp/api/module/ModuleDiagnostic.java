package dev.kehlchen.ultimatesmp.api.module;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Read-only diagnostic snapshot of a registered module's lifecycle status.
 */
public record ModuleDiagnostic(
        ModuleId id,
        String displayName,
        String version,
        ModuleState state,
        List<ModuleDependency> dependencies,
        int activeCleanupCount,
        String lastError,
        Instant lastTransitionAt
) {
    public ModuleDiagnostic {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(displayName, "displayName must not be null");
        Objects.requireNonNull(version, "version must not be null");
        Objects.requireNonNull(state, "state must not be null");
        dependencies = List.copyOf(Objects.requireNonNull(dependencies, "dependencies must not be null"));
        if (activeCleanupCount < 0) {
            throw new IllegalArgumentException("activeCleanupCount must be non-negative");
        }
        Objects.requireNonNull(lastTransitionAt, "lastTransitionAt must not be null");
    }
}

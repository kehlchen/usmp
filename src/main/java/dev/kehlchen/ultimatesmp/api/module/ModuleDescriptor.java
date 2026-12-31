package dev.kehlchen.ultimatesmp.api.module;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable metadata describing a runtime module and its dependency declarations.
 */
public record ModuleDescriptor(
        ModuleId id,
        String displayName,
        String version,
        List<ModuleDependency> dependencies
) {
    public ModuleDescriptor {
        Objects.requireNonNull(id, "Module id must not be null");
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Module displayName must not be null or blank");
        }
        if (version == null || version.isBlank()) {
            throw new IllegalArgumentException("Module version must not be null or blank");
        }
        Objects.requireNonNull(dependencies, "Module dependencies must not be null");

        List<ModuleDependency> copy = List.copyOf(dependencies);
        Set<ModuleId> seenTargets = new HashSet<>(copy.size());
        for (ModuleDependency dependency : copy) {
            Objects.requireNonNull(dependency, "Dependency entries must not be null");
            if (dependency.moduleId().equals(id)) {
                throw new IllegalArgumentException("Module '" + id + "' cannot depend on itself");
            }
            if (!seenTargets.add(dependency.moduleId())) {
                throw new IllegalArgumentException(
                        "Module '" + id + "' declares duplicate dependency on '" + dependency.moduleId() + "'");
            }
        }
        dependencies = copy;
    }

    /**
     * Creates a descriptor with zero or more dependencies.
     */
    public static ModuleDescriptor of(
            String id,
            String displayName,
            String version,
            ModuleDependency... dependencies
    ) {
        Objects.requireNonNull(dependencies, "dependencies array must not be null");
        List<ModuleDependency> list = new ArrayList<>(dependencies.length);
        for (ModuleDependency dependency : dependencies) {
            list.add(Objects.requireNonNull(dependency, "Dependency entries must not be null"));
        }
        return new ModuleDescriptor(ModuleId.of(id), displayName, version, list);
    }
}

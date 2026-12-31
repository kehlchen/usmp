package dev.kehlchen.ultimatesmp.core;

import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import java.util.Objects;

/**
 * Foundational core runtime module representing the active Ultimate SMP framework lifecycle.
 */
public final class CoreModule implements PluginModule {
    public static final ModuleId ID = ModuleId.of("core");

    private final ModuleDescriptor descriptor;

    public CoreModule(String pluginVersion) {
        if (pluginVersion == null || pluginVersion.isBlank()) {
            throw new IllegalArgumentException("pluginVersion must not be null or blank");
        }
        this.descriptor = ModuleDescriptor.of(ID.value(), "Core Foundation", Objects.requireNonNull(pluginVersion));
    }

    @Override
    public ModuleDescriptor descriptor() {
        return descriptor;
    }

    @Override
    public void onEnable(ModuleContext context) {
        context.logger().info("Core Foundation module active (version " + descriptor.version() + ").");
    }

    @Override
    public void onDisable(ModuleContext context) {
        context.logger().info("Core Foundation module disabled.");
    }
}

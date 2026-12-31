package dev.kehlchen.ultimatesmp;

import org.bukkit.plugin.java.JavaPlugin;

/**
 * Minimal bootstrap entry point for the development workspace.
 * Feature modules are intentionally not implemented in this starter file.
 */
public final class UltimateSMPPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        getLogger().info("UltimateSMP development scaffold enabled. Core systems are not implemented yet.");
    }

    @Override
    public void onDisable() {
        getLogger().info("UltimateSMP development scaffold disabled.");
    }
}

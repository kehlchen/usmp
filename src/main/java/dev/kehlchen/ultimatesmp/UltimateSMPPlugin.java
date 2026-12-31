package dev.kehlchen.ultimatesmp;

import dev.kehlchen.ultimatesmp.bootstrap.CoreBootstrap;
import java.time.Clock;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Paper plugin entry point delegating lifecycle orchestration to {@link CoreBootstrap}.
 */
public final class UltimateSMPPlugin extends JavaPlugin {
    private CoreBootstrap bootstrap;

    @Override
    public void onEnable() {
        this.bootstrap = new CoreBootstrap(
                getLogger(),
                getPluginMeta().getVersion(),
                () -> getServer().getPluginManager().disablePlugin(this),
                Clock.systemUTC());
        this.bootstrap.start();
    }

    @Override
    public void onDisable() {
        if (this.bootstrap != null) {
            this.bootstrap.stop();
            this.bootstrap = null;
        }
    }
}

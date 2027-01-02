package dev.kehlchen.ultimatesmp;

import dev.kehlchen.ultimatesmp.bootstrap.CoreBootstrap;
import dev.kehlchen.ultimatesmp.bootstrap.PersistenceStartup;
import dev.kehlchen.ultimatesmp.persistence.PersistenceModule;
import dev.kehlchen.ultimatesmp.persistence.PersistentDatabase;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfig;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfigException;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfigParser;
import dev.kehlchen.ultimatesmp.persistence.migration.CoreMigrations;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Paper plugin entry point delegating lifecycle orchestration to {@link CoreBootstrap}.
 */
public final class UltimateSMPPlugin extends JavaPlugin {
    private CoreBootstrap bootstrap;

    @Override
    public void onEnable() {
        StorageConfig storage;
        try {
            storage = loadStorageConfig();
        } catch (StorageConfigException ex) {
            getLogger().severe("UltimateSMP configuration error: " + ex.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        String version = getPluginMeta().getVersion();
        Path dataDirectory = getDataFolder().toPath();
        PersistenceModule persistence = new PersistenceModule(version, () -> PersistentDatabase.create(
                storage, dataDirectory, CoreMigrations.all(), Clock.systemUTC(), getLogger()));

        this.bootstrap = new CoreBootstrap(
                getLogger(),
                version,
                () -> getServer().getPluginManager().disablePlugin(this),
                Clock.systemUTC(),
                // No module requires persistence yet; gameplay modules are added to this list.
                new PersistenceStartup(
                        persistence, task -> getServer().getScheduler().runTask(this, task), List.of()));
        this.bootstrap.start();
    }

    @Override
    public void onDisable() {
        if (this.bootstrap != null) {
            this.bootstrap.stop();
            this.bootstrap = null;
        }
    }

    /**
     * Loads config.yml strictly. {@code getConfig()} is not used on purpose: it logs YAML errors and
     * carries on with defaults, which would silently switch a MySQL server to SQLite.
     */
    private StorageConfig loadStorageConfig() {
        saveDefaultConfig();
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(new File(getDataFolder(), "config.yml"));
        } catch (IOException ex) {
            throw new StorageConfigException("config.yml cannot be read (" + ex.getClass().getSimpleName() + ")");
        } catch (InvalidConfigurationException ex) {
            // Never log the parser message: it quotes the broken line, possibly the password.
            throw new StorageConfigException("config.yml is not valid YAML at "
                    + StorageConfigParser.yamlErrorLocation(ex.getMessage()));
        }
        return StorageConfigParser.parse(new YamlConfigSource(yaml), System::getenv);
    }
}

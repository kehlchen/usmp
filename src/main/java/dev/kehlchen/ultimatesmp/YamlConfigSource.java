package dev.kehlchen.ultimatesmp;

import dev.kehlchen.ultimatesmp.persistence.connection.ConfigSource;
import dev.kehlchen.ultimatesmp.persistence.connection.StorageConfigException;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/** Adapts a loaded Bukkit YAML file to the Bukkit-free {@link ConfigSource}. */
final class YamlConfigSource implements ConfigSource {
    private final YamlConfiguration yaml;

    YamlConfigSource(YamlConfiguration yaml) {
        this.yaml = yaml;
    }

    @Override
    public Object get(String path) {
        return yaml.get(path);
    }

    @Override
    public Set<String> storageKeys() {
        ConfigurationSection storage = yaml.getConfigurationSection("storage");
        Set<String> keys = new HashSet<>();
        if (storage == null) {
            if (yaml.get("storage") != null) {
                throw new StorageConfigException("storage must be a section, not a single value");
            }
            return keys;
        }
        for (String key : storage.getKeys(true)) {
            if (!storage.isConfigurationSection(key)) {
                keys.add("storage." + key);
            }
        }
        return keys;
    }
}

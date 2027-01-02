package dev.kehlchen.ultimatesmp.persistence.connection;

import java.util.Set;

/** Minimal view of a configuration file, so parsing does not depend on Bukkit. */
public interface ConfigSource {
    /** Raw value at a dot separated path, or null if absent. */
    Object get(String path);

    /** Every non-section path below "storage", including the "storage." prefix. */
    Set<String> storageKeys();
}

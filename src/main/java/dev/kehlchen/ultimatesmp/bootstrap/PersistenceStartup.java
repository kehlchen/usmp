package dev.kehlchen.ultimatesmp.bootstrap;

import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import dev.kehlchen.ultimatesmp.persistence.PersistenceModule;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executor;

/**
 * What {@link CoreBootstrap} needs to start persistence without blocking.
 *
 * @param serverThread     runs a task later on the server thread
 * @param dependentModules modules that require persistence; registered only once it is ready
 */
public record PersistenceStartup(
        PersistenceModule module, Executor serverThread, List<PluginModule> dependentModules) {
    public PersistenceStartup {
        Objects.requireNonNull(module, "module");
        Objects.requireNonNull(serverThread, "serverThread");
        dependentModules = List.copyOf(dependentModules);
    }
}

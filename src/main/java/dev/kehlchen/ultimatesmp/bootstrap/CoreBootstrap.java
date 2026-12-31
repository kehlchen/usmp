package dev.kehlchen.ultimatesmp.bootstrap;

import dev.kehlchen.ultimatesmp.api.module.ModuleDiagnostic;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import dev.kehlchen.ultimatesmp.core.CoreModule;
import dev.kehlchen.ultimatesmp.core.module.ModuleManager;
import dev.kehlchen.ultimatesmp.core.module.ModuleShutdownResult;
import dev.kehlchen.ultimatesmp.core.module.ModuleStartupResult;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Pure Java composition root coordinating Ultimate SMP core module startup and shutdown.
 *
 * <p>Paper-specific plugin entry points delegate here so lifecycle orchestration remains
 * decoupled from Bukkit/Paper runtime classes and fully testable with unit tests.
 */
public final class CoreBootstrap {
    private final Logger logger;
    private final ModuleManager moduleManager;
    private final Runnable disablePluginAction;
    private final List<PluginModule> initialModules;
    private boolean started;

    public CoreBootstrap(
            Logger logger,
            String pluginVersion,
            Runnable disablePluginAction,
            Clock clock
    ) {
        this(
                logger,
                new ModuleManager(logger, Objects.requireNonNull(clock, "clock must not be null")),
                disablePluginAction,
                List.of(new CoreModule(validateVersion(pluginVersion))));
    }

    CoreBootstrap(
            Logger logger,
            ModuleManager moduleManager,
            Runnable disablePluginAction,
            List<PluginModule> initialModules
    ) {
        this.logger = Objects.requireNonNull(logger, "logger must not be null");
        this.moduleManager = Objects.requireNonNull(moduleManager, "moduleManager must not be null");
        this.disablePluginAction = Objects.requireNonNull(disablePluginAction, "disablePluginAction must not be null");
        this.initialModules = List.copyOf(Objects.requireNonNull(initialModules, "initialModules must not be null"));
    }

    /**
     * Registers initial modules and starts the runtime module manager.
     *
     * <p>If registration, dependency validation, or module startup fails, any partial
     * registrations are rolled back via {@link ModuleManager#shutdownAll()} and the plugin
     * disable callback is invoked so the server never retains a partially initialized state.
     *
     * @return {@code true} if startup succeeded cleanly; {@code false} if startup rolled back
     */
    public boolean start() {
        if (started) {
            throw new IllegalStateException("CoreBootstrap has already been started");
        }
        started = true;

        try {
            for (PluginModule module : initialModules) {
                moduleManager.register(module);
            }
            ModuleStartupResult result = moduleManager.startAll();
            if (!result.isSuccess()) {
                logger.severe("UltimateSMP core startup failed for module(s): " + result.failedModules());
                safelyRollback();
                disablePluginAction.run();
                return false;
            }
            logger.info("UltimateSMP core foundation enabled (" + result.enabledModules().size()
                    + " module(s): " + result.enabledModules() + ").");
            return true;
        } catch (RuntimeException ex) {
            logger.log(Level.SEVERE, "UltimateSMP core startup aborted due to lifecycle/dependency error", ex);
            safelyRollback();
            disablePluginAction.run();
            return false;
        }
    }

    /**
     * Idempotently shuts down all managed modules in reverse dependency order.
     */
    public void stop() {
        if (!started) {
            return;
        }
        ModuleShutdownResult result = moduleManager.shutdownAll();
        if (!result.isClean()) {
            logger.severe("UltimateSMP core shutdown encountered errors: " + result.failedModules());
        } else {
            logger.info("UltimateSMP core foundation disabled cleanly ("
                    + result.disabledModules().size() + " disabled, "
                    + result.unloadedModules().size() + " unloaded).");
        }
    }

    /**
     * Returns immutable diagnostic snapshots for all registered modules.
     */
    public List<ModuleDiagnostic> diagnostics() {
        return moduleManager.diagnostics();
    }

    private void safelyRollback() {
        try {
            ModuleShutdownResult rollback = moduleManager.shutdownAll();
            if (!rollback.isClean()) {
                logger.severe("Errors occurred while rolling back failed startup: " + rollback.failedModules());
            }
        } catch (RuntimeException ex) {
            logger.log(Level.SEVERE, "Unexpected error while rolling back failed startup", ex);
        }
    }

    private static String validateVersion(String pluginVersion) {
        if (pluginVersion == null || pluginVersion.isBlank()) {
            throw new IllegalArgumentException("pluginVersion must not be null or blank");
        }
        return pluginVersion;
    }
}

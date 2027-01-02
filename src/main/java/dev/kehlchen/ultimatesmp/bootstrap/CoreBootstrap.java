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
import java.util.concurrent.CompletionException;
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
    private final PersistenceStartup persistence;
    private boolean started;
    /** Read by the database thread, written on the server thread. */
    private volatile boolean stopped;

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

    /** Like the four-argument constructor, then starts persistence asynchronously. */
    public CoreBootstrap(
            Logger logger,
            String pluginVersion,
            Runnable disablePluginAction,
            Clock clock,
            PersistenceStartup persistence
    ) {
        this(
                logger,
                new ModuleManager(logger, Objects.requireNonNull(clock, "clock must not be null")),
                disablePluginAction,
                List.of(new CoreModule(validateVersion(pluginVersion))),
                Objects.requireNonNull(persistence, "persistence must not be null"));
    }

    CoreBootstrap(
            Logger logger,
            ModuleManager moduleManager,
            Runnable disablePluginAction,
            List<PluginModule> initialModules
    ) {
        this(logger, moduleManager, disablePluginAction, initialModules, null);
    }

    CoreBootstrap(
            Logger logger,
            ModuleManager moduleManager,
            Runnable disablePluginAction,
            List<PluginModule> initialModules,
            PersistenceStartup persistence
    ) {
        this.persistence = persistence;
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
            if (persistence != null) {
                beginPersistenceStartup();
            }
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
        if (!started || stopped) {
            return;
        }
        stopped = true;
        ModuleShutdownResult result = moduleManager.shutdownAll();
        if (!result.isClean()) {
            logger.severe("UltimateSMP core shutdown encountered errors: " + result.failedModules());
        } else {
            logger.info("UltimateSMP core foundation disabled cleanly ("
                    + result.disabledModules().size() + " disabled, "
                    + result.unloadedModules().size() + " unloaded).");
        }
        if (persistence != null) {
            // Covers a database that is still starting and whose module is not registered yet.
            persistence.module().release();
        }
    }

    /**
     * Returns immutable diagnostic snapshots for all registered modules.
     */
    public List<ModuleDiagnostic> diagnostics() {
        return moduleManager.diagnostics();
    }

    private void beginPersistenceStartup() {
        logger.info("UltimateSMP is preparing persistence in the background.");
        persistence.module().prepare().whenComplete((ignored, failure) -> {
            try {
                persistence.serverThread().execute(() -> completePersistenceStartup(failure));
            } catch (RuntimeException ex) {
                // Paper refuses new tasks while a plugin is being disabled.
                if (!stopped) {
                    logger.log(Level.SEVERE, "Could not return to the server thread after database startup", ex);
                }
            }
        });
    }

    /** Runs on the server thread once the database is ready or has failed. */
    private void completePersistenceStartup(Throwable failure) {
        if (stopped) {
            return;
        }
        if (failure != null) {
            Throwable cause = failure instanceof CompletionException && failure.getCause() != null
                    ? failure.getCause()
                    : failure;
            logger.log(Level.SEVERE, "UltimateSMP could not start persistence: " + cause.getMessage(), cause);
            abortStartup();
            return;
        }
        try {
            moduleManager.register(persistence.module());
            for (PluginModule module : persistence.dependentModules()) {
                moduleManager.register(module);
            }
            ModuleStartupResult result = moduleManager.startAll();
            if (!result.isSuccess()) {
                logger.severe("UltimateSMP startup failed for module(s): " + result.failedModules());
                abortStartup();
                return;
            }
            logger.info("UltimateSMP persistence ready; enabled modules: " + result.enabledModules() + ".");
        } catch (RuntimeException ex) {
            logger.log(Level.SEVERE, "UltimateSMP startup aborted after database startup", ex);
            abortStartup();
        }
    }

    private void abortStartup() {
        stop();
        disablePluginAction.run();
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

package dev.kehlchen.ultimatesmp.bootstrap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDependency;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleDiagnostic;
import dev.kehlchen.ultimatesmp.api.module.ModuleState;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import dev.kehlchen.ultimatesmp.core.CoreModule;
import dev.kehlchen.ultimatesmp.core.module.ModuleManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class CoreBootstrapTest {
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-31T16:00:00Z"), ZoneOffset.UTC);

    private static Logger silentLogger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    @Test
    void startsCoreModuleAndStopsIdempotently() {
        AtomicBoolean disabledCallbackInvoked = new AtomicBoolean(false);
        CoreBootstrap bootstrap = new CoreBootstrap(
                silentLogger(),
                "0.1.0-SNAPSHOT",
                () -> disabledCallbackInvoked.set(true),
                FIXED_CLOCK);

        assertTrue(bootstrap.start());
        assertFalse(disabledCallbackInvoked.get());

        List<ModuleDiagnostic> active = bootstrap.diagnostics();
        assertEquals(1, active.size());
        assertEquals(CoreModule.ID, active.get(0).id());
        assertEquals(ModuleState.ENABLED, active.get(0).state());
        assertEquals("0.1.0-SNAPSHOT", active.get(0).version());

        assertThrows(IllegalStateException.class, bootstrap::start);

        bootstrap.stop();
        bootstrap.stop();
        assertEquals(ModuleState.UNLOADED, bootstrap.diagnostics().get(0).state());
    }

    @Test
    void stopBeforeStartIsSafeNoOp() {
        AtomicBoolean disabledCallbackInvoked = new AtomicBoolean(false);
        CoreBootstrap bootstrap = new CoreBootstrap(
                silentLogger(),
                "0.1.0-SNAPSHOT",
                () -> disabledCallbackInvoked.set(true),
                FIXED_CLOCK);

        bootstrap.stop();
        assertTrue(bootstrap.diagnostics().isEmpty());
        assertFalse(disabledCallbackInvoked.get());
    }

    @Test
    void rollsBackAndDisablesPluginWhenStartupFails() {
        Logger logger = silentLogger();
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK);
        AtomicBoolean firstCleanedUp = new AtomicBoolean(false);
        AtomicBoolean disabledCallbackInvoked = new AtomicBoolean(false);

        PluginModule healthy = new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("core", "Core", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerCleanup(() -> firstCleanedUp.set(true));
            }
        };
        PluginModule broken = new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("broken", "Broken", "1.0.0", ModuleDependency.required("core"));
            }

            @Override
            public void onEnable(ModuleContext context) {
                throw new IllegalStateException("fatal startup error");
            }
        };

        CoreBootstrap bootstrap = new CoreBootstrap(
                logger,
                manager,
                () -> disabledCallbackInvoked.set(true),
                List.of(healthy, broken));

        assertFalse(bootstrap.start());
        assertTrue(disabledCallbackInvoked.get(), "Disable callback must run on failed bootstrap");
        assertTrue(firstCleanedUp.get(), "Previously enabled modules must be rolled back on failed bootstrap");
        assertTrue(bootstrap.diagnostics().stream().allMatch(d -> d.state() == ModuleState.UNLOADED));
    }

    @Test
    void rollsBackAndDisablesPluginWhenDependencyValidationFails() {
        Logger logger = silentLogger();
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK);
        AtomicBoolean disabledCallbackInvoked = new AtomicBoolean(false);

        PluginModule invalid = new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("orphan", "Orphan", "1.0.0", ModuleDependency.required("missing"));
            }

            @Override
            public void onEnable(ModuleContext context) {
            }
        };

        CoreBootstrap bootstrap = new CoreBootstrap(
                logger,
                manager,
                () -> disabledCallbackInvoked.set(true),
                List.of(invalid));

        assertFalse(bootstrap.start());
        assertTrue(disabledCallbackInvoked.get());
        assertEquals(ModuleState.UNLOADED, bootstrap.diagnostics().get(0).state());
    }
}

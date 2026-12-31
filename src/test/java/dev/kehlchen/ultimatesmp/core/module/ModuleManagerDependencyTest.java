package dev.kehlchen.ultimatesmp.core.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDependency;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.ModuleState;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class ModuleManagerDependencyTest {
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC);

    private ModuleManager newManager() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return new ModuleManager(logger, FIXED_CLOCK);
    }

    @Test
    void rejectsDuplicateModuleIds() {
        ModuleManager manager = newManager();
        manager.register(module("core"));

        ModuleRegistrationException ex = assertThrows(
                ModuleRegistrationException.class,
                () -> manager.register(module("core")));
        assertTrue(ex.getMessage().contains("core"));
    }

    @Test
    void rejectsMissingRequiredDependencyBeforeAnyActivation() {
        ModuleManager manager = newManager();
        AtomicBoolean invoked = new AtomicBoolean(false);
        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("museum", "Museum", "1.0.0", ModuleDependency.required("persistence"));
            }

            @Override
            public void onLoad(ModuleContext context) {
                invoked.set(true);
            }

            @Override
            public void onEnable(ModuleContext context) {
                invoked.set(true);
            }
        });

        ModuleDependencyException ex = assertThrows(ModuleDependencyException.class, manager::startAll);
        assertTrue(ex.getMessage().contains("persistence"));
        assertFalse(invoked.get(), "No module should be loaded or enabled when dependency validation fails");
        assertEquals(ModuleState.REGISTERED, manager.getModuleState(ModuleId.of("museum")).orElseThrow());
    }

    @Test
    void allowsMissingOptionalDependency() {
        ModuleManager manager = newManager();
        AtomicBoolean optionalSeenEnabled = new AtomicBoolean(true);
        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("pvp", "PvP", "1.0.0", ModuleDependency.optional("activity"));
            }

            @Override
            public void onEnable(ModuleContext context) {
                optionalSeenEnabled.set(context.isModuleEnabled("activity"));
            }
        });

        ModuleStartupResult result = manager.startAll();
        assertTrue(result.isSuccess());
        assertFalse(optionalSeenEnabled.get());
        assertEquals(List.of(ModuleId.of("pvp")), result.enabledModules());
    }

    @Test
    void initializesPresentOptionalDependencyBeforeDependent() {
        ModuleManager manager = newManager();
        List<String> events = new ArrayList<>();
        AtomicBoolean activityEnabledWhenPvpRuns = new AtomicBoolean(false);

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("pvp", "PvP", "1.0.0", ModuleDependency.optional("activity"));
            }

            @Override
            public void onEnable(ModuleContext context) {
                events.add("enable:pvp");
                activityEnabledWhenPvpRuns.set(context.isModuleEnabled("activity"));
            }
        });
        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("activity", "Player Activity", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                events.add("enable:activity");
            }
        });

        ModuleStartupResult result = manager.startAll();
        assertTrue(result.isSuccess());
        assertTrue(activityEnabledWhenPvpRuns.get());
        assertEquals(List.of("enable:activity", "enable:pvp"), events);
    }

    @Test
    void rejectsDirectAndIndirectDependencyCyclesBeforeActivation() {
        ModuleManager manager = newManager();
        AtomicBoolean invoked = new AtomicBoolean(false);
        manager.register(recordingModule("alpha", invoked, ModuleDependency.required("beta")));
        manager.register(recordingModule("beta", invoked, ModuleDependency.required("gamma")));
        manager.register(recordingModule("gamma", invoked, ModuleDependency.optional("alpha")));

        ModuleDependencyException ex = assertThrows(ModuleDependencyException.class, manager::startAll);
        assertTrue(ex.getMessage().contains("->"));
        assertTrue(ex.getMessage().contains("alpha"));
        assertTrue(ex.getMessage().contains("beta"));
        assertTrue(ex.getMessage().contains("gamma"));
        assertFalse(invoked.get(), "Cycle detection must abort before activating any module");
    }

    @Test
    void producesDeterministicTopologicalOrderAcrossDiamondAndIndependentModules() {
        ModuleManager manager = newManager();
        List<String> enableOrder = new ArrayList<>();

        manager.register(orderTrackingModule("leaf", enableOrder,
                ModuleDependency.required("left"), ModuleDependency.required("right")));
        manager.register(orderTrackingModule("independent", enableOrder));
        manager.register(orderTrackingModule("right", enableOrder, ModuleDependency.required("core")));
        manager.register(orderTrackingModule("left", enableOrder, ModuleDependency.required("core")));
        manager.register(orderTrackingModule("core", enableOrder));

        ModuleStartupResult result = manager.startAll();
        assertTrue(result.isSuccess());
        // Independent (index 1) and core (index 4) have in-degree 0; independent was registered first.
        // Once core finishes, right (index 2) precedes left (index 3), and leaf runs last.
        assertEquals(
                List.of("independent", "core", "right", "left", "leaf"),
                enableOrder);
    }

    private static PluginModule module(String id, ModuleDependency... deps) {
        return new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(id, id, "1.0.0", deps);
            }

            @Override
            public void onEnable(ModuleContext context) {
            }
        };
    }

    private static PluginModule recordingModule(String id, AtomicBoolean invoked, ModuleDependency... deps) {
        return new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(id, id, "1.0.0", deps);
            }

            @Override
            public void onLoad(ModuleContext context) {
                invoked.set(true);
            }

            @Override
            public void onEnable(ModuleContext context) {
                invoked.set(true);
            }
        };
    }

    private static PluginModule orderTrackingModule(
            String id,
            List<String> enableOrder,
            ModuleDependency... deps
    ) {
        return new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(id, id, "1.0.0", deps);
            }

            @Override
            public void onEnable(ModuleContext context) {
                enableOrder.add(id);
            }
        };
    }
}

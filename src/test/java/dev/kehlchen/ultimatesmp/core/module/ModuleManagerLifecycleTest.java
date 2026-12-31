package dev.kehlchen.ultimatesmp.core.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDependency;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleDiagnostic;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.ModuleState;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class ModuleManagerLifecycleTest {
    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-31T15:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);

    private ModuleManager newManager() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return new ModuleManager(logger, FIXED_CLOCK);
    }

    @Test
    void executesFullLifecycleAndCleansResourcesInReverseOrder() {
        ModuleManager manager = newManager();
        List<String> events = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("core", "Core", "1.0.0");
            }

            @Override
            public void onLoad(ModuleContext context) {
                events.add("load:core");
                context.registerCleanup(() -> events.add("cleanup-load:core"));
            }

            @Override
            public void onEnable(ModuleContext context) {
                events.add("enable:core");
                context.registerCleanup(() -> events.add("cleanup-enable:core-1"));
                context.registerCleanup(() -> events.add("cleanup-enable:core-2"));
            }

            @Override
            public void onDisable(ModuleContext context) {
                events.add("disable:core");
            }

            @Override
            public void onUnload(ModuleContext context) {
                events.add("unload:core");
            }
        });

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("goals", "Goals", "1.0.0", ModuleDependency.required("core"));
            }

            @Override
            public void onLoad(ModuleContext context) {
                events.add("load:goals");
            }

            @Override
            public void onEnable(ModuleContext context) {
                events.add("enable:goals");
                context.registerCleanup(() -> events.add("cleanup-enable:goals"));
            }

            @Override
            public void onDisable(ModuleContext context) {
                events.add("disable:goals");
            }

            @Override
            public void onUnload(ModuleContext context) {
                events.add("unload:goals");
            }
        });

        ModuleStartupResult start = manager.startAll();
        assertTrue(start.isSuccess());
        assertEquals(ModuleState.ENABLED, manager.getModuleState(ModuleId.of("core")).orElseThrow());
        assertEquals(ModuleState.ENABLED, manager.getModuleState(ModuleId.of("goals")).orElseThrow());

        ModuleShutdownResult shutdown = manager.shutdownAll();
        assertTrue(shutdown.isClean());
        assertEquals(List.of(ModuleId.of("goals"), ModuleId.of("core")), shutdown.disabledModules());
        assertEquals(List.of(ModuleId.of("goals"), ModuleId.of("core")), shutdown.unloadedModules());
        assertEquals(ModuleState.UNLOADED, manager.getModuleState(ModuleId.of("core")).orElseThrow());
        assertEquals(ModuleState.UNLOADED, manager.getModuleState(ModuleId.of("goals")).orElseThrow());

        assertEquals(
                List.of(
                        "load:core",
                        "load:goals",
                        "enable:core",
                        "enable:goals",
                        "disable:goals",
                        "cleanup-enable:goals",
                        "disable:core",
                        "cleanup-enable:core-2",
                        "cleanup-enable:core-1",
                        "unload:goals",
                        "unload:core",
                        "cleanup-load:core"
                ),
                events);
    }

    @Test
    void failedEnableRollsBackPartialRegistrationsAndBlocksDependent() {
        ModuleManager manager = newManager();
        List<String> events = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("core", "Core", "1.0.0");
            }

            @Override
            public void onLoad(ModuleContext context) {
                events.add("load:core");
                context.registerCleanup(() -> events.add("cleanup-load:core"));
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerCleanup(() -> events.add("rollback-enable:core-1"));
                context.registerCleanup(() -> events.add("rollback-enable:core-2"));
                throw new IllegalStateException("boom during enable");
            }
        });

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("goals", "Goals", "1.0.0", ModuleDependency.required("core"));
            }

            @Override
            public void onEnable(ModuleContext context) {
                events.add("enable:goals");
            }
        });

        ModuleStartupResult result = manager.startAll();
        assertFalse(result.isSuccess());
        assertTrue(result.enabledModules().isEmpty());
        assertEquals(ModuleState.FAILED, manager.getModuleState(ModuleId.of("core")).orElseThrow());
        assertEquals(ModuleState.FAILED, manager.getModuleState(ModuleId.of("goals")).orElseThrow());
        assertEquals(
                List.of("load:core", "rollback-enable:core-2", "rollback-enable:core-1"),
                events);

        List<ModuleDiagnostic> diagnostics = manager.diagnostics();
        assertEquals(2, diagnostics.size());
        ModuleDiagnostic coreDiag = diagnostics.get(0);
        assertEquals(1, coreDiag.activeCleanupCount(), "Only load cleanup should remain until unload");
        assertNotNull(coreDiag.lastError());
        assertTrue(coreDiag.lastError().contains("boom during enable"));
        assertEquals(FIXED_INSTANT, coreDiag.lastTransitionAt());

        ModuleDiagnostic goalsDiag = diagnostics.get(1);
        assertNotNull(goalsDiag.lastError());
        assertTrue(goalsDiag.lastError().contains("core"));
    }

    @Test
    void failedLoadRollsBackLoadCleanupsAndSkipsEnable() {
        ModuleManager manager = newManager();
        List<String> events = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("broken", "Broken", "1.0.0");
            }

            @Override
            public void onLoad(ModuleContext context) {
                context.registerCleanup(() -> events.add("rollback-load:1"));
                throw new RuntimeException("load failure");
            }

            @Override
            public void onEnable(ModuleContext context) {
                events.add("should-not-enable");
            }

            @Override
            public void onUnload(ModuleContext context) {
                events.add("should-not-unload");
            }
        });

        ModuleStartupResult result = manager.startAll();
        assertFalse(result.isSuccess());
        assertEquals(List.of("rollback-load:1"), events);
        assertEquals(ModuleState.FAILED, manager.getModuleState(ModuleId.of("broken")).orElseThrow());

        ModuleShutdownResult shutdown = manager.shutdownAll();
        assertTrue(shutdown.isClean());
        assertEquals(List.of("rollback-load:1"), events, "onUnload must not run if onLoad never succeeded");
    }

    @Test
    void disableAndReEnableAreIdempotentAndDoNotDuplicateCleanups() {
        ModuleManager manager = newManager();
        AtomicInteger enableCount = new AtomicInteger();
        AtomicInteger disableCount = new AtomicInteger();
        AtomicInteger cleanupCount = new AtomicInteger();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("activity", "Activity", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                enableCount.incrementAndGet();
                context.registerCleanup(cleanupCount::incrementAndGet);
            }

            @Override
            public void onDisable(ModuleContext context) {
                disableCount.incrementAndGet();
            }
        });

        ModuleId activityId = ModuleId.of("activity");
        assertTrue(manager.startAll().isSuccess());
        assertEquals(1, enableCount.get());

        // Disabling twice only executes onDisable and cleanup once.
        manager.disableModule(activityId);
        manager.disableModule(activityId);
        assertEquals(ModuleState.DISABLED, manager.getModuleState(activityId).orElseThrow());
        assertEquals(1, disableCount.get());
        assertEquals(1, cleanupCount.get());

        // Re-enabling runs cleanly and registers a single fresh cleanup.
        manager.enableModule(activityId);
        assertEquals(ModuleState.ENABLED, manager.getModuleState(activityId).orElseThrow());
        assertEquals(2, enableCount.get());

        // Enabling while already enabled is a no-op.
        manager.enableModule(activityId);
        assertEquals(2, enableCount.get());

        manager.disableModule(activityId);
        assertEquals(2, disableCount.get());
        assertEquals(2, cleanupCount.get());
    }

    @Test
    void rejectsDisablingRequiredDependencyWhileDependentIsEnabled() {
        ModuleManager manager = newManager();
        manager.register(noopModule("core"));
        manager.register(noopModule("goals", ModuleDependency.required("core")));
        assertTrue(manager.startAll().isSuccess());

        ModuleDependencyException ex = assertThrows(
                ModuleDependencyException.class,
                () -> manager.disableModule(ModuleId.of("core")));
        assertTrue(ex.getMessage().contains("goals"));
        assertEquals(ModuleState.ENABLED, manager.getModuleState(ModuleId.of("core")).orElseThrow());
    }

    @Test
    void shutdownContinuesCleanupWhenModuleDisableAndCleanupThrow() {
        ModuleManager manager = newManager();
        List<String> cleanups = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("core", "Core", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerCleanup(() -> cleanups.add("core-cleanup"));
            }

            @Override
            public void onDisable(ModuleContext context) {
                cleanups.add("core-disable");
            }
        });

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("faulty", "Faulty", "1.0.0", ModuleDependency.required("core"));
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerCleanup(() -> cleanups.add("faulty-cleanup-1"));
                context.registerCleanup(() -> {
                    cleanups.add("faulty-cleanup-2-throws");
                    throw new IllegalStateException("cleanup boom");
                });
            }

            @Override
            public void onDisable(ModuleContext context) {
                throw new IllegalStateException("disable boom");
            }
        });

        assertTrue(manager.startAll().isSuccess());

        ModuleShutdownResult shutdown = manager.shutdownAll();
        assertFalse(shutdown.isClean());
        assertTrue(shutdown.failedModules().containsKey(ModuleId.of("faulty")));
        assertEquals(
                List.of("faulty-cleanup-2-throws", "faulty-cleanup-1", "core-disable", "core-cleanup"),
                cleanups);
        assertEquals(ModuleState.UNLOADED, manager.getModuleState(ModuleId.of("core")).orElseThrow());
        assertEquals(ModuleState.UNLOADED, manager.getModuleState(ModuleId.of("faulty")).orElseThrow());

        // Second shutdown is completely idempotent.
        ModuleShutdownResult secondShutdown = manager.shutdownAll();
        assertTrue(secondShutdown.isClean());
        assertTrue(secondShutdown.disabledModules().isEmpty());
        assertTrue(secondShutdown.unloadedModules().isEmpty());
    }

    @Test
    void rejectsReentrantLifecycleCallsAndStaleContextUse() {
        ModuleManager manager = newManager();
        List<ModuleContext> leakedContext = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("reentrant", "Reentrant", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                leakedContext.add(context);
                assertThrows(ModuleLifecycleException.class, () -> manager.register(noopModule("extra")));
                assertThrows(ModuleLifecycleException.class, manager::shutdownAll);
            }
        });

        ModuleStartupResult result = manager.startAll();
        assertTrue(result.isSuccess());
        assertNull(manager.diagnostics().get(0).lastError());

        assertThrows(
                IllegalStateException.class,
                () -> leakedContext.get(0).registerCleanup(() -> {}));
    }

    @Test
    void rejectsReentrantLifecycleCallsFromCleanupCallbacks() {
        ModuleManager manager = newManager();
        List<String> events = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("core", "Core", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerCleanup(() -> events.add("core-cleanup"));
            }
        });

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("reentrant-cleanup", "Reentrant Cleanup", "1.0.0",
                        ModuleDependency.required("core"));
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerCleanup(() -> events.add("first-cleanup"));
                context.registerCleanup(() -> {
                    events.add("reentrant-cleanup-attempt");
                    manager.shutdownAll();
                });
            }
        });

        assertTrue(manager.startAll().isSuccess());

        ModuleShutdownResult shutdown = manager.shutdownAll();
        assertFalse(shutdown.isClean());
        ModuleId faultyId = ModuleId.of("reentrant-cleanup");
        assertTrue(shutdown.failedModules().containsKey(faultyId));
        assertTrue(shutdown.failedModules().get(faultyId).contains("ModuleLifecycleException"));
        assertEquals(List.of("reentrant-cleanup-attempt", "first-cleanup", "core-cleanup"), events);
        assertEquals(ModuleState.UNLOADED, manager.getModuleState(ModuleId.of("core")).orElseThrow());
        assertEquals(ModuleState.UNLOADED, manager.getModuleState(faultyId).orElseThrow());
    }

    @Test
    void rejectsReentrantLifecycleCallsDuringEnableFailureRollback() {
        ModuleManager manager = newManager();
        List<String> events = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("rollback-reentrant", "Rollback Reentrant", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerCleanup(() -> events.add("earlier-cleanup"));
                context.registerCleanup(() -> {
                    events.add("rollback-reentrant-attempt");
                    assertThrows(ModuleLifecycleException.class, manager::shutdownAll);
                });
                throw new IllegalStateException("enable failure");
            }
        });

        ModuleStartupResult result = manager.startAll();
        assertFalse(result.isSuccess());
        assertEquals(List.of("rollback-reentrant-attempt", "earlier-cleanup"), events);
        assertEquals(ModuleState.FAILED, manager.getModuleState(ModuleId.of("rollback-reentrant")).orElseThrow());
    }

    private static PluginModule noopModule(String id, ModuleDependency... deps) {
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
}

package dev.kehlchen.ultimatesmp.core.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.event.DomainEvent;
import dev.kehlchen.ultimatesmp.api.event.ReentrantOperationException;
import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.ModuleState;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
import dev.kehlchen.ultimatesmp.api.service.ServiceNotFoundException;
import dev.kehlchen.ultimatesmp.core.event.DefaultEventDispatcher;
import dev.kehlchen.ultimatesmp.core.runtime.ReentrancyGuard;
import dev.kehlchen.ultimatesmp.core.service.DefaultServiceRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class ModuleServiceEventLifecycleTest {
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-31T19:00:00Z"), ZoneOffset.UTC);
    private static final ModuleId MODULE_ID = ModuleId.of("provider");
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-31T19:00:00Z");

    private interface GreetingService {
        String greeting();
    }

    private record Greeting(String greeting) implements GreetingService {
    }

    private record TestEvent(String name, Instant occurredAt) implements DomainEvent {
    }

    private static Logger silentLogger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    private static TestEvent event(String name) {
        return new TestEvent(name, OCCURRED_AT);
    }

    @Test
    void enableRegistersServicesAndSubscriptionsAndCleanupRemovesThem() {
        Logger logger = silentLogger();
        ReentrancyGuard guard = new ReentrancyGuard();
        DefaultServiceRegistry registry = new DefaultServiceRegistry(guard);
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger, guard);
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK, registry, dispatcher);
        AtomicInteger enableCount = new AtomicInteger();
        AtomicInteger eventCalls = new AtomicInteger();
        List<ModuleContext> leakedContexts = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Provider", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                leakedContexts.add(context);
                enableCount.incrementAndGet();
                Greeting service = new Greeting("hello-" + enableCount.get());
                context.registerService(GreetingService.class, service);
                assertSame(service, context.requireService(GreetingService.class));
                context.subscribe(TestEvent.class, event -> eventCalls.incrementAndGet());
            }
        });

        assertTrue(manager.startAll().isSuccess());
        assertTrue(registry.isRegistered(GreetingService.class));
        assertEquals("hello-1", registry.require(GreetingService.class).greeting());
        assertEquals(1, dispatcher.dispatch(event("one")).listenerCount());
        assertEquals(1, eventCalls.get());

        manager.disableModule(MODULE_ID);
        assertEquals(ModuleState.DISABLED, manager.getModuleState(MODULE_ID).orElseThrow());
        assertFalse(registry.isRegistered(GreetingService.class));
        assertThrows(ServiceNotFoundException.class, () -> registry.require(GreetingService.class));
        assertEquals(0, dispatcher.dispatch(event("after-disable")).listenerCount());
        assertEquals(1, eventCalls.get());

        manager.enableModule(MODULE_ID);
        assertTrue(registry.isRegistered(GreetingService.class));
        assertEquals("hello-2", registry.require(GreetingService.class).greeting());
        assertEquals(1, dispatcher.dispatch(event("reenabled")).listenerCount());
        assertEquals(2, eventCalls.get());

        assertThrows(IllegalStateException.class,
                () -> leakedContexts.get(0).requireService(GreetingService.class));
        assertThrows(IllegalStateException.class,
                () -> leakedContexts.get(0).publish(event("stale")));
        assertThrows(IllegalStateException.class,
                () -> leakedContexts.get(0).registerService(
                        GreetingService.class, new Greeting("stale")));

        manager.shutdownAll();
        assertFalse(registry.isRegistered(GreetingService.class));
        assertThrows(ServiceNotFoundException.class, () -> registry.require(GreetingService.class));
        assertEquals(0, dispatcher.dispatch(event("after-unload")).listenerCount());
        assertEquals(2, eventCalls.get());
        assertEquals(ModuleState.UNLOADED, manager.getModuleState(MODULE_ID).orElseThrow());
    }

    @Test
    void failedEnableRollsBackServicesAndSubscriptions() {
        Logger logger = silentLogger();
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger);
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK, registry, dispatcher);

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("broken", "Broken", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerService(GreetingService.class, new Greeting("broken"));
                context.subscribe(TestEvent.class, event -> {
                    throw new IllegalStateException("should not be active");
                });
                throw new IllegalStateException("enable boom");
            }
        });

        ModuleStartupResult result = manager.startAll();
        assertFalse(result.isSuccess());
        assertFalse(registry.isRegistered(GreetingService.class));
        assertTrue(registry.find(GreetingService.class).isEmpty());
        assertEquals(0, dispatcher.dispatch(event("after-failed-enable")).listenerCount());
        assertEquals(ModuleState.FAILED, manager.getModuleState(ModuleId.of("broken")).orElseThrow());
    }

    @Test
    void unloadRemovesOwnedRegistrationsMadeThroughInjectedRuntime() {
        Logger logger = silentLogger();
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger);
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK, registry, dispatcher);
        AtomicInteger calls = new AtomicInteger();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("direct-owner", "Direct Owner", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                registry.register(ModuleId.of("direct-owner"), GreetingService.class, new Greeting("direct"));
                dispatcher.subscribe(ModuleId.of("direct-owner"), TestEvent.class,
                        event -> calls.incrementAndGet());
            }
        });

        assertTrue(manager.startAll().isSuccess());
        assertTrue(registry.isRegistered(GreetingService.class));
        assertEquals(1, dispatcher.dispatch(event("before")).listenerCount());

        manager.shutdownAll();

        assertFalse(registry.isRegistered(GreetingService.class));
        assertEquals(0, dispatcher.dispatch(event("after")).listenerCount());
        assertEquals(1, calls.get());
    }

    @Test
    void rejectsLifecycleTransitionsDuringEventDispatchBeforeCleanup() {
        Logger logger = silentLogger();
        ReentrancyGuard guard = new ReentrancyGuard();
        DefaultServiceRegistry registry = new DefaultServiceRegistry(guard);
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger, guard);
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK, registry, dispatcher);
        AtomicInteger listenAttempts = new AtomicInteger();
        AtomicInteger disableCalls = new AtomicInteger();
        List<Throwable> rejected = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Provider", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerService(GreetingService.class, new Greeting("active"));
                context.subscribe(TestEvent.class, event -> {
                    listenAttempts.incrementAndGet();
                    assertTrue(dispatcher.isDispatching());
                    try {
                        manager.disableModule(MODULE_ID);
                    } catch (Throwable failure) {
                        rejected.add(failure);
                    }
                    try {
                        manager.shutdownAll();
                    } catch (Throwable failure) {
                        rejected.add(failure);
                    }
                    assertTrue(registry.isRegistered(GreetingService.class));
                });
            }

            @Override
            public void onDisable(ModuleContext context) {
                disableCalls.incrementAndGet();
            }
        });

        assertTrue(manager.startAll().isSuccess());
        assertTrue(dispatcher.dispatch(event("trigger")).isSuccessful());

        assertEquals(2, rejected.size());
        assertTrue(rejected.stream().allMatch(ReentrantOperationException.class::isInstance));
        assertEquals(ModuleState.ENABLED, manager.getModuleState(MODULE_ID).orElseThrow());
        assertTrue(registry.isRegistered(GreetingService.class));
        assertEquals("active", registry.require(GreetingService.class).greeting());
        assertEquals(0, disableCalls.get());
        assertFalse(dispatcher.isDispatching());

        assertEquals(1, dispatcher.dispatch(event("still-active")).listenerCount());
        assertEquals(2, listenAttempts.get());

        manager.disableModule(MODULE_ID);
        assertEquals(1, disableCalls.get());
        assertFalse(registry.isRegistered(GreetingService.class));
        assertEquals(0, dispatcher.dispatch(event("after-disable")).listenerCount());
        assertEquals(2, listenAttempts.get());
    }

    @Test
    void cleanupOnAnotherThreadDoesNotDeadlockWithListenerCallingModuleManager() throws Exception {
        Logger logger = silentLogger();
        ReentrancyGuard guard = new ReentrancyGuard();
        DefaultServiceRegistry registry = new DefaultServiceRegistry(guard);
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger, guard);
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK, registry, dispatcher);
        CountDownLatch enteredListener = new CountDownLatch(1);
        CountDownLatch enteredDisableCallback = new CountDownLatch(1);
        AtomicBoolean moduleStillEnabledFromListener = new AtomicBoolean(true);

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Provider", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerService(GreetingService.class, new Greeting("active"));
                context.subscribe(TestEvent.class, event -> {
                    enteredListener.countDown();
                    if (!enteredDisableCallback.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("disable callback was not reached");
                    }
                    moduleStillEnabledFromListener.set(manager.isModuleEnabled(MODULE_ID));
                });
            }

            @Override
            public void onDisable(ModuleContext context) {
                enteredDisableCallback.countDown();
            }
        });

        assertTrue(manager.startAll().isSuccess());

        ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "module-event-deadlock-test");
            thread.setDaemon(true);
            return thread;
        });
        try {
            Future<?> dispatchFuture = executor.submit(() -> dispatcher.dispatch(event("concurrent")));
            assertTrue(enteredListener.await(5, TimeUnit.SECONDS));
            Future<?> disableFuture = executor.submit(() -> manager.disableModule(MODULE_ID));

            dispatchFuture.get(5, TimeUnit.SECONDS);
            disableFuture.get(5, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }

        assertFalse(moduleStillEnabledFromListener.get());
        assertEquals(ModuleState.DISABLED, manager.getModuleState(MODULE_ID).orElseThrow());
        assertFalse(registry.isRegistered(GreetingService.class));
        assertEquals(0, dispatcher.dispatch(event("after-disable")).listenerCount());
    }

    @Test
    void registrationAndSubscriptionRequireEnableLifecyclePhase() {
        Logger logger = silentLogger();
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger);
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK, registry, dispatcher);
        List<String> events = new ArrayList<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of("phase-limited", "Phase Limited", "1.0.0");
            }

            @Override
            public void onLoad(ModuleContext context) {
                assertThrows(IllegalStateException.class,
                        () -> context.registerService(GreetingService.class, new Greeting("load")));
                assertThrows(IllegalStateException.class,
                        () -> context.subscribe(TestEvent.class, event -> events.add("load")));
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.registerService(GreetingService.class, new Greeting("enable"));
                context.subscribe(TestEvent.class, event -> events.add("enable"));
                assertEquals("enable", context.requireService(GreetingService.class).greeting());
            }

            @Override
            public void onDisable(ModuleContext context) {
                assertEquals("enable", context.requireService(GreetingService.class).greeting());
                assertThrows(IllegalStateException.class,
                        () -> context.registerService(GreetingService.class, new Greeting("disable")));
                assertThrows(IllegalStateException.class,
                        () -> context.subscribe(TestEvent.class, event -> events.add("disable")));
            }

            @Override
            public void onUnload(ModuleContext context) {
                assertThrows(IllegalStateException.class,
                        () -> context.registerService(GreetingService.class, new Greeting("unload")));
                assertThrows(IllegalStateException.class,
                        () -> context.subscribe(TestEvent.class, event -> events.add("unload")));
            }
        });

        assertTrue(manager.startAll().isSuccess());
        assertEquals(1, dispatcher.dispatch(event("enabled")).listenerCount());
        manager.shutdownAll();
        assertTrue(events.equals(List.of("enable")));
    }
}

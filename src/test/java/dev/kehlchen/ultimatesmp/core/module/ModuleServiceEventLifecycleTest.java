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
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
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
    void lifecyclePublishDoesNotDeadlockWithConcurrentDispatchListenerQuery() throws Exception {
        Logger logger = silentLogger();
        ReentrancyGuard guard = new ReentrancyGuard();
        DefaultServiceRegistry registry = new DefaultServiceRegistry(guard);
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger, guard);
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK, registry, dispatcher);
        CountDownLatch outerListenerStarted = new CountDownLatch(1);
        CountDownLatch lifecyclePublishStarted = new CountDownLatch(1);
        CountDownLatch listenerQueryCompleted = new CountDownLatch(1);
        AtomicBoolean moduleEnabledObserved = new AtomicBoolean(false);
        AtomicBoolean managerQueryBlocked = new AtomicBoolean(false);
        AtomicInteger lifecycleEventCalls = new AtomicInteger();

        ExecutorService queryExecutor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "module-manager-query-test");
            thread.setDaemon(true);
            return thread;
        });

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Provider", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.subscribe(TestEvent.class, event -> {
                    if ("outer".equals(event.name())) {
                        outerListenerStarted.countDown();
                        if (!lifecyclePublishStarted.await(5, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Lifecycle publish was not started");
                        }

                        Future<Boolean> query = queryExecutor.submit(() -> manager.isModuleEnabled(MODULE_ID));
                        try {
                            moduleEnabledObserved.set(query.get(1, TimeUnit.SECONDS));
                        } catch (TimeoutException timeout) {
                            managerQueryBlocked.set(true);
                        } finally {
                            listenerQueryCompleted.countDown();
                        }
                    } else if ("from-disable".equals(event.name())) {
                        lifecycleEventCalls.incrementAndGet();
                    }
                });
            }

            @Override
            public void onDisable(ModuleContext context) {
                lifecyclePublishStarted.countDown();
                context.publish(event("from-disable"));
            }
        });

        assertTrue(manager.startAll().isSuccess());

        ExecutorService executor = Executors.newFixedThreadPool(2, runnable -> {
            Thread thread = new Thread(runnable, "module-lifecycle-publish-test");
            thread.setDaemon(true);
            return thread;
        });
        try {
            Future<?> dispatchFuture = executor.submit(() -> dispatcher.dispatch(event("outer")));
            assertTrue(outerListenerStarted.await(5, TimeUnit.SECONDS));

            Future<?> disableFuture = executor.submit(() -> manager.disableModule(MODULE_ID));
            assertTrue(listenerQueryCompleted.await(5, TimeUnit.SECONDS),
                    "A synchronous lifecycle publish must not hold the manager state lock");

            dispatchFuture.get(5, TimeUnit.SECONDS);
            disableFuture.get(5, TimeUnit.SECONDS);

            assertFalse(managerQueryBlocked.get(),
                    "A listener querying ModuleManager must not block behind a lifecycle publish");
            assertTrue(moduleEnabledObserved.get(),
                    "The module remains enabled until its onDisable callback completes");
            assertEquals(1, lifecycleEventCalls.get());
            assertFalse(manager.isModuleEnabled(MODULE_ID));
            assertFalse(registry.isRegistered(GreetingService.class));
        } finally {
            executor.shutdownNow();
            queryExecutor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
            assertTrue(queryExecutor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void deactivatedContextRejectsServiceRegistrationFromRetainedWorkerThread() throws Exception {
        Logger logger = silentLogger();
        DefaultServiceRegistry registry = new DefaultServiceRegistry();
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger);
        ModuleManager manager = new ModuleManager(logger, FIXED_CLOCK, registry, dispatcher);
        CountDownLatch allowLateRegistration = new CountDownLatch(1);
        CountDownLatch workerFinished = new CountDownLatch(1);
        AtomicReference<Throwable> workerFailure = new AtomicReference<>();

        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Provider", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                Thread worker = new Thread(() -> {
                    try {
                        if (!allowLateRegistration.await(5, TimeUnit.SECONDS)) {
                            workerFailure.set(new IllegalStateException("Late registration was not released"));
                            return;
                        }
                        context.registerService(GreetingService.class, new Greeting("too-late"));
                    } catch (Throwable failure) {
                        workerFailure.set(failure);
                    } finally {
                        workerFinished.countDown();
                    }
                }, "retained-module-context-test");
                worker.setDaemon(true);
                worker.start();
            }
        });

        assertTrue(manager.startAll().isSuccess());
        manager.disableModule(MODULE_ID);
        allowLateRegistration.countDown();

        assertTrue(workerFinished.await(5, TimeUnit.SECONDS));
        assertTrue(workerFailure.get() instanceof IllegalStateException,
                "A retained context must reject registration from a worker after its callback ends");
        assertFalse(registry.isRegistered(GreetingService.class));
        assertEquals(ModuleState.DISABLED, manager.getModuleState(MODULE_ID).orElseThrow());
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

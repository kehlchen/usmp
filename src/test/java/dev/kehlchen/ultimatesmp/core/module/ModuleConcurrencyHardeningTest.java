package dev.kehlchen.ultimatesmp.core.module;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.event.DispatchResult;
import dev.kehlchen.ultimatesmp.api.event.DomainEvent;
import dev.kehlchen.ultimatesmp.api.event.EventSubscription;
import dev.kehlchen.ultimatesmp.api.event.ReentrantOperationException;
import dev.kehlchen.ultimatesmp.api.module.ModuleContext;
import dev.kehlchen.ultimatesmp.api.module.ModuleDescriptor;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.api.module.ModuleState;
import dev.kehlchen.ultimatesmp.api.module.PluginModule;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Regression tests for lifecycle/dispatch lock ownership.
 *
 * <p>Potential deadlocks are probed by running the second party on a helper thread with a bounded
 * wait. A regression therefore fails an assertion instead of hanging the build, and no test
 * depends on sleeping or on scheduling luck.
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ModuleConcurrencyHardeningTest {
    private static final ModuleId MODULE_ID = ModuleId.of("provider");
    private static final Instant NOW = Instant.parse("2026-12-31T19:00:00Z");
    /** Upper bound for steps that must succeed; only reached when something is broken. */
    private static final long WAIT_SECONDS = 5;

    private final ExecutorService helpers = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "concurrency-hardening-test");
        thread.setDaemon(true);
        return thread;
    });
    private final Logger logger = silentLogger();
    private final ReentrancyGuard guard = new ReentrancyGuard();
    private final DefaultServiceRegistry registry = new DefaultServiceRegistry(guard);
    private final DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger, guard);
    private final ModuleManager manager = new ModuleManager(
            logger, Clock.fixed(NOW, ZoneOffset.UTC), registry, dispatcher);

    private record TestEvent(String name, Instant occurredAt) implements DomainEvent {
    }

    private static Logger silentLogger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    private static TestEvent event(String name) {
        return new TestEvent(name, NOW);
    }

    @AfterEach
    void stopHelpers() throws InterruptedException {
        helpers.shutdownNow();
        assertTrue(helpers.awaitTermination(WAIT_SECONDS, TimeUnit.SECONDS));
    }

    private void registerModule(Consumer<ModuleContext> onEnable) {
        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Provider", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                onEnable.accept(context);
            }
        });
    }

    /** Runs {@code call} on another thread and reports whether it returned within the wait bound. */
    private boolean completesOnOtherThread(Runnable call) {
        Future<?> future = helpers.submit(call);
        try {
            future.get(WAIT_SECONDS, TimeUnit.SECONDS);
            return true;
        } catch (java.util.concurrent.TimeoutException blocked) {
            return false;
        } catch (Exception unexpected) {
            throw new AssertionError(unexpected);
        }
    }

    @Test
    void contextPublishDoesNotHoldContextMonitorWhileListenersRun() {
        AtomicReference<Boolean> completed = new AtomicReference<>();
        registerModule(context -> {
            context.subscribe(TestEvent.class,
                    ignored -> completed.set(completesOnOtherThread(
                            () -> context.findService(Runnable.class))));
            context.publish(event("from-enable"));
        });

        assertTrue(manager.startAll().isSuccess());

        assertEquals(Boolean.TRUE, completed.get(),
                "A listener must be able to use the publishing context from another thread");
    }

    @Test
    void cleanupResourcesRunWithoutManagerStateLockOnDisable() {
        AtomicReference<Boolean> completed = new AtomicReference<>();
        registerModule(context -> context.registerCleanup(
                () -> completed.set(completesOnOtherThread(() -> manager.isModuleEnabled(MODULE_ID)))));

        manager.startAll();
        manager.disableModule(MODULE_ID);

        assertEquals(Boolean.TRUE, completed.get(),
                "Cleanup may wait for a worker that queries ModuleManager");
    }

    @Test
    void cleanupResourcesRunWithoutManagerStateLockAfterFailedEnable() {
        AtomicReference<Boolean> completed = new AtomicReference<>();
        registerModule(context -> {
            context.registerCleanup(
                    () -> completed.set(completesOnOtherThread(() -> manager.diagnostics())));
            throw new IllegalStateException("enable boom");
        });

        assertFalse(manager.startAll().isSuccess());

        assertEquals(Boolean.TRUE, completed.get());
        assertEquals(ModuleState.FAILED, manager.getModuleState(MODULE_ID).orElseThrow());
    }

    @Test
    void cleanupResourcesRunWithoutManagerStateLockOnUnload() {
        AtomicReference<Boolean> completed = new AtomicReference<>();
        manager.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Provider", "1.0.0");
            }

            @Override
            public void onLoad(ModuleContext context) {
                context.registerCleanup(() -> completed.set(
                        completesOnOtherThread(() -> manager.isModuleEnabled(MODULE_ID))));
            }

            @Override
            public void onEnable(ModuleContext context) {
                // Nothing to enable: this test only covers load-phase resources.
            }
        });

        manager.startAll();
        assertTrue(manager.shutdownAll().isClean());

        assertEquals(Boolean.TRUE, completed.get());
    }

    @Test
    void registrationsAreRevokedBeforeModuleResourcesClose() {
        AtomicReference<EventSubscription> subscription = new AtomicReference<>();
        AtomicReference<Boolean> subscribedDuringClose = new AtomicReference<>();
        AtomicReference<Boolean> servedDuringClose = new AtomicReference<>();
        registerModule(context -> {
            subscription.set(context.subscribe(TestEvent.class, ignored -> {}));
            context.registerService(Runnable.class, () -> {});
            // Registered last, therefore closed first by the reverse-order cleanup.
            context.registerCleanup(() -> {
                subscribedDuringClose.set(subscription.get().isActive());
                servedDuringClose.set(registry.isRegistered(Runnable.class));
            });
        });

        manager.startAll();
        manager.disableModule(MODULE_ID);

        assertEquals(Boolean.FALSE, subscribedDuringClose.get(),
                "No invocation may be claimed once the resources behind it are closing");
        assertEquals(Boolean.FALSE, servedDuringClose.get());
    }

    @Test
    void separateGuardsStillRejectContextServiceRegistrationDuringDispatch() {
        DefaultServiceRegistry ownGuardRegistry = new DefaultServiceRegistry();
        DefaultEventDispatcher ownGuardDispatcher = new DefaultEventDispatcher(logger);
        ModuleManager separate = new ModuleManager(
                logger, Clock.fixed(NOW, ZoneOffset.UTC), ownGuardRegistry, ownGuardDispatcher);
        AtomicReference<DispatchResult> result = new AtomicReference<>();
        separate.register(new PluginModule() {
            @Override
            public ModuleDescriptor descriptor() {
                return ModuleDescriptor.of(MODULE_ID.value(), "Provider", "1.0.0");
            }

            @Override
            public void onEnable(ModuleContext context) {
                context.subscribe(TestEvent.class,
                        ignored -> context.registerService(Runnable.class, () -> {}));
                result.set(context.publish(event("from-enable")));
            }
        });

        assertTrue(separate.startAll().isSuccess());

        assertEquals(1, result.get().failures().size());
        assertInstanceOf(ReentrantOperationException.class, result.get().failures().get(0).cause());
        assertFalse(ownGuardRegistry.isRegistered(Runnable.class));
    }

    @Test
    void disableDuringDispatchDoesNotWaitAndSkipsUnclaimedListeners() throws Exception {
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        AtomicInteger firstFinished = new AtomicInteger();
        AtomicInteger secondCalls = new AtomicInteger();
        AtomicReference<Boolean> enabledSeenAfterCleanup = new AtomicReference<>();
        registerModule(context -> {
            context.subscribe(TestEvent.class, ignored -> {
                firstStarted.countDown();
                assertTrue(releaseFirst.await(WAIT_SECONDS, TimeUnit.SECONDS));
                // Listener calls back into the manager after cleanup has already completed.
                enabledSeenAfterCleanup.set(manager.isModuleEnabled(MODULE_ID));
                firstFinished.incrementAndGet();
            });
            context.subscribe(TestEvent.class, ignored -> secondCalls.incrementAndGet());
        });
        manager.startAll();

        try {
            Future<DispatchResult> dispatch = helpers.submit(() -> dispatcher.dispatch(event("go")));
            assertTrue(firstStarted.await(WAIT_SECONDS, TimeUnit.SECONDS));

            helpers.submit(() -> manager.disableModule(MODULE_ID)).get(WAIT_SECONDS, TimeUnit.SECONDS);
            assertEquals(ModuleState.DISABLED, manager.getModuleState(MODULE_ID).orElseThrow());
            assertEquals(0, firstFinished.get(), "Cleanup must not wait for the claimed invocation");

            releaseFirst.countDown();
            DispatchResult result = dispatch.get(WAIT_SECONDS, TimeUnit.SECONDS);

            assertTrue(result.isSuccessful());
            assertEquals(1, result.listenerCount());
            assertEquals(1, firstFinished.get());
            assertEquals(0, secondCalls.get());
            assertEquals(Boolean.FALSE, enabledSeenAfterCleanup.get());
        } finally {
            releaseFirst.countDown();
        }
    }

    @Test
    void listenersCannotUnloadThroughAnyLifecycleEntryPoint() {
        List<Throwable> rejected = new ArrayList<>();
        registerModule(context -> context.subscribe(TestEvent.class, ignored -> {
            for (Runnable transition : List.<Runnable>of(
                    () -> manager.disableModule(MODULE_ID),
                    () -> manager.enableModule(MODULE_ID),
                    manager::shutdownAll,
                    manager::startAll)) {
                rejected.add(assertThrows(ReentrantOperationException.class, transition::run));
            }
        }));
        manager.startAll();

        assertTrue(dispatcher.dispatch(event("go")).isSuccessful());

        assertEquals(4, rejected.size());
        assertEquals(ModuleState.ENABLED, manager.getModuleState(MODULE_ID).orElseThrow());
        assertEquals(1, dispatcher.dispatch(event("again")).listenerCount());
    }
}

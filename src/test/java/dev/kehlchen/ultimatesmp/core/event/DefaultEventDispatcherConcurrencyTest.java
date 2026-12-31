package dev.kehlchen.ultimatesmp.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.event.DispatchResult;
import dev.kehlchen.ultimatesmp.api.event.DomainEvent;
import dev.kehlchen.ultimatesmp.api.event.EventSubscription;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Both orderings of "claim invocation" versus "remove subscription", for direct removal and for
 * owner cleanup. A gate listener pauses the dispatch at a known position to force each ordering.
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class DefaultEventDispatcherConcurrencyTest {
    private static final ModuleId GATE_OWNER = ModuleId.of("gate");
    private static final ModuleId TARGET_OWNER = ModuleId.of("target");
    private static final long WAIT_SECONDS = 5;

    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "dispatcher-concurrency-test");
        thread.setDaemon(true);
        return thread;
    });
    private final DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(silentLogger());
    private final CountDownLatch paused = new CountDownLatch(1);
    private final CountDownLatch resume = new CountDownLatch(1);
    private final List<String> calls = new ArrayList<>();

    private record TestEvent(Instant occurredAt) implements DomainEvent {
    }

    private static Logger silentLogger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    private static TestEvent event() {
        return new TestEvent(Instant.parse("2026-12-31T19:00:00Z"));
    }

    @AfterEach
    void stopExecutor() throws InterruptedException {
        resume.countDown();
        executor.shutdownNow();
        assertTrue(executor.awaitTermination(WAIT_SECONDS, TimeUnit.SECONDS));
    }

    private void pause() throws InterruptedException {
        paused.countDown();
        assertTrue(resume.await(WAIT_SECONDS, TimeUnit.SECONDS));
    }

    /** Dispatches in the background and applies {@code removal} while a listener is paused. */
    private DispatchResult dispatchAndRemoveWhilePaused(Runnable removal) throws Exception {
        Future<DispatchResult> dispatch = executor.submit(() -> dispatcher.dispatch(event()));
        assertTrue(paused.await(WAIT_SECONDS, TimeUnit.SECONDS));
        removal.run();
        resume.countDown();
        return dispatch.get(WAIT_SECONDS, TimeUnit.SECONDS);
    }

    private EventSubscription record(ModuleId owner, String name) {
        return dispatcher.subscribe(owner, TestEvent.class, ignored -> calls.add(name));
    }

    @Test
    void directRemovalWinningPreventsInvocationStart() throws Exception {
        dispatcher.subscribe(GATE_OWNER, TestEvent.class, ignored -> pause());
        EventSubscription target = record(TARGET_OWNER, "target");
        record(GATE_OWNER, "after");

        DispatchResult result = dispatchAndRemoveWhilePaused(() -> {
            target.unsubscribe();
            target.unsubscribe();
        });

        assertEquals(List.of("after"), calls);
        assertEquals(2, result.listenerCount());
    }

    @Test
    void ownerCleanupWinningPreventsInvocationStart() throws Exception {
        dispatcher.subscribe(GATE_OWNER, TestEvent.class, ignored -> pause());
        EventSubscription first = record(TARGET_OWNER, "target-1");
        EventSubscription second = record(TARGET_OWNER, "target-2");
        record(GATE_OWNER, "after");

        DispatchResult result = dispatchAndRemoveWhilePaused(
                () -> assertEquals(2, dispatcher.removeAllOwnedBy(TARGET_OWNER)));

        assertEquals(List.of("after"), calls);
        assertEquals(2, result.listenerCount());
        assertFalse(first.isActive());
        assertFalse(second.isActive());
        assertEquals(0, dispatcher.removeAllOwnedBy(TARGET_OWNER));
    }

    @Test
    void claimedInvocationFinishesExactlyOnceDespiteDirectRemoval() throws Exception {
        EventSubscription target = dispatcher.subscribe(TARGET_OWNER, TestEvent.class, ignored -> {
            pause();
            calls.add("target");
        });

        DispatchResult result = dispatchAndRemoveWhilePaused(target::unsubscribe);

        assertEquals(List.of("target"), calls);
        assertEquals(1, result.listenerCount());
        assertEquals(0, dispatcher.dispatch(event()).listenerCount());
        assertEquals(List.of("target"), calls);
    }

    @Test
    void claimedInvocationFailureIsStillReportedAfterOwnerCleanup() throws Exception {
        dispatcher.subscribe(TARGET_OWNER, TestEvent.class, ignored -> {
            pause();
            throw new IllegalStateException("late boom");
        });
        record(GATE_OWNER, "after");

        DispatchResult result = dispatchAndRemoveWhilePaused(
                () -> dispatcher.removeAllOwnedBy(TARGET_OWNER));

        assertEquals(1, result.failures().size());
        assertEquals(TARGET_OWNER, result.failures().get(0).owner());
        assertEquals(List.of("after"), calls);
    }

    @Test
    void listenerAddedDuringDispatchWaitsForNextPass() throws Exception {
        dispatcher.subscribe(GATE_OWNER, TestEvent.class, ignored -> pause());

        DispatchResult result = dispatchAndRemoveWhilePaused(() -> record(TARGET_OWNER, "late"));

        assertEquals(1, result.listenerCount());
        assertTrue(calls.isEmpty());
    }

    @Test
    void orderSurvivesRepeatedRegistrationAndRemoval() {
        record(GATE_OWNER, "a");
        EventSubscription b = record(TARGET_OWNER, "b");
        record(GATE_OWNER, "c");
        b.unsubscribe();
        record(TARGET_OWNER, "d");
        dispatcher.removeAllOwnedBy(TARGET_OWNER);
        record(TARGET_OWNER, "e");
        record(GATE_OWNER, "f");

        dispatcher.dispatch(event());

        assertEquals(List.of("a", "c", "e", "f"), calls);
    }
}

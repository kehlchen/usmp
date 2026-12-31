package dev.kehlchen.ultimatesmp.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.kehlchen.ultimatesmp.api.event.DispatchResult;
import dev.kehlchen.ultimatesmp.api.event.DomainEvent;
import dev.kehlchen.ultimatesmp.api.event.EventSubscription;
import dev.kehlchen.ultimatesmp.api.event.ReentrantOperationException;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.core.runtime.ReentrancyGuard;
import dev.kehlchen.ultimatesmp.core.service.DefaultServiceRegistry;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class DefaultEventDispatcherTest {
    private static final ModuleId OWNER_A = ModuleId.of("owner-a");
    private static final ModuleId OWNER_B = ModuleId.of("owner-b");
    private static final Instant OCCURRED_AT = Instant.parse("2026-12-31T18:00:00Z");

    private interface MarkerEvent extends DomainEvent {
    }

    private record TestEvent(String name, List<String> tags, Instant occurredAt) implements MarkerEvent {
        private TestEvent {
            Objects.requireNonNull(name, "name must not be null");
            tags = List.copyOf(Objects.requireNonNull(tags, "tags must not be null"));
            Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        }
    }

    private record OtherEvent(String detail, Instant occurredAt) implements MarkerEvent {
        private OtherEvent {
            Objects.requireNonNull(detail, "detail must not be null");
            Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        }
    }

    private static Logger silentLogger() {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        return logger;
    }

    private static TestEvent event(String name) {
        return new TestEvent(name, List.of("tag"), OCCURRED_AT);
    }

    @Test
    void subscribesAndDispatchesTypedEvent() {
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(silentLogger());
        AtomicReference<TestEvent> received = new AtomicReference<>();
        EventSubscription subscription = dispatcher.subscribe(
                OWNER_A,
                TestEvent.class,
                received::set);

        TestEvent event = event("goal-completed");
        DispatchResult result = dispatcher.dispatch(event);

        assertSame(event, received.get());
        assertEquals(TestEvent.class, result.eventType());
        assertEquals(1, result.listenerCount());
        assertTrue(result.isSuccessful());
        assertTrue(subscription.isActive());
    }

    @Test
    void preservesDeterministicRegistrationOrderAcrossEventTypes() {
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(silentLogger());
        List<String> calls = new ArrayList<>();

        dispatcher.subscribe(OWNER_A, DomainEvent.class, event -> calls.add("global-1"));
        dispatcher.subscribe(OWNER_B, TestEvent.class, event -> calls.add("specific"));
        dispatcher.subscribe(OWNER_A, MarkerEvent.class, event -> calls.add("marker"));
        dispatcher.subscribe(OWNER_B, DomainEvent.class, event -> calls.add("global-2"));

        dispatcher.dispatch(event("first"));

        assertEquals(List.of("global-1", "specific", "marker", "global-2"), calls);
    }

    @Test
    void removesListenersIdempotentlyViaSubscriptionAndOwnerCleanup() {
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(silentLogger());
        List<String> calls = new ArrayList<>();

        EventSubscription first = dispatcher.subscribe(
                OWNER_A, TestEvent.class, event -> calls.add("first"));
        EventSubscription second = dispatcher.subscribe(
                OWNER_B, TestEvent.class, event -> calls.add("second"));
        EventSubscription third = dispatcher.subscribe(
                OWNER_A, TestEvent.class, event -> calls.add("third"));

        second.unsubscribe();
        second.unsubscribe();
        second.close();
        assertFalse(second.isActive());

        dispatcher.dispatch(event("one"));
        assertEquals(List.of("first", "third"), calls);

        calls.clear();
        first.close();
        assertFalse(first.isActive());
        dispatcher.dispatch(event("two"));
        assertEquals(List.of("third"), calls);

        calls.clear();
        assertEquals(1, dispatcher.removeAllOwnedBy(OWNER_A));
        assertFalse(third.isActive());
        dispatcher.dispatch(event("three"));
        assertTrue(calls.isEmpty());
    }

    @Test
    void isolatesListenerExceptionsLogsThemAndContinues() {
        List<LogRecord> logged = new ArrayList<>();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                logged.add(record);
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });

        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(logger);
        List<String> calls = new ArrayList<>();
        dispatcher.subscribe(OWNER_A, TestEvent.class, event -> {
            calls.add("before");
        });
        dispatcher.subscribe(OWNER_A, TestEvent.class, event -> {
            calls.add("runtime");
            throw new IllegalStateException("runtime boom");
        });
        dispatcher.subscribe(OWNER_B, TestEvent.class, event -> {
            calls.add("checked");
            throw new IOException("checked boom");
        });
        dispatcher.subscribe(OWNER_B, TestEvent.class, event -> {
            calls.add("after");
        });

        DispatchResult result = dispatcher.dispatch(event("failure"));

        assertEquals(List.of("before", "runtime", "checked", "after"), calls);
        assertEquals(4, result.listenerCount());
        assertFalse(result.isSuccessful());
        assertEquals(2, result.failures().size());
        assertEquals(OWNER_A, result.failures().get(0).owner());
        assertEquals("runtime boom", result.failures().get(0).cause().getMessage());
        assertEquals(OWNER_B, result.failures().get(1).owner());
        assertEquals("checked boom", result.failures().get(1).cause().getMessage());
        assertEquals(2, logged.size());
        assertTrue(logged.stream().allMatch(record -> record.getLevel() == Level.SEVERE));
        assertThrows(UnsupportedOperationException.class, () -> result.failures().clear());
    }

    @Test
    void rejectsInvalidArguments() {
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(silentLogger());

        assertThrows(NullPointerException.class, () -> dispatcher.subscribe(null, TestEvent.class, event -> {}));
        assertThrows(NullPointerException.class, () -> dispatcher.subscribe(OWNER_A, null, event -> {}));
        assertThrows(NullPointerException.class, () -> dispatcher.subscribe(OWNER_A, TestEvent.class, null));
        assertThrows(NullPointerException.class, () -> dispatcher.dispatch(null));
        assertThrows(NullPointerException.class, () -> dispatcher.removeAllOwnedBy(null));
    }

    @Test
    void rejectsReentrantDispatchAsListenerFailureAndContinues() {
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(silentLogger());
        List<String> calls = new ArrayList<>();
        AtomicReference<Class<? extends Throwable>> nestedFailureType = new AtomicReference<>();

        dispatcher.subscribe(OWNER_A, TestEvent.class, event -> {
            calls.add("first");
            try {
                dispatcher.dispatch(new OtherEvent("nested", OCCURRED_AT));
            } catch (RuntimeException ex) {
                nestedFailureType.set(ex.getClass());
                throw ex;
            }
        });
        dispatcher.subscribe(OWNER_A, TestEvent.class, event -> calls.add("second"));

        DispatchResult result = dispatcher.dispatch(event("outer"));

        assertEquals(List.of("first", "second"), calls);
        assertEquals(1, result.failures().size());
        assertEquals(ReentrantOperationException.class, nestedFailureType.get());
        assertTrue(result.failures().get(0).cause() instanceof ReentrantOperationException);
    }

    @Test
    void rejectsSubscriptionChangesAndServiceMutationsDuringDispatch() {
        ReentrancyGuard guard = new ReentrancyGuard();
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(silentLogger(), guard);
        DefaultServiceRegistry registry = new DefaultServiceRegistry(guard);
        registry.register(OWNER_A, MarkerEvent.class, event("existing"));
        AtomicReference<EventSubscription> selfSubscription = new AtomicReference<>();
        AtomicInteger invocations = new AtomicInteger();
        AtomicReference<Throwable> failure = new AtomicReference<>();

        EventSubscription subscription = dispatcher.subscribe(OWNER_A, TestEvent.class, event -> {
            invocations.incrementAndGet();
            try {
                assertThrows(ReentrantOperationException.class, () -> selfSubscription.get().unsubscribe());
                assertThrows(ReentrantOperationException.class,
                        () -> dispatcher.subscribe(OWNER_B, TestEvent.class, ignored -> {}));
                assertThrows(ReentrantOperationException.class,
                        () -> dispatcher.removeAllOwnedBy(OWNER_A));
                assertThrows(ReentrantOperationException.class,
                        () -> registry.register(OWNER_B, OtherEvent.class, new OtherEvent("x", OCCURRED_AT)));
                assertThrows(ReentrantOperationException.class,
                        () -> registry.unregister(OWNER_A, MarkerEvent.class));
            } catch (Throwable failureCaught) {
                failure.set(failureCaught);
            }
        });
        selfSubscription.set(subscription);

        DispatchResult result = dispatcher.dispatch(event("first"));

        assertTrue(result.isSuccessful());
        assertNull(failure.get());
        assertEquals(1, invocations.get());
        assertTrue(subscription.isActive());
        assertTrue(registry.isRegistered(MarkerEvent.class));

        dispatcher.dispatch(event("second"));
        assertEquals(2, invocations.get());
    }

    @Test
    void skipsSubscriptionRemovedBeforeItsInvocationStartReservation() throws Exception {
        DefaultEventDispatcher dispatcher = new DefaultEventDispatcher(silentLogger());
        CountDownLatch firstListenerStarted = new CountDownLatch(1);
        CountDownLatch allowFirstListenerToFinish = new CountDownLatch(1);
        AtomicInteger removedListenerCalls = new AtomicInteger();

        dispatcher.subscribe(OWNER_A, TestEvent.class, event -> {
            firstListenerStarted.countDown();
            if (!allowFirstListenerToFinish.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting to release first listener");
            }
        });
        EventSubscription laterSubscription = dispatcher.subscribe(
                OWNER_B, TestEvent.class, event -> removedListenerCalls.incrementAndGet());

        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<DispatchResult> dispatch = executor.submit(() -> dispatcher.dispatch(event("concurrent-remove")));

            assertTrue(firstListenerStarted.await(5, TimeUnit.SECONDS),
                    "The first listener should start before the later subscription is removed");
            laterSubscription.unsubscribe();
            assertFalse(laterSubscription.isActive());

            allowFirstListenerToFinish.countDown();
            DispatchResult result = dispatch.get(5, TimeUnit.SECONDS);

            assertEquals(1, result.listenerCount());
            assertEquals(0, removedListenerCalls.get());
        } finally {
            allowFirstListenerToFinish.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void eventRecordsExposeImmutableCopies() {
        List<String> mutableTags = new ArrayList<>();
        mutableTags.add("first");
        TestEvent event = new TestEvent("immutable", mutableTags, OCCURRED_AT);

        mutableTags.add("mutated-outside");

        assertEquals(List.of("first"), event.tags());
        assertEquals(OCCURRED_AT, event.occurredAt());
        assertThrows(UnsupportedOperationException.class, () -> event.tags().add("mutated-inside"));
        assertThrows(NullPointerException.class, () -> new TestEvent("bad", null, OCCURRED_AT));
        assertThrows(NullPointerException.class, () -> new TestEvent("bad", List.of(), null));
    }
}

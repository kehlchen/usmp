package dev.kehlchen.ultimatesmp.core.event;

import dev.kehlchen.ultimatesmp.api.event.DispatchResult;
import dev.kehlchen.ultimatesmp.api.event.DomainEvent;
import dev.kehlchen.ultimatesmp.api.event.EventDispatcher;
import dev.kehlchen.ultimatesmp.api.event.EventHandler;
import dev.kehlchen.ultimatesmp.api.event.EventSubscription;
import dev.kehlchen.ultimatesmp.api.module.ModuleId;
import dev.kehlchen.ultimatesmp.core.runtime.ReentrancyGuard;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Thread-safe synchronous event dispatcher with deterministic registration-order delivery.
 *
 * <p>Two locks separate subscription state from dispatch serialization. The state lock protects
 * the subscription map and invocation-start reservations and is never held while listeners run.
 * A separate dispatch lock serializes dispatch passes across threads, but is never acquired by
 * lifecycle cleanup, so a listener may call back into module lifecycle/query APIs without lock
 * inversion. Subscription removal and invocation-start reservation are linearized by the state
 * lock: a listener whose reservation wins may finish, while a listener whose removal wins is
 * skipped. Same-thread recursive dispatch or subscription changes are rejected through the shared
 * {@link ReentrancyGuard}. Each listener exception is logged and recorded in the immutable
 * {@link DispatchResult}, allowing remaining listeners to execute.
 */
public final class DefaultEventDispatcher implements EventDispatcher {
    private final Logger logger;
    private final ReentrancyGuard guard;
    private final ReentrantLock stateLock = new ReentrantLock();
    private final ReentrantLock dispatchLock = new ReentrantLock();
    private final Map<Long, Subscription> subscriptions = new LinkedHashMap<>();
    private long nextSequence;

    public DefaultEventDispatcher(Logger logger) {
        this(logger, new ReentrancyGuard());
    }

    public DefaultEventDispatcher(Logger logger, ReentrancyGuard guard) {
        this.logger = Objects.requireNonNull(logger, "logger must not be null");
        this.guard = Objects.requireNonNull(guard, "guard must not be null");
    }

    @Override
    public <E extends DomainEvent> EventSubscription subscribe(
            ModuleId owner,
            Class<E> eventType,
            EventHandler<? super E> handler
    ) {
        Objects.requireNonNull(owner, "owner must not be null");
        Objects.requireNonNull(eventType, "eventType must not be null");
        Objects.requireNonNull(handler, "handler must not be null");

        stateLock.lock();
        try {
            guard.ensureNotDispatching("event subscription");
            long sequence = nextSequence++;
            Subscription subscription = new Subscription(sequence, owner, eventType, handler);
            subscriptions.put(sequence, subscription);
            return subscription;
        } finally {
            stateLock.unlock();
        }
    }

    @Override
    public <E extends DomainEvent> DispatchResult dispatch(E event) {
        Objects.requireNonNull(event, "event must not be null");

        dispatchLock.lock();
        boolean entered = false;
        try {
            guard.enterDispatch();
            entered = true;

            List<Subscription> matching = new ArrayList<>();
            stateLock.lock();
            try {
                for (Subscription subscription : subscriptions.values()) {
                    if (subscription.active && subscription.eventType.isInstance(event)) {
                        matching.add(subscription);
                    }
                }
            } finally {
                stateLock.unlock();
            }

            List<DispatchResult.ListenerFailure> failures = new ArrayList<>();
            int listenerCount = 0;
            for (Subscription subscription : matching) {
                if (!subscription.tryBeginInvocation()) {
                    continue;
                }
                listenerCount++;
                try {
                    invoke(subscription, event);
                } catch (Throwable failure) {
                    failures.add(new DispatchResult.ListenerFailure(
                            subscription.owner,
                            subscription.sequence,
                            failure));
                    logger.log(
                            Level.SEVERE,
                            "Domain event listener failed for event '" + event.getClass().getName()
                                    + "' (owner='" + subscription.owner
                                    + "', subscription=" + subscription.sequence + ")",
                            failure);
                }
            }

            return new DispatchResult(event.getClass(), listenerCount, failures);
        } finally {
            if (entered) {
                guard.exitDispatch();
            }
            dispatchLock.unlock();
        }
    }

    @Override
    public int removeAllOwnedBy(ModuleId owner) {
        Objects.requireNonNull(owner, "owner must not be null");
        stateLock.lock();
        try {
            guard.ensureNotDispatching("event unsubscription");
            int removed = 0;
            Iterator<Map.Entry<Long, Subscription>> iterator = subscriptions.entrySet().iterator();
            while (iterator.hasNext()) {
                Subscription subscription = iterator.next().getValue();
                if (subscription.owner.equals(owner)) {
                    subscription.active = false;
                    iterator.remove();
                    removed++;
                }
            }
            return removed;
        } finally {
            stateLock.unlock();
        }
    }

    @Override
    public boolean isDispatching() {
        return guard.isDispatching();
    }

    @SuppressWarnings("unchecked")
    private void invoke(Subscription subscription, DomainEvent event) throws Exception {
        EventHandler<DomainEvent> handler = (EventHandler<DomainEvent>) subscription.handler;
        handler.handle(event);
    }

    private void unsubscribe(Subscription subscription) {
        stateLock.lock();
        try {
            if (!subscription.active) {
                return;
            }
            guard.ensureNotDispatching("event unsubscription");
            subscription.active = false;
            subscriptions.remove(subscription.sequence);
        } finally {
            stateLock.unlock();
        }
    }

    private final class Subscription implements EventSubscription {
        private final long sequence;
        private final ModuleId owner;
        private final Class<?> eventType;
        private final EventHandler<?> handler;
        private volatile boolean active = true;

        private Subscription(
                long sequence,
                ModuleId owner,
                Class<?> eventType,
                EventHandler<?> handler
        ) {
            this.sequence = sequence;
            this.owner = owner;
            this.eventType = eventType;
            this.handler = handler;
        }

        /**
         * Atomically reserves the invocation start against unsubscribe and owner cleanup.
         *
         * <p>The successful reservation is the invocation's linearization point. If it wins,
         * the callback is considered in flight and may complete even if cleanup follows before
         * the Java handler method is entered. If cleanup wins, this method returns false and the
         * callback is never invoked. The state lock is released before user code executes.
         */
        private boolean tryBeginInvocation() {
            stateLock.lock();
            try {
                return active;
            } finally {
                stateLock.unlock();
            }
        }

        @Override
        public boolean isActive() {
            return active;
        }

        @Override
        public void unsubscribe() {
            DefaultEventDispatcher.this.unsubscribe(this);
        }
    }
}

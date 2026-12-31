package dev.kehlchen.ultimatesmp.core.runtime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

/** Opt-in diagnostics for locks explicitly created through {@link #newLock(String)}. */
public final class DeadlockDetector {
    private static final AtomicLong LOCK_IDS = new AtomicLong();
    private final Object monitor = new Object();
    private final Map<Long, LockState> locks = new HashMap<>();
    private final Map<Long, WaitState> waits = new HashMap<>();
    private final Consumer<DeadlockReport> reporter;
    private final boolean enabled;

    public DeadlockDetector(boolean enabled, Consumer<DeadlockReport> reporter) {
        this.enabled = enabled;
        this.reporter = Objects.requireNonNull(reporter, "reporter must not be null");
    }

    /** Creates a lock with standard non-fair ReentrantLock semantics. */
    public TrackedLock newLock(String description) {
        String name = description == null || description.isBlank()
                ? "lock-" + (LOCK_IDS.get() + 1) : description;
        return new TrackedLock(this, name);
    }

    public boolean isEnabled() { return enabled; }

    private void beforeAcquire(TrackedLock lock) {
        if (!enabled) return;
        DeadlockReport report = null;
        synchronized (monitor) {
            purgeAbandoned();
            Thread current = Thread.currentThread();
            LockState state = locks.get(lock.id);
            Thread owner = state == null ? null : state.thread;
            if (owner == current) return;
            waits.put(current.getId(), new WaitState(current, lock, location()));
            if (owner != null) {
                List<ThreadInfo> cycle = findCycle(current, owner);
                if (!cycle.isEmpty()) {
                    List<LockInfo> involved = new ArrayList<>();
                    for (ThreadInfo thread : cycle) {
                        WaitState wait = waits.get(thread.id());
                        if (wait != null) involved.add(lockInfo(wait.lock));
                    }
                    report = new DeadlockReport(List.copyOf(cycle), List.copyOf(involved));
                }
            }
        }
        if (report != null) {
            try {
                reporter.accept(report);
            } catch (RuntimeException failure) {
                // Report sink failures, but never let diagnostics change lock semantics.
                System.getLogger(DeadlockDetector.class.getName()).log(
                        System.Logger.Level.WARNING,
                        "Deadlock report callback failed; lock operation will continue.",
                        failure);
            }
        }
    }

    private void acquired(TrackedLock lock) {
        if (!enabled) return;
        synchronized (monitor) {
            Thread current = Thread.currentThread();
            waits.remove(current.getId());
            locks.put(lock.id, new LockState(lock, current));
        }
    }

    private void cancelledWait() {
        if (enabled) synchronized (monitor) { waits.remove(Thread.currentThread().getId()); }
    }

    private void released(TrackedLock lock) {
        if (!enabled) return;
        synchronized (monitor) {
            Thread current = Thread.currentThread();
            LockState state = locks.get(lock.id);
            // A successor may acquire and publish its ownership after delegate.unlock()
            // but before this thread reaches the tracking monitor. Never erase that update.
            if (state != null && state.thread == current) {
                if (lock.delegate.isHeldByCurrentThread()) {
                    locks.put(lock.id, new LockState(lock, current));
                } else {
                    locks.remove(lock.id);
                }
            }
        }
    }

    private List<ThreadInfo> findCycle(Thread start, Thread owner) {
        List<ThreadInfo> path = new ArrayList<>();
        Thread cursor = owner;
        while (cursor != null) {
            if (cursor == start) {
                path.add(info(start));
                return List.copyOf(path);
            }
            boolean visited = false;
            for (ThreadInfo entry : path) {
                if (entry.id() == cursor.getId()) { visited = true; break; }
            }
            if (visited) return List.of();
            path.add(info(cursor));
            WaitState wait = waits.get(cursor.getId());
            LockState ownerState = wait == null ? null : locks.get(wait.lock.id);
            cursor = ownerState == null ? null : ownerState.thread;
        }
        return List.of();
    }

    private ThreadInfo info(Thread thread) {
        WaitState wait = waits.get(thread.getId());
        return new ThreadInfo(thread.getName(), thread.getId(),
                wait == null ? "not waiting" : wait.lock.description,
                wait == null ? null : wait.location);
    }

    private LockInfo lockInfo(TrackedLock lock) {
        LockState state = locks.get(lock.id);
        Thread owner = state == null ? null : state.thread;
        return new LockInfo(lock.id, lock.description,
                owner == null ? null : owner.getName(), owner == null ? -1 : owner.getId());
    }

    private void purgeAbandoned() {
        waits.entrySet().removeIf(entry -> !entry.getValue().thread.isAlive());
        locks.entrySet().removeIf(entry -> !entry.getValue().thread.isAlive());
    }

    private static String location() {
        for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
            String type = frame.getClassName();
            if (!type.equals(Thread.class.getName())
                    && !type.equals(DeadlockDetector.class.getName())
                    && !type.equals(TrackedLock.class.getName())) return frame.toString();
        }
        return "unknown";
    }

    private record LockState(TrackedLock lock, Thread thread) {}
    private record WaitState(Thread thread, TrackedLock lock, String location) {}

    public static final class TrackedLock {
        private final DeadlockDetector detector;
        private final long id = LOCK_IDS.incrementAndGet();
        private final String description;
        private final ReentrantLock delegate = new ReentrantLock();
        private final AtomicLong attempts = new AtomicLong();
        private final AtomicLong acquisitions = new AtomicLong();
        private final AtomicLong releases = new AtomicLong();

        private TrackedLock(DeadlockDetector detector, String description) {
            this.detector = detector;
            this.description = description;
        }

        public void lock() {
            attempts.incrementAndGet();
            detector.beforeAcquire(this);
            boolean acquired = false;
            try { delegate.lock(); acquired = true; }
            finally {
                if (acquired) { acquisitions.incrementAndGet(); detector.acquired(this); }
                else detector.cancelledWait();
            }
        }

        public void lockInterruptibly() throws InterruptedException {
            attempts.incrementAndGet();
            detector.beforeAcquire(this);
            boolean acquired = false;
            try { delegate.lockInterruptibly(); acquired = true; }
            finally {
                if (acquired) { acquisitions.incrementAndGet(); detector.acquired(this); }
                else detector.cancelledWait();
            }
        }

        /** Non-blocking: records the attempt and result but never adds a wait-for edge. */
        public boolean tryLock() {
            attempts.incrementAndGet();
            boolean acquired = delegate.tryLock();
            if (acquired) { acquisitions.incrementAndGet(); detector.acquired(this); }
            return acquired;
        }

        public boolean tryLock(long timeout, TimeUnit unit) throws InterruptedException {
            attempts.incrementAndGet();
            // ReentrantLock treats nonpositive timeouts as an immediate probe.
            // Such calls must not create a wait-for edge or trigger cycle reports.
            if (timeout > 0L) detector.beforeAcquire(this);
            boolean acquired = false;
            try { acquired = delegate.tryLock(timeout, unit); return acquired; }
            finally {
                if (acquired) { acquisitions.incrementAndGet(); detector.acquired(this); }
                else detector.cancelledWait();
            }
        }

        public void unlock() {
            delegate.unlock();
            releases.incrementAndGet();
            detector.released(this);
        }

        public boolean isHeldByCurrentThread() { return delegate.isHeldByCurrentThread(); }
        public int getHoldCount() { return delegate.getHoldCount(); }
        public long id() { return id; }
        public long acquisitionAttempts() { return attempts.get(); }
        public long successfulAcquisitions() { return acquisitions.get(); }
        public long releases() { return releases.get(); }
        public String description() { return description; }
    }

    public record ThreadInfo(String name, long id, String waitingFor, String acquisitionLocation) {}
    public record LockInfo(long id, String description, String ownerName, long ownerId) {}
    public record DeadlockReport(List<ThreadInfo> threads, List<LockInfo> locks) {}
}

package dev.kehlchen.ultimatesmp.core.runtime;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class DeadlockDetectorTest {
    @Test
    void reportsCycleBetweenTwoThreads() throws Exception {
        AtomicReference<DeadlockDetector.DeadlockReport> report = new AtomicReference<>();
        DeadlockDetector detector = new DeadlockDetector(true, report::set);
        var first = detector.newLock("first");
        var second = detector.newLock("second");
        CountDownLatch held = new CountDownLatch(2);
        CountDownLatch proceed = new CountDownLatch(1);
        Thread a = new Thread(() -> {
            first.lock(); held.countDown(); await(proceed); second.lock();
        }, "deadlock-a");
        Thread b = new Thread(() -> {
            second.lock(); held.countDown(); await(proceed); first.lock();
        }, "deadlock-b");
        a.setDaemon(true); b.setDaemon(true);
        a.start(); b.start();
        assertTrue(held.await(2, TimeUnit.SECONDS));
        proceed.countDown();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (report.get() == null && System.nanoTime() < deadline) Thread.yield();
        assertNotNull(report.get());
        assertEquals(2, report.get().threads().size());
        assertTrue(report.get().threads().stream().anyMatch(t -> t.name().equals("deadlock-a")));
        assertTrue(report.get().locks().stream().anyMatch(l -> l.description().equals("first")));
    }

    @Test
    void supportsReentrantAndContendedAcquisitionWithoutFalseCycle() throws Exception {
        AtomicReference<DeadlockDetector.DeadlockReport> report = new AtomicReference<>();
        DeadlockDetector detector = new DeadlockDetector(true, report::set);
        var lock = detector.newLock("shared");
        CountDownLatch acquired = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch contenderDone = new CountDownLatch(1);
        Thread worker = new Thread(() -> {
            lock.lock(); lock.lock(); acquired.countDown(); await(release);
            lock.unlock(); lock.unlock();
        });
        worker.start();
        assertTrue(acquired.await(2, TimeUnit.SECONDS));
        Thread contender = new Thread(() -> {
            lock.lock();
            try { contenderDone.countDown(); } finally { lock.unlock(); }
        });
        contender.start();
        assertFalse(lock.tryLock(), "non-blocking tryLock must fail while held");
        release.countDown();
        assertTrue(contenderDone.await(2, TimeUnit.SECONDS));
        worker.join(2000); contender.join(2000);
        assertFalse(worker.isAlive());
        assertFalse(contender.isAlive());
        assertNull(report.get());
        assertEquals(4, lock.acquisitionAttempts());
        assertEquals(3, lock.successfulAcquisitions());
        assertEquals(3, lock.releases());
    }

    @Test
    void disabledDetectorPreservesBasicLockBehavior() {
        DeadlockDetector detector = new DeadlockDetector(false, report -> fail("must not report"));
        var lock = detector.newLock("disabled");
        lock.lock(); lock.lock();
        assertEquals(2, lock.getHoldCount());
        lock.unlock(); lock.unlock();
    }


    @Test
    void zeroTimeoutTryLockDoesNotCreateWaitEdge() throws Exception {
        AtomicReference<DeadlockDetector.DeadlockReport> report = new AtomicReference<>();
        DeadlockDetector detector = new DeadlockDetector(true, report::set);
        var first = detector.newLock("first");
        var second = detector.newLock("second");
        CountDownLatch held = new CountDownLatch(2);
        CountDownLatch proceed = new CountDownLatch(1);
        AtomicReference<Boolean> acquired = new AtomicReference<>();
        Thread a = new Thread(() -> {
            first.lock();
            try {
                held.countDown();
                await(proceed);
                second.lock();
                second.unlock();
            } finally {
                first.unlock();
            }
        }, "zero-timeout-a");
        Thread b = new Thread(() -> {
            second.lock();
            try {
                held.countDown();
                await(proceed);
                waitUntilWaiting(a);
                try {
                    acquired.set(first.tryLock(0, TimeUnit.MILLISECONDS));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            } finally {
                second.unlock();
            }
        }, "zero-timeout-b");
        a.start();
        b.start();
        assertTrue(held.await(2, TimeUnit.SECONDS));
        proceed.countDown();
        a.join(2000);
        b.join(2000);
        assertFalse(a.isAlive());
        assertFalse(b.isAlive());
        assertEquals(Boolean.FALSE, acquired.get());
        assertNull(report.get(), "a nonblocking timed probe must not report a deadlock");
    }

    @Test
    void reporterFailureIsLoggedWithoutBreakingTimedLockBehavior() throws Exception {
        CountDownLatch reportAttempted = new CountDownLatch(1);
        AtomicReference<Throwable> uncaught = new AtomicReference<>();
        DeadlockDetector detector = new DeadlockDetector(true, report -> {
            reportAttempted.countDown();
            throw new IllegalStateException("test reporter failure");
        });
        var first = detector.newLock("first");
        var second = detector.newLock("second");
        CountDownLatch held = new CountDownLatch(2);
        CountDownLatch proceed = new CountDownLatch(1);
        AtomicReference<Boolean> acquired = new AtomicReference<>();
        Thread a = new Thread(() -> {
            first.lock();
            try {
                held.countDown();
                await(proceed);
                second.lock();
                second.unlock();
            } finally {
                first.unlock();
            }
        }, "reporter-failure-a");
        Thread b = new Thread(() -> {
            second.lock();
            try {
                held.countDown();
                await(proceed);
                waitUntilWaiting(a);
                try {
                    acquired.set(first.tryLock(100, TimeUnit.MILLISECONDS));
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            } finally {
                second.unlock();
            }
        }, "reporter-failure-b");
        a.setUncaughtExceptionHandler((thread, failure) -> uncaught.set(failure));
        b.setUncaughtExceptionHandler((thread, failure) -> uncaught.set(failure));
        a.start();
        b.start();
        assertTrue(held.await(2, TimeUnit.SECONDS));
        proceed.countDown();
        assertTrue(reportAttempted.await(2, TimeUnit.SECONDS));
        a.join(2000);
        b.join(2000);
        assertFalse(a.isAlive());
        assertFalse(b.isAlive());
        assertEquals(Boolean.FALSE, acquired.get());
        assertNull(uncaught.get(), "reporter failure must not escape into lock operations");
    }

    private static void waitUntilWaiting(Thread thread) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (thread.getState() != Thread.State.WAITING && System.nanoTime() < deadline) {
            Thread.yield();
        }
        assertEquals(Thread.State.WAITING, thread.getState(), "thread did not enter lock wait");
    }

    private static void await(CountDownLatch latch) {
        try { latch.await(); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
    }
}

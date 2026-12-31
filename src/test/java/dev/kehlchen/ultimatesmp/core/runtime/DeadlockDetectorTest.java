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

    private static void await(CountDownLatch latch) {
        try { latch.await(); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
    }
}

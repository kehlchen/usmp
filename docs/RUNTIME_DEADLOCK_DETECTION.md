# Runtime deadlock diagnostics

The optional `DeadlockDetector` instruments only locks explicitly created with
`newLock(description)`. It wraps a non-fair `ReentrantLock` and preserves its
reentrancy, interruptible acquisition, timed acquisition, and ownership checks.

Enable it only in development or diagnostic deployments:

```java
DeadlockDetector detector = new DeadlockDetector(true,
    report -> logger.severe("Potential deadlock: " + report));
DeadlockDetector.TrackedLock lock = detector.newLock("module-registry");
```

Pass `false` in production (the default recommended configuration). Disabled
instances bypass graph bookkeeping and reporting. Existing raw Java locks are not
instrumented automatically: replacing them would risk changing established lock
semantics, so migrate a synchronization point only when its callers can use
`TrackedLock` safely.

## Detection model

Before a potentially blocking acquisition, the detector records the current
thread's wait edge to the requested lock. The lock's current owner supplies the
next graph edge. A cycle in this thread → lock → owner chain is reported as a
potential deadlock. Successful acquisitions, releases, failed try-locks and
interrupted/timed-out waits update or clear the corresponding tracking state.
Reports include thread names/IDs, lock IDs/descriptions, current owners, and
best-effort stack locations. Nonpositive timed `tryLock` calls are treated as
immediate probes and never add wait-for edges. If the reporter throws a runtime
exception, the detector logs the failure through the JVM system logger while
keeping the lock operation isolated from the callback failure.

Graph state is protected by a private short-lived monitor. The monitor is never
held while acquiring or releasing the application lock, and reporter callbacks
run outside it. Reporter runtime exceptions are logged and isolated from lock behavior.
Dead threads are pruned on the next tracking operation.

## Overhead and limitations

When disabled, each wrapper performs a single boolean check around bookkeeping;
the underlying lock is still a standard `ReentrantLock`. When enabled, each
acquisition/release takes the detector monitor briefly, captures a stack location,
and may walk the current wait-for chain (linear in the number of waiting threads).
Use this for diagnosis, not latency-sensitive production paths.

Only wrapped locks are visible. Intrinsic monitors (`synchronized`), third-party
locks, and raw `ReentrantLock` instances are not observed. Reports are potential
deadlocks at the instant of detection; application code may subsequently recover.
A lock owner that terminates abnormally is pruned from diagnostics, but Java lock
ownership itself is not forcibly repaired. This detector does not interrupt or
break deadlocks.

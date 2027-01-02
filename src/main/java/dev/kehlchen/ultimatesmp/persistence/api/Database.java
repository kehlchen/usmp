package dev.kehlchen.ultimatesmp.persistence.api;

import java.util.concurrent.CompletableFuture;

/**
 * Public persistence service, obtained from the module service registry.
 *
 * <p>Every call is queued on a bounded database executor and returns immediately. Failures are
 * reported through the returned future, never swallowed.
 *
 * <p>Caller rules: never join()/get() these futures on the server thread; the work callback and
 * non-async continuations run on a database thread, so no Bukkit/Paper access there (use
 * thenAcceptAsync with a main-thread executor); never block in a continuation on another
 * database future.
 *
 * <p>Nested calls from inside a work callback are rejected with IllegalStateException. To make
 * several repository operations atomic, pass the one Transaction to all of them.
 */
public interface Database {
    /** Read-write transaction: commit on return, rollback on any throw. */
    <T> CompletableFuture<T> transaction(TransactionWork<T> work);

    /** Read-only transaction; the database rejects writes. */
    <T> CompletableFuture<T> read(TransactionWork<T> work);
}

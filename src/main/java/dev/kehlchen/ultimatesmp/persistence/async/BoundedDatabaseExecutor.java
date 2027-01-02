package dev.kehlchen.ultimatesmp.persistence.async;

import dev.kehlchen.ultimatesmp.persistence.api.DatabaseClosedException;
import dev.kehlchen.ultimatesmp.persistence.api.DatabaseRejectedException;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Fixed number of workers and a bounded queue. A full queue fails the future immediately; work
 * never runs on the caller's thread, so SQL can never execute on the server thread.
 */
public final class BoundedDatabaseExecutor {
    private final ThreadPoolExecutor executor;

    public BoundedDatabaseExecutor(int workerThreads, int queueCapacity) {
        AtomicInteger number = new AtomicInteger();
        this.executor = new ThreadPoolExecutor(
                workerThreads,
                workerThreads,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueCapacity),
                runnable -> {
                    Thread thread = new Thread(runnable, "usmp-database-" + number.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy());
    }

    public <T> CompletableFuture<T> submit(Callable<T> work) {
        Task<T> task = new Task<>(work);
        try {
            executor.execute(task);
        } catch (RejectedExecutionException ex) {
            task.future.completeExceptionally(executor.isShutdown()
                    ? new DatabaseClosedException("The database is shutting down")
                    : new DatabaseRejectedException("The database work queue is full ("
                            + executor.getQueue().size() + " waiting)"));
        }
        return task.future;
    }

    /**
     * Rejects new work and waits up to drainTimeout for accepted work. On timeout, queued work is
     * failed without running and active work is interrupted.
     *
     * @return true if all accepted work finished within the timeout
     */
    public boolean shutdown(Duration drainTimeout) {
        executor.shutdown();
        boolean finished = false;
        try {
            finished = executor.awaitTermination(drainTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        if (!finished) {
            List<Runnable> dropped = executor.shutdownNow();
            for (Runnable runnable : dropped) {
                ((Task<?>) runnable).future.completeExceptionally(
                        new DatabaseClosedException("Dropped at shutdown before it started"));
            }
        }
        return finished;
    }

    /**
     * Waits until every worker has exited. Call only from a dedicated shutdown thread, never the
     * server thread; JDBC drivers are not guaranteed to stop immediately when interrupted.
     */
    public void awaitTermination() {
        boolean interrupted = false;
        while (!executor.isTerminated()) {
            try {
                executor.awaitTermination(1, TimeUnit.DAYS);
            } catch (InterruptedException ex) {
                interrupted = true;
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private static final class Task<T> implements Runnable {
        private final Callable<T> work;
        private final CompletableFuture<T> future = new CompletableFuture<>();

        private Task(Callable<T> work) {
            this.work = work;
        }

        @Override
        public void run() {
            if (future.isDone()) {
                return; // cancelled by the caller while queued
            }
            try {
                future.complete(work.call());
            } catch (Throwable failure) {
                future.completeExceptionally(failure);
            }
        }
    }
}

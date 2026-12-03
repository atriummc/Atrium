package io.github.atriummc.atrium.common.scheduler;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Platform-neutral task scheduler used by Atrium plugins.
 *
 * <p>The synchronous executor is a serialized executor. A platform adapter can
 * replace it with the server main-thread executor when it is available. The
 * asynchronous executor is owned by this scheduler and is always stopped by
 * {@link #close()}.</p>
 */
public final class Scheduler implements AutoCloseable {
    /** Bukkit's scheduler tick length. One Minecraft tick is 50 milliseconds. */
    private static final Duration TICK = Duration.ofMillis(50);
    private final ScheduledExecutorService synchronous;
    private final ScheduledExecutorService asynchronous;
    private final Set<Task> tasks = ConcurrentHashMap.newKeySet();
    private final AtomicBoolean closed = new AtomicBoolean();

    public Scheduler() {
        this(newNamedFactory("Atrium-Scheduler-Sync"), newNamedFactory("Atrium-Scheduler-Async"));
    }

    public Scheduler(ThreadFactory synchronousFactory, ThreadFactory asynchronousFactory) {
        synchronous = Executors.newSingleThreadScheduledExecutor(
                Objects.requireNonNull(synchronousFactory, "synchronousFactory"));
        asynchronous = Executors.newScheduledThreadPool(2,
                Objects.requireNonNull(asynchronousFactory, "asynchronousFactory"));
    }

    public Task run(Runnable action) { return runLater(action, Duration.ZERO); }

    /** Bukkit-compatible alias for a synchronous task scheduled for the next tick. */
    public Task runTask(Runnable action) { return runTaskLater(action, 0L); }

    /** Bukkit-compatible synchronous delayed task. Delays are measured in ticks. */
    public Task runTaskLater(Runnable action, long delay) {
        return runLater(action, ticks(delay, "delay"));
    }

    /** Bukkit-compatible synchronous repeating task. Delays and periods are measured in ticks. */
    public Task runTaskTimer(Runnable action, long delay, long period) {
        return runRepeating(action, ticks(delay, "delay"), ticks(period, "period"));
    }

    public Task runLater(Runnable action, Duration delay) {
        return schedule(action, delay, null, false);
    }

    public Task runRepeating(Runnable action, Duration delay, Duration period) {
        return schedule(action, delay, period, false);
    }

    public Task runAsync(Runnable action) { return runAsyncLater(action, Duration.ZERO); }

    /** Bukkit-compatible alias for an asynchronous task scheduled for the next tick. */
    public Task runTaskAsynchronously(Runnable action) {
        return runTaskLaterAsynchronously(action, 0L);
    }

    /** Bukkit-compatible asynchronous delayed task. Delays are measured in ticks. */
    public Task runTaskLaterAsynchronously(Runnable action, long delay) {
        return runAsyncLater(action, ticks(delay, "delay"));
    }

    /** Bukkit-compatible asynchronous repeating task. Delays and periods are measured in ticks. */
    public Task runTaskTimerAsynchronously(Runnable action, long delay, long period) {
        return runAsyncRepeating(action, ticks(delay, "delay"), ticks(period, "period"));
    }

    public Task runAsyncLater(Runnable action, Duration delay) {
        return schedule(action, delay, null, true);
    }

    public Task runAsyncRepeating(Runnable action, Duration delay, Duration period) {
        return schedule(action, delay, period, true);
    }

    private Task schedule(Runnable action, Duration delay, Duration period, boolean async) {
        Objects.requireNonNull(action, "action");
        requirePositiveOrZero(delay, "delay");
        if (period != null) requirePositive(period, "period");
        if (closed.get()) throw new IllegalStateException("Scheduler is closed");

        Task task = new Task(action, tasks);
        tasks.add(task);
        ScheduledExecutorService executor = async ? asynchronous : synchronous;
        try {
            long delayNanos = nanos(delay, "delay");
            ScheduledFuture<?> future = period == null
                    ? executor.schedule(task, delayNanos, TimeUnit.NANOSECONDS)
                    : executor.scheduleAtFixedRate(task, delayNanos, nanos(period, "period"), TimeUnit.NANOSECONDS);
            task.setFuture(future);
            return task;
        } catch (RuntimeException failure) {
            tasks.remove(task);
            throw failure;
        }
    }

    private static void requirePositiveOrZero(Duration value, String name) {
        if (value.isNegative()) throw new IllegalArgumentException(name + " cannot be negative");
    }

    private static void requirePositive(Duration value, String name) {
        if (value.isZero() || value.isNegative()) throw new IllegalArgumentException(name + " must be positive");
    }

    private static long nanos(Duration value, String name) {
        try {
            return value.toNanos();
        } catch (ArithmeticException overflow) {
            throw new IllegalArgumentException(name + " is too large", overflow);
        }
    }

    private static Duration ticks(long ticks, String name) {
        if (ticks < 0) throw new IllegalArgumentException(name + " cannot be negative");
        try {
            return TICK.multipliedBy(ticks);
        } catch (ArithmeticException overflow) {
            throw new IllegalArgumentException(name + " is too large", overflow);
        }
    }

    private static ThreadFactory newNamedFactory(String prefix) {
        AtomicInteger sequence = new AtomicInteger();
        return runnable -> {
            Thread thread = new Thread(runnable, prefix + "-" + sequence.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) return;
        cancelAll();
        synchronous.shutdownNow();
        asynchronous.shutdownNow();
        tasks.clear();
    }

    public boolean isClosed() { return closed.get(); }

    /** Cancels every task currently owned by this scheduler. */
    public void cancelAll() {
        for (Task task : tasks.toArray(Task[]::new)) task.cancel(false);
    }

    /** Returns the number of tracked delayed and repeating tasks. */
    public int taskCount() { return tasks.size(); }

    /** Waits for both executors to terminate after close(). */
    public boolean awaitTermination(Duration timeout) throws InterruptedException {
        Objects.requireNonNull(timeout, "timeout");
        if (timeout.isNegative()) throw new IllegalArgumentException("timeout cannot be negative");
        long total = nanos(timeout, "timeout");
        long started = System.nanoTime();
        if (!synchronous.awaitTermination(total, TimeUnit.NANOSECONDS)) return false;
        long remaining = Math.max(0L, total - (System.nanoTime() - started));
        return asynchronous.awaitTermination(remaining, TimeUnit.NANOSECONDS);
    }

    public static final class Task implements Runnable {
        private final Runnable action;
        private final Set<Task> owner;
        private volatile ScheduledFuture<?> future;

        private Task(Runnable action, Set<Task> owner) {
            this.action = action;
            this.owner = owner;
        }

        private void setFuture(ScheduledFuture<?> future) {
            this.future = future;
            if (future.isDone()) owner.remove(this);
        }

        @Override
        public void run() {
            try {
                if (!isCancelled()) action.run();
            } finally {
                if (future != null && future.isDone()) owner.remove(this);
            }
        }

        public boolean cancel() { return cancel(false); }

        public boolean cancel(boolean mayInterruptIfRunning) {
            ScheduledFuture<?> current = future;
            boolean cancelled = current != null && current.cancel(mayInterruptIfRunning);
            owner.remove(this);
            return cancelled;
        }

        public boolean isCancelled() { return future != null && future.isCancelled(); }
        public boolean isDone() { return future != null && future.isDone(); }
    }
}

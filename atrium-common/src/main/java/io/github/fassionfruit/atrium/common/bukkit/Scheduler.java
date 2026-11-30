package io.github.fassionfruit.atrium.common.bukkit;

import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public final class Scheduler implements AutoCloseable {
    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(2);
    private final Set<ScheduledFuture<?>> tasks = ConcurrentHashMap.newKeySet();
    public Task run(Runnable action) { return schedule(action, Duration.ZERO, null); }
    public Task runLater(Runnable action, Duration delay) { return schedule(action, delay, null); }
    public Task runRepeating(Runnable action, Duration delay, Duration period) { return schedule(action, delay, period); }
    private Task schedule(Runnable action, Duration delay, Duration period) {
        Runnable checked = () -> { if (!Thread.currentThread().isInterrupted()) action.run(); };
        ScheduledFuture<?> future = period == null ? executor.schedule(checked, delay.toNanos(), TimeUnit.NANOSECONDS) : executor.scheduleAtFixedRate(checked, delay.toNanos(), period.toNanos(), TimeUnit.NANOSECONDS);
        tasks.add(future); return new Task(future, tasks);
    }
    @Override public void close() { tasks.forEach(task -> task.cancel(false)); executor.shutdownNow(); }
    public static final class Task {
        private final ScheduledFuture<?> future; private final Set<ScheduledFuture<?>> owner;
        private Task(ScheduledFuture<?> future, Set<ScheduledFuture<?>> owner) { this.future = future; this.owner = owner; }
        public boolean cancel() { return cancel(false); }
        private boolean cancel(boolean ignored) { boolean result = future.cancel(ignored); owner.remove(future); return result; }
        public boolean cancelled() { return future.isCancelled(); }
        public boolean done() { return future.isDone(); }
    }
}

package io.github.atriummc.atrium.common.scheduler;

import java.util.Objects;
import java.util.concurrent.Future;

/** Handle for a scheduled or asynchronous operation. */
public final class Task {
    private final Future<?> future;

    Task(Future<?> future) { this.future = Objects.requireNonNull(future, "future"); }

    public boolean cancel() { return future.cancel(false); }
    public boolean cancel(boolean mayInterruptIfRunning) { return future.cancel(mayInterruptIfRunning); }
    public boolean isCancelled() { return future.isCancelled(); }
    public boolean isDone() { return future.isDone(); }
}

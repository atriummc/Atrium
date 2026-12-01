package io.github.atriummc.atrium.common.operation;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/** Idempotent, ordered graceful shutdown coordinator. */
public final class ShutdownCoordinator implements AutoCloseable {
    private final List<Closeable> components = new ArrayList<>();
    private final AtomicBoolean stopping = new AtomicBoolean();
    private final AtriumLogger logger;
    public ShutdownCoordinator(AtriumLogger logger) { this.logger = Objects.requireNonNull(logger, "logger"); }
    public synchronized ShutdownCoordinator register(String name, Action component) {
        if (stopping.get()) throw new IllegalStateException("Shutdown already started");
        components.add(new Closeable(Objects.requireNonNull(name, "name"), Objects.requireNonNull(component, "component"))); return this;
    }
    public boolean isStopping() { return stopping.get(); }
    public void installHook() { Runtime.getRuntime().addShutdownHook(new Thread(this::close, "Atrium-Shutdown")); }
    public void close(Duration timeout) {
        if (!stopping.compareAndSet(false, true)) return;
        List<Closeable> snapshot; synchronized (this) { snapshot = List.copyOf(components); }
        long deadline = System.nanoTime() + timeout.toNanos();
        for (int i = snapshot.size() - 1; i >= 0; i--) {
            Closeable component = snapshot.get(i);
            try { component.action.run(); logger.info("Stopped " + component.name); }
            catch (RuntimeException error) { logger.log(java.util.logging.Level.WARNING, "Failed to stop " + component.name, error); }
            if (System.nanoTime() > deadline) { logger.warning("Graceful shutdown timeout exceeded"); break; }
        }
    }
    @Override public void close() { close(Duration.ofSeconds(30)); }
    @FunctionalInterface public interface Action { void run(); }
    public static final class Closeable { private final String name; private final Action action; private Closeable(String name, Action action) { this.name = name; this.action = action; } }
}

package io.github.atriummc.atrium.common.bukkit;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class EventBus {
    private final Map<Class<?>, CopyOnWriteArrayList<Handler<?>>> handlers = new ConcurrentHashMap<>();

    public <E extends AtriumEvent> AutoCloseable register(Class<E> type, Priority priority, Consumer<E> listener) {
        return register(type, priority, false, listener);
    }

    public <E extends AtriumEvent> AutoCloseable register(Class<E> type, Priority priority,
                                                          boolean ignoreCancelled, Consumer<E> listener) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(listener, "listener");
        var handler = new Handler<E>(priority, ignoreCancelled, listener);
        handlers.computeIfAbsent(type, ignored -> new CopyOnWriteArrayList<>()).add(handler);
        handlers.get(type).sort((left, right) -> left.priority().compareTo(right.priority()));
        return () -> handlers.computeIfPresent(type, (ignored, registered) -> {
            registered.remove(handler);
            return registered.isEmpty() ? null : registered;
        });
    }

    @SuppressWarnings("unchecked")
    public <E extends AtriumEvent> void dispatch(E event) {
        for (var handler : handlers.getOrDefault(event.getClass(), new CopyOnWriteArrayList<>())) {
            if (event instanceof CancellableEvent cancellable
                    && cancellable.cancelled() && handler.ignoreCancelled()) continue;
            ((Consumer<E>) handler.listener()).accept(event);
        }
    }

    private record Handler<E>(Priority priority, boolean ignoreCancelled, Consumer<E> listener) { }
    public enum Priority { LOWEST, LOW, NORMAL, HIGH, HIGHEST, MONITOR }
}

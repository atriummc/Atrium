package io.github.atriummc.atrium.common.bukkit;

public interface CancellableEvent extends AtriumEvent, org.bukkit.event.Cancellable {
    boolean cancelled();
    void cancelled(boolean value);

    @Override default boolean isCancelled() { return cancelled(); }
    @Override default void setCancelled(boolean value) { cancelled(value); }
}

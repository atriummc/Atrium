package io.github.atriummc.atrium.common.bukkit;

public interface CancellableEvent extends AtriumEvent {
    boolean cancelled();
    void cancelled(boolean value);
}

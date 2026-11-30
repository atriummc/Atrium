package io.github.fassionfruit.atrium.common.bukkit;

public interface CancellableEvent extends AtriumEvent {
    boolean cancelled();
    void cancelled(boolean value);
}

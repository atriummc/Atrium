package io.github.atriummc.atrium.common.event.entity;

import io.github.atriummc.atrium.common.bukkit.CancellableEvent;
import io.github.atriummc.atrium.common.entity.Entity;

/** Fired before an entity is added to a world. */
public final class EntitySpawnEvent extends EntityEvent implements CancellableEvent {
    private boolean cancelled;

    public EntitySpawnEvent(Entity entity) { super(entity); }

    @Override public boolean cancelled() { return cancelled; }
    @Override public void cancelled(boolean value) { cancelled = value; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean value) { cancelled = value; }
}

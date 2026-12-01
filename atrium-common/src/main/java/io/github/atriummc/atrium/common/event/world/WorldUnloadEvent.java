package io.github.atriummc.atrium.common.event.world;

import io.github.atriummc.atrium.common.world.World;

/** Fired before a world is removed from the server. */
public final class WorldUnloadEvent extends WorldEvent {
    private boolean cancelled;

    public WorldUnloadEvent(World world) { super(world); }

    public boolean cancelled() { return cancelled; }
    public void cancelled(boolean value) { cancelled = value; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean value) { cancelled = value; }
}

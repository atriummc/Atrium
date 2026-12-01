package io.github.atriummc.atrium.common.event.world;

import io.github.atriummc.atrium.common.world.World;

/** Fired after a world becomes available to the server. */
public final class WorldLoadEvent extends WorldEvent {
    public WorldLoadEvent(World world) { super(world); }
}

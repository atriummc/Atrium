package io.github.atriummc.atrium.common.event.world;

import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import io.github.atriummc.atrium.common.world.World;
import java.util.Objects;

/** Base type for events associated with a world. */
public abstract class WorldEvent implements AtriumEvent {
    private final World world;

    protected WorldEvent(World world) {
        this.world = Objects.requireNonNull(world, "world");
    }

    public final World world() { return world; }
    public final World getWorld() { return world; }
}

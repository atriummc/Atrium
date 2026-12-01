package io.github.atriummc.atrium.common.event.block;

import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import io.github.atriummc.atrium.common.world.BlockPos;
import io.github.atriummc.atrium.common.world.BlockState;
import io.github.atriummc.atrium.common.world.World;
import java.util.Objects;

/** Base type for events concerning a block position and its state. */
public abstract class BlockEvent implements AtriumEvent {
    private final World world;
    private final BlockPos position;
    private final BlockState oldState;

    protected BlockEvent(World world, BlockPos position, BlockState oldState) {
        this.world = Objects.requireNonNull(world, "world");
        this.position = Objects.requireNonNull(position, "position");
        this.oldState = Objects.requireNonNull(oldState, "oldState");
    }

    public final World world() { return world; }
    public final World getWorld() { return world; }
    public final BlockPos position() { return position; }
    public final BlockPos getPosition() { return position; }
    public final BlockState oldState() { return oldState; }
    public final BlockState getOldState() { return oldState; }
}

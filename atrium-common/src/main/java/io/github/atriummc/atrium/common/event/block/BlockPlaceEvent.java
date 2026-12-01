package io.github.atriummc.atrium.common.event.block;

import io.github.atriummc.atrium.common.bukkit.CancellableEvent;
import io.github.atriummc.atrium.common.entity.Player;
import io.github.atriummc.atrium.common.world.BlockPos;
import io.github.atriummc.atrium.common.world.BlockState;
import io.github.atriummc.atrium.common.world.World;

/** Fired before a block is placed or changed. */
public final class BlockPlaceEvent extends BlockEvent implements CancellableEvent {
    private final Player player;
    private final BlockState newState;
    private boolean cancelled;

    public BlockPlaceEvent(World world, BlockPos position, BlockState oldState, BlockState newState, Player player) {
        super(world, position, oldState);
        this.newState = java.util.Objects.requireNonNull(newState, "newState");
        this.player = player;
    }

    public BlockState newState() { return newState; }
    public BlockState getNewState() { return newState; }
    public Player player() { return player; }
    public Player getPlayer() { return player; }
    @Override public boolean cancelled() { return cancelled; }
    @Override public void cancelled(boolean value) { cancelled = value; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean value) { cancelled = value; }
}

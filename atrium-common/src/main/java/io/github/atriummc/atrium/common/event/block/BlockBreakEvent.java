package io.github.atriummc.atrium.common.event.block;

import io.github.atriummc.atrium.common.bukkit.CancellableEvent;
import io.github.atriummc.atrium.common.entity.Player;
import io.github.atriummc.atrium.common.world.BlockPos;
import io.github.atriummc.atrium.common.world.BlockState;
import io.github.atriummc.atrium.common.world.World;

/** Fired before a block is broken. */
public final class BlockBreakEvent extends BlockEvent implements CancellableEvent {
    private final Player player;
    private boolean cancelled;

    public BlockBreakEvent(World world, BlockPos position, BlockState oldState, Player player) {
        super(world, position, oldState);
        this.player = player;
    }

    public Player player() { return player; }
    public Player getPlayer() { return player; }
    @Override public boolean cancelled() { return cancelled; }
    @Override public void cancelled(boolean value) { cancelled = value; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean value) { cancelled = value; }
}

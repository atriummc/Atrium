package io.github.atriummc.atrium.common.event.world;

import io.github.atriummc.atrium.common.entity.Player;
import io.github.atriummc.atrium.common.event.block.BlockBreakEvent;
import io.github.atriummc.atrium.common.event.block.BlockPlaceEvent;
import io.github.atriummc.atrium.common.world.BlockPos;
import io.github.atriummc.atrium.common.world.BlockState;
import io.github.atriummc.atrium.common.world.World;
import org.junit.jupiter.api.Test;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class WorldBlockEventTest {
    @Test void worldEventsExposeWorldAndUnloadIsCancellable() {
        World world = world();
        var load = new WorldLoadEvent(world);
        var unload = new WorldUnloadEvent(world);
        assertSame(world, load.getWorld());
        assertFalse(unload.isCancelled());
        unload.setCancelled(true);
        assertTrue(unload.cancelled());
    }

    @Test void blockEventsExposeStatesAndCancellation() {
        World world = world();
        BlockPos position = new BlockPos(1, 64, -2);
        BlockState stone = new BlockState("minecraft:stone");
        BlockState dirt = new BlockState("minecraft:dirt");
        var place = new BlockPlaceEvent(world, position, stone, dirt, null);
        var breakEvent = new BlockBreakEvent(world, position, stone, null);
        assertSame(world, place.world());
        assertEquals(position, place.getPosition());
        assertEquals(dirt, place.getNewState());
        assertEquals(stone, breakEvent.getOldState());
        breakEvent.setCancelled(true);
        assertTrue(breakEvent.cancelled());
    }

    private static World world() {
        return new World() {
            public io.github.atriummc.atrium.common.world.WorldKey key() { return io.github.atriummc.atrium.common.world.WorldKey.parse("minecraft:overworld"); }
            public String name() { return "world"; }
            public long gameTime() { return 0; }
            public BlockState blockAt(BlockPos position) { return new BlockState("minecraft:air"); }
            public boolean setBlock(BlockPos position, BlockState state) { return true; }
            public Collection<? extends io.github.atriummc.atrium.common.entity.Entity> entities() { return List.of(); }
            public Optional<? extends io.github.atriummc.atrium.common.entity.Entity> entity(UUID id) { return Optional.empty(); }
        };
    }
}

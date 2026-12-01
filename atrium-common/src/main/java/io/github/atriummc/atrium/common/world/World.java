package io.github.atriummc.atrium.common.world;

import io.github.atriummc.atrium.common.entity.Entity;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/** Common world contract implemented by Fabric and NeoForge adapters. */
public interface World {
    WorldKey key();
    String name();
    long gameTime();
    BlockState blockAt(BlockPos position);
    boolean setBlock(BlockPos position, BlockState state);
    Collection<? extends Entity> entities();
    Optional<? extends Entity> entity(UUID id);
    default boolean isChunkLoaded(int chunkX, int chunkZ) { return true; }
}

package io.github.atriummc.atrium.common.world;

import io.github.atriummc.atrium.common.entity.Entity;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/** Common world contract implemented by Fabric and NeoForge adapters. */
public interface World {
    WorldKey key();
    default String name() { return key().toString(); }
    long gameTime();
    BlockState blockAt(BlockPos position);
    boolean setBlock(BlockPos position, BlockState state);
    default Collection<? extends Entity> entities() { return java.util.List.of(); }
    default Optional<? extends Entity> entity(UUID id) {
        return id == null ? Optional.empty() : entities().stream().filter(entity -> id.equals(entity.id())).findFirst();
    }
    default boolean isChunkLoaded(int chunkX, int chunkZ) { return false; }
}

package io.github.atriummc.atrium.neoforge;

import io.github.atriummc.atrium.common.entity.Entity;
import io.github.atriummc.atrium.common.world.BlockPos;
import io.github.atriummc.atrium.common.world.BlockState;
import io.github.atriummc.atrium.common.world.Location;
import io.github.atriummc.atrium.common.world.World;
import io.github.atriummc.atrium.common.world.WorldKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Adapter exposing a NeoForge level to the loader-neutral Atrium world API. */
public final class NeoForgeWorld implements World {
    private final net.minecraft.world.level.Level level;

    public NeoForgeWorld(net.minecraft.world.level.Level level) {
        this.level = level;
    }

    public net.minecraft.world.level.Level nativeLevel() { return level; }

    @Override public WorldKey key() {
        ResourceLocation id = level.dimension().location();
        return new WorldKey(id.getNamespace(), id.getPath());
    }

    @Override public String name() { return level.dimension().location().toString(); }
    @Override public long gameTime() { return level.getGameTime(); }
    @Override public BlockState blockAt(BlockPos position) { return state(level.getBlockState(nativePos(position))); }
    @Override public boolean setBlock(BlockPos position, BlockState state) {
        var block = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(state.type()));
        if (block == null) return false;
        return level.setBlock(nativePos(position), block.defaultBlockState(), 3);
    }
    @Override public Collection<? extends Entity> entities() {
        return all().stream().map(NeoForgeEntityBridge.EntityAdapter::new).toList();
    }
    @Override public Optional<? extends Entity> entity(UUID id) {
        if (id == null) return Optional.empty();
        return all().stream()
                .filter(entity -> id.equals(entity.getUUID()))
                .findFirst().map(entity -> new NeoForgeEntityBridge.EntityAdapter(entity));
    }
    private java.util.List<net.minecraft.world.entity.Entity> all() {
        var bounds = new net.minecraft.world.phys.AABB(-3.0E7, -2.0E7, -3.0E7, 3.0E7, 2.0E7, 3.0E7);
        return level.getEntities(
                net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.Entity.class),
                bounds, ignored -> true);
    }
    @Override public boolean isChunkLoaded(int chunkX, int chunkZ) { return level.hasChunk(chunkX, chunkZ); }

    static net.minecraft.core.BlockPos nativePos(BlockPos pos) { return new net.minecraft.core.BlockPos(pos.x(), pos.y(), pos.z()); }
    static BlockPos position(net.minecraft.core.BlockPos pos) { return new BlockPos(pos.getX(), pos.getY(), pos.getZ()); }
    static BlockState state(net.minecraft.world.level.block.state.BlockState state) {
        var properties = new java.util.LinkedHashMap<String, String>();
        for (var entry : state.getValues().entrySet()) {
            properties.put(entry.getKey().getName(), entry.getValue().toString());
        }
        return new BlockState(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(), properties);
    }
}

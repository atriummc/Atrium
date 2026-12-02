package io.github.fassionfruit.atrium.fabric;

import io.github.atriummc.atrium.common.world.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;

final class FabricWorld implements World {
    private final ServerWorld world;
    FabricWorld(ServerWorld world) { this.world = world; }
    @Override public WorldKey key() { var id = world.getRegistryKey().getValue(); return new WorldKey(id.getNamespace(), id.getPath()); }
    @Override public long gameTime() { return world.getTime(); }
    @Override public BlockState blockAt(BlockPos pos) {
        return state(world.getBlockState(nativePos(pos)));
    }
    @Override public boolean setBlock(BlockPos pos, BlockState state) {
        var block = Registries.BLOCK.get(Identifier.of(state.type()));
        if (block == null) return false;
        var nativeState = block.getDefaultState();
        for (var entry : state.properties().entrySet()) {
            var property = block.getStateManager().getProperty(entry.getKey());
            if (property == null) continue;
            nativeState = apply(nativeState, property, entry.getValue());
        }
        return world.setBlockState(nativePos(pos), nativeState, net.minecraft.block.Block.NOTIFY_ALL);
    }
    @Override public boolean isChunkLoaded(int x, int z) { return world.isChunkLoaded(x, z); }

    private static net.minecraft.util.math.BlockPos nativePos(BlockPos pos) {
        return new net.minecraft.util.math.BlockPos(pos.x(), pos.y(), pos.z());
    }
    private static BlockState state(net.minecraft.block.BlockState state) {
        var properties = new java.util.LinkedHashMap<String, String>();
        for (var entry : state.getEntries().entrySet()) properties.put(entry.getKey().getName(), entry.getValue().toString());
        return new BlockState(Registries.BLOCK.getId(state.getBlock()).toString(), properties);
    }
    private static <T extends Comparable<T>> net.minecraft.block.BlockState apply(
            net.minecraft.block.BlockState state, Property<T> property, String value) {
        return property.parse(value).map(parsed -> state.with(property, parsed)).orElse(state);
    }
}

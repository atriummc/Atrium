package io.github.fassionfruit.atrium.fabric;

import io.github.atriummc.atrium.common.event.world.WorldLoadEvent;
import io.github.atriummc.atrium.common.event.world.WorldUnloadEvent;
import io.github.atriummc.atrium.common.world.WorldKey;
import net.minecraft.server.world.ServerWorld;

final class FabricWorldAdapter {
    private FabricWorldAdapter() {}
    static WorldLoadEvent loadEvent(ServerWorld world) { return new WorldLoadEvent(new FabricWorld(world)); }
    static WorldUnloadEvent unloadEvent(ServerWorld world) { return new WorldUnloadEvent(new FabricWorld(world)); }
}

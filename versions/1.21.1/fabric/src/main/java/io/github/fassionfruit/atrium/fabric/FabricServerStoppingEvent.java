package io.github.fassionfruit.atrium.fabric;

import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import net.minecraft.server.MinecraftServer;

public record FabricServerStoppingEvent(MinecraftServer server) implements AtriumEvent { }

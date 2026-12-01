package io.github.fassionfruit.atrium.fabric;

import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import net.minecraft.server.MinecraftServer;

public record FabricServerStartedEvent(MinecraftServer server) implements AtriumEvent { }

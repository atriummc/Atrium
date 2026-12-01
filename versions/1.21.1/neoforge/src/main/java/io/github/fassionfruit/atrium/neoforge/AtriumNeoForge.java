package io.github.fassionfruit.atrium.neoforge;

import io.github.atriummc.atrium.common.AtriumPlatform;
import io.github.atriummc.atrium.common.Lifecycle;
import io.github.atriummc.atrium.common.bukkit.Plugin;
import io.github.atriummc.atrium.common.bukkit.PluginLoader;
import io.github.atriummc.atrium.common.bukkit.PluginManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/** NeoForge-only bootstrap; no Fabric classes or services are referenced. */
@Mod(AtriumNeoForge.MOD_ID)
public final class AtriumNeoForge {
    public static final String MOD_ID = "atrium_neoforge";
    private static final Logger LOGGER = LoggerFactory.getLogger("AtriumMC/NeoForge");
    private final Lifecycle lifecycle = new Lifecycle();
    private final AtriumPlatform platform = new AtriumPlatform(AtriumPlatform.Loader.NEOFORGE, "1.21.1");
    private final PluginManager pluginManager = new PluginManager();
    private final PluginLoader pluginLoader = new PluginLoader();
    private final NeoForgeBridge bridge = new NeoForgeBridge();
    private final NeoForgeEntityBridge entityBridge = new NeoForgeEntityBridge(bridge.events());

    public AtriumNeoForge(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(entityBridge::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(entityBridge::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(entityBridge::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(this::onLevelLoad);
        NeoForge.EVENT_BUS.addListener(this::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(this::onBlockBreak);
        NeoForge.EVENT_BUS.addListener(this::onBlockPlace);
        NeoForge.EVENT_BUS.addListener(bridge::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(bridge::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(bridge::onServerChat);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        bridge.registerCommands(event);
    }

    private void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof net.minecraft.world.level.Level level) {
            bridge.dispatch(new io.github.atriummc.atrium.common.event.world.WorldLoadEvent(new NeoForgeWorld(level)));
        }
    }

    private void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof net.minecraft.world.level.Level level) {
            bridge.dispatch(new io.github.atriummc.atrium.common.event.world.WorldUnloadEvent(new NeoForgeWorld(level)));
        }
    }

    private void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
        var world = new NeoForgeWorld(level);
        var common = new io.github.atriummc.atrium.common.event.block.BlockBreakEvent(
                world, NeoForgeWorld.position(event.getPos()), NeoForgeWorld.state(event.getState()), null);
        bridge.dispatch(common);
        event.setCanceled(common.cancelled());
    }

    private void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof net.minecraft.world.level.Level level)) return;
        var world = new NeoForgeWorld(level);
        var common = new io.github.atriummc.atrium.common.event.block.BlockPlaceEvent(
                world, NeoForgeWorld.position(event.getPos()), NeoForgeWorld.state(event.getPlacedAgainst()),
                NeoForgeWorld.state(event.getPlacedBlock()), null);
        bridge.dispatch(common);
        event.setCanceled(common.cancelled());
    }

    private void onServerStarted(ServerStartedEvent event) {
        lifecycle.start();
        bridge.dispatch(new NeoForgeBridge.ServerStarted());
        try {
            pluginManager.enableAll(pluginLoader.load(Path.of("plugins"), getClass().getClassLoader()));
        } catch (Exception failure) {
            LOGGER.error("Failed to load Atrium plugins", failure);
        }
        LOGGER.info("AtriumMC NeoForge server started: {}", platform.minecraftVersion());
    }

    private void onServerStopping(ServerStoppingEvent event) {
        bridge.dispatch(new NeoForgeBridge.ServerStopping());
        if (lifecycle.state() == Lifecycle.State.STARTED) lifecycle.stop();
        pluginManager.disableAll();
        try {
            pluginLoader.close();
        } catch (Exception failure) {
            LOGGER.warn("Failed to close Atrium plugin class loaders", failure);
        }
        LOGGER.info("AtriumMC NeoForge server stopping");
    }
}

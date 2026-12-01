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

    public AtriumNeoForge(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        bridge.registerCommands(event);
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

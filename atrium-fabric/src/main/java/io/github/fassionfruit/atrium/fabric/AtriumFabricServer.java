package io.github.fassionfruit.atrium.fabric;

import io.github.atriummc.atrium.common.AtriumPlatform;
import io.github.atriummc.atrium.common.Lifecycle;
import io.github.atriummc.atrium.common.bukkit.Plugin;
import io.github.atriummc.atrium.common.bukkit.PluginLoader;
import io.github.atriummc.atrium.common.bukkit.PluginManager;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class AtriumFabricServer implements DedicatedServerModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("AtriumMC/Fabric");
    private final Lifecycle lifecycle = new Lifecycle();
    private final PluginManager pluginManager = new PluginManager();
    private final PluginLoader pluginLoader = new PluginLoader();
    private final FabricAtriumBridge bridge = new FabricAtriumBridge();
    private boolean pluginsLoaded;

    @Override
    public void onInitializeServer() {
        var platform = new AtriumPlatform(AtriumPlatform.Loader.FABRIC, "1.21.1");
        bridge.registerCallbacks();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> loadPlugins());
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            lifecycle.start();
            bridge.dispatch(new FabricServerStartedEvent(server));
            loadPlugins();
            LOGGER.info("AtriumMC Fabric server started: {}", platform.minecraftVersion());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            bridge.dispatch(new FabricServerStoppingEvent(server));
            pluginManager.disableAll();
            try {
                pluginLoader.close();
            } catch (Exception failure) {
                LOGGER.warn("Failed to close Atrium plugin class loaders", failure);
            }
            if (lifecycle.state() == Lifecycle.State.STARTED) lifecycle.stop();
            LOGGER.info("AtriumMC Fabric server stopped");
        });
    }

    private void loadPlugins() {
        if (pluginsLoaded) return;
        try {
            pluginManager.enableAll(pluginLoader.load(Path.of("plugins"), getClass().getClassLoader()));
            pluginsLoaded = true;
        } catch (Exception failure) {
            LOGGER.error("Failed to load Atrium plugins", failure);
        }
    }
}

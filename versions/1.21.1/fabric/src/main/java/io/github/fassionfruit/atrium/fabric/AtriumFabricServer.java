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

    @Override
    public void onInitializeServer() {
        var platform = new AtriumPlatform(AtriumPlatform.Loader.FABRIC, "1.21.1");
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            lifecycle.start();
            try {
                for (Plugin plugin : pluginLoader.load(Path.of("plugins"), getClass().getClassLoader())) {
                    pluginManager.enable(plugin);
                }
            } catch (Exception failure) {
                LOGGER.error("Failed to load Atrium plugins", failure);
            }
            LOGGER.info("AtriumMC Fabric server started: {}", platform.minecraftVersion());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            pluginManager.disableAll();
            if (lifecycle.state() == Lifecycle.State.STARTED) lifecycle.stop();
            LOGGER.info("AtriumMC Fabric server stopped");
        });
    }
}

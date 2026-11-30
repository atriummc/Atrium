package io.github.fassionfruit.atrium.fabric;

import io.github.fassionfruit.atrium.common.AtriumPlatform;
import io.github.fassionfruit.atrium.common.Lifecycle;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AtriumFabricServer implements DedicatedServerModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("AtriumMC/Fabric");
    private final Lifecycle lifecycle = new Lifecycle();

    @Override
    public void onInitializeServer() {
        var platform = new AtriumPlatform(AtriumPlatform.Loader.FABRIC, "1.21.1");
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            lifecycle.start();
            LOGGER.info("AtriumMC Fabric server started: {}", platform.minecraftVersion());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (lifecycle.state() == Lifecycle.State.STARTED) lifecycle.stop();
            LOGGER.info("AtriumMC Fabric server stopped");
        });
    }
}

package io.github.fassionfruit.atrium.neoforge;

import io.github.fassionfruit.atrium.common.AtriumPlatform;
import io.github.fassionfruit.atrium.common.Lifecycle;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NeoForge-only bootstrap; no Fabric classes or services are referenced. */
@Mod(AtriumNeoForge.MOD_ID)
public final class AtriumNeoForge {
    public static final String MOD_ID = "atrium_neoforge";
    private static final Logger LOGGER = LoggerFactory.getLogger("AtriumMC/NeoForge");
    private final Lifecycle lifecycle = new Lifecycle();
    private final AtriumPlatform platform = new AtriumPlatform(AtriumPlatform.Loader.NEOFORGE, "1.21.1");

    public AtriumNeoForge(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(this::onServerStarted);
        NeoForge.EVENT_BUS.addListener(this::onServerStopping);
    }

    private void onServerStarted(ServerStartedEvent event) {
        lifecycle.start();
        LOGGER.info("AtriumMC NeoForge server started: {}", platform.minecraftVersion());
    }

    private void onServerStopping(ServerStoppingEvent event) {
        if (lifecycle.state() == Lifecycle.State.STARTED) lifecycle.stop();
        LOGGER.info("AtriumMC NeoForge server stopping");
    }
}

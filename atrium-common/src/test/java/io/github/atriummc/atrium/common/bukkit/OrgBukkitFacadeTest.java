package io.github.atriummc.atrium.common.bukkit;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class OrgBukkitFacadeTest {
    @Test void bukkitJavaPluginUsesExistingAtriumLifecycle() {
        Demo plugin = new Demo();
        assertInstanceOf(org.bukkit.plugin.java.JavaPlugin.class, plugin);
        assertInstanceOf(io.github.atriummc.atrium.common.bukkit.Plugin.class, plugin);
        assertTrue(plugin instanceof org.bukkit.plugin.Plugin);
        PluginManager manager = new PluginManager();
        ((io.github.atriummc.atrium.common.bukkit.JavaPlugin) plugin).initialize(
                plugin.description(), new java.io.File("build/test-plugins/org-demo"), manager);
        assertTrue(plugin.getServer() instanceof org.bukkit.Server);
        assertNotNull(plugin.getServer().getPluginManager());
    }

    private static final class Demo extends org.bukkit.plugin.java.JavaPlugin {
    }
    @Test void bukkitSchedulerTracksAndCancelsTasksByPlugin() throws Exception {
        Demo plugin = new Demo();
        PluginManager manager = new PluginManager();
        manager.enable(plugin);
        java.util.concurrent.CountDownLatch ran = new java.util.concurrent.CountDownLatch(1);
        org.bukkit.scheduler.BukkitTask task = manager.getScheduler().runTaskLater(plugin, ran::countDown, 20);
        assertFalse(task.isCancelled());
        manager.getScheduler().cancelTasks(plugin);
        assertTrue(task.isCancelled());
        assertFalse(ran.await(150, java.util.concurrent.TimeUnit.MILLISECONDS));
        manager.disableAll();
    }
}

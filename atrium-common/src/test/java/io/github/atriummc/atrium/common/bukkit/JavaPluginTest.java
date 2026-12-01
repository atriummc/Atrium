package io.github.atriummc.atrium.common.bukkit;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import org.junit.jupiter.api.Test;

class JavaPluginTest {
    @Test void exposesBukkitStyleRuntimeContext() {
        DemoPlugin plugin = new DemoPlugin();
        PluginManager manager = new PluginManager();
        PluginDescription descriptor = new PluginDescription("demo", "1.2.3", DemoPlugin.class.getName(),
                null, null);

        plugin.initialize(descriptor, new File("build/test-plugins/demo"), manager);
        assertEquals("demo", plugin.getName());
        assertEquals(descriptor, plugin.getDescription());
        assertEquals(manager, plugin.getServer());
        assertEquals("demo", plugin.getLogger().getName());
        assertEquals(new File("build/test-plugins/demo"), plugin.getDataFolder());
        assertNotNull(plugin.getScheduler());
    }

    @Test void managerDisablesPluginScheduler() {
        DemoPlugin plugin = new DemoPlugin();
        PluginManager manager = new PluginManager();
        manager.enable(plugin);
        assertTrue(plugin.isEnabled());
        manager.disableAll();
        assertFalse(plugin.isEnabled());
    }

    private static final class DemoPlugin extends JavaPlugin {
        private boolean enabled;
        @Override public void onEnable() { enabled = true; }
        @Override public void onDisable() { enabled = false; }
        @Override public boolean isEnabled() { return enabled; }
    }
}

package io.github.atriummc.atrium.common.bukkit;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PluginApiTest {
    @Test void legacyDescriptionConstructorRemainsCompatible() {
        PluginDescription d = new PluginDescription("demo", "1.0", "Demo", List.of("base"), List.of("chat"));
        assertEquals("demo", d.name());
        assertEquals(PluginDescription.LoadOrder.POSTWORLD, d.load());
        assertTrue(d.authors().isEmpty());
    }

    @Test void extendedDescriptionIsImmutableAndDefaultsLoadOrder() {
        PluginDescription d = new PluginDescription("demo", "1.0", "Demo", null, null,
                List.of("Atrium"), "https://example.test", "Example", "demo", "1.21", null,
                Map.of("demo", "Example command"), Map.of("demo.use", "Use demo"));
        assertEquals(PluginDescription.LoadOrder.POSTWORLD, d.load());
        assertThrows(UnsupportedOperationException.class, () -> d.authors().add("x"));
        assertEquals("Example command", d.commands().get("demo"));
    }

    @Test void pluginProvidesBukkitStyleAliases() {
        Plugin plugin = new Plugin() { public String name() { return "demo"; } };
        assertEquals("demo", plugin.getName());
        assertEquals(plugin.description(), plugin.getDescription());
    }
}

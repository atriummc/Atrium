package io.github.atriummc.atrium.common.bukkit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;

/** Verifies the minimum plugin.yml/JAR contract shared with Paper plugins. */
class PaperPluginJarIntegrationTest {
    @Test
    void loadsPaperStylePluginJarAndRunsLifecycle() throws Exception {
        Path root = Files.createTempDirectory("atrium-paper-plugin-");
        Path jar = root.resolve("demo-paper-plugin.jar");
        try (JarOutputStream output = new JarOutputStream(Files.newOutputStream(jar))) {
            put(output, "plugin.yml", "name: DemoPaper\nversion: 1.0.0\nmain: "
                    + TestPlugin.class.getName() + "\napi-version: '1.21'\n");
            put(output, "META-INF/services/" + Plugin.class.getName(), TestPlugin.class.getName() + "\n");
            String classFile = TestPlugin.class.getName().replace('.', '/') + ".class";
            try (InputStream input = TestPlugin.class.getClassLoader().getResourceAsStream(classFile)) {
                if (input == null) throw new IOException("Missing test plugin class: " + classFile);
                output.putNextEntry(new JarEntry(classFile));
                input.transferTo(output);
                output.closeEntry();
            }
        }

        PluginLoader loader = new PluginLoader();
        PluginManager manager = new PluginManager();
        var plugins = loader.load(root, getClass().getClassLoader());
        assertEquals(1, plugins.size());
        manager.enableAll(plugins);
        assertTrue(manager.isPluginEnabled("DemoPaper"));
        manager.disableAll();
        loader.close();
    }

    private static void put(JarOutputStream output, String name, String value) throws IOException {
        output.putNextEntry(new JarEntry(name));
        output.write(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        output.closeEntry();
    }

    public static final class TestPlugin implements Plugin {
        @Override public String name() { return "DemoPaper"; }
        @Override public PluginDescription description() {
            return PluginDescription.of("DemoPaper", "1.0.0", getClass().getName());
        }
    }
}

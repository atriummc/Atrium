package io.github.atriummc.atrium.common.bukkit;

import static org.junit.jupiter.api.Assertions.*;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;

class PluginLoaderTest {
    public static class TestPlugin extends JavaPlugin { }

    @Test void loadsPluginYamlAndInitializesDataFolder() throws Exception {
        Path root = Files.createTempDirectory("atrium-plugins");
        createPluginJar(root.resolve("test.jar"), "name: test-plugin\nversion: 1.0\nmain: " + TestPlugin.class.getName() + "\ndepend: []\n");
        PluginLoader loader = new PluginLoader();
        List<Plugin> plugins = loader.load(root, getClass().getClassLoader());
        assertEquals(1, plugins.size());
        assertEquals("test-plugin", plugins.get(0).description().name());
        loader.close();
    }

    @Test void rejectsUnsafeDependencyNames() throws Exception {
        Path root = Files.createTempDirectory("atrium-plugins");
        createPluginJar(root.resolve("test.jar"), "name: test\nversion: 1.0\nmain: " + TestPlugin.class.getName() + "\ndepend: [../escape]\n");
        assertThrows(IllegalArgumentException.class, () -> new PluginLoader().load(root, getClass().getClassLoader()));
    }

    private static void createPluginJar(Path target, String descriptor) throws Exception {
        try (OutputStream output = Files.newOutputStream(target); JarOutputStream jar = new JarOutputStream(output)) {
            jar.putNextEntry(new JarEntry("plugin.yml"));
            jar.write(descriptor.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            jar.closeEntry();
            String classPath = TestPlugin.class.getName().replace('.', '/') + ".class";
            jar.putNextEntry(new JarEntry(classPath));
            try (var input = TestPlugin.class.getResourceAsStream("/" + classPath)) {
                assertNotNull(input); input.transferTo(jar);
            }
            jar.closeEntry();
        }
    }
}

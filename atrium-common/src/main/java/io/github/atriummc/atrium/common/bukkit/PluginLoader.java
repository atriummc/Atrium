package io.github.atriummc.atrium.common.bukkit;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

/** Loads Atrium-native plugins through the standard Java service mechanism. */
public final class PluginLoader {
    private static final String SERVICE = "META-INF/services/" + "io.github.atriummc.atrium.common.bukkit.Plugin";

    public List<Plugin> load(Path pluginsDirectory, ClassLoader parent) throws IOException {
        Files.createDirectories(pluginsDirectory);
        List<Plugin> loaded = new ArrayList<>();
        try (var jars = Files.list(pluginsDirectory)) {
            for (Path jar : jars.filter(path -> path.getFileName().toString().endsWith(".jar")).toList()) {
                try (URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, parent)) {
                    if (loader.getResource(SERVICE) == null) continue;
                    ServiceLoader.load(Plugin.class, loader).forEach(loaded::add);
                }
            }
        }
        return List.copyOf(loaded);
    }
}

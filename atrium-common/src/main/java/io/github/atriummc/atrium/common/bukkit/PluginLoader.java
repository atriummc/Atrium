package io.github.atriummc.atrium.common.bukkit;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.io.InputStream;
import java.util.Properties;
import java.util.regex.Pattern;
import java.lang.reflect.Modifier;
import java.util.Objects;

/** Loads Atrium-native plugins through the standard Java service mechanism. */
public final class PluginLoader {
    private static final String SERVICE = "META-INF/services/" + "io.github.atriummc.atrium.common.bukkit.Plugin";

    private final List<URLClassLoader> classLoaders = new ArrayList<>();

    public synchronized List<Plugin> load(Path pluginsDirectory, ClassLoader parent) throws IOException {
        Objects.requireNonNull(pluginsDirectory, "pluginsDirectory");
        Objects.requireNonNull(parent, "parent");
        final Path pluginRoot = pluginsDirectory.toAbsolutePath().normalize();
        Files.createDirectories(pluginRoot);
        List<Plugin> loaded = new ArrayList<>();
        try (var jars = Files.list(pluginRoot)) {
            for (Path jar : jars.filter(path -> Files.isRegularFile(path)
                    && path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar")).toList()) {
                URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, parent);
                try {
                    PluginDescription descriptor = readDescription(loader);
                    List<Plugin> discovered = new ArrayList<>();
                    ServiceLoader.load(Plugin.class, loader).forEach(discovered::add);
                    if (discovered.isEmpty() && descriptor != null) {
                        discovered.add(instantiateMain(loader, descriptor.main()));
                    }
                    if (discovered.isEmpty()) { loader.close(); continue; }
                    discovered.forEach(plugin -> {
                        PluginDescription effective = descriptor == null ? plugin.description() : descriptor;
                        if (loaded.stream().anyMatch(existing -> existing.description().name().equalsIgnoreCase(effective.name())))
                            throw new IllegalArgumentException("Duplicate plugin name: " + effective.name());
                        Path dataPath = pluginRoot.resolve(effective.name()).normalize();
                        if (!dataPath.startsWith(pluginRoot))
                            throw new IllegalArgumentException("Plugin name escapes the plugins directory: " + effective.name());
                        if (plugin instanceof JavaPlugin javaPlugin)
                            javaPlugin.initialize(effective, dataPath.toFile(), null);
                        // JavaPlugin already owns the descriptor and runtime context;
                        // wrapping it would hide that context from the plugin instance.
                        loaded.add(plugin instanceof JavaPlugin || descriptor == null
                                ? plugin : new DescribedPlugin(plugin, descriptor));
                    });
                    classLoaders.add(loader);
                } catch (RuntimeException | IOException failure) {
                    loader.close();
                    throw failure;
                }
            }
        }
        return List.copyOf(loaded);
    }

    private static Plugin instantiateMain(URLClassLoader loader, String main) {
        try {
            Class<?> type = Class.forName(main, true, loader);
            if (!Plugin.class.isAssignableFrom(type) || type.isInterface() || Modifier.isAbstract(type.getModifiers()))
                throw new IllegalArgumentException("plugin.yml main must implement Atrium Plugin: " + main);
            return (Plugin) type.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException failure) {
            throw new IllegalArgumentException("Unable to instantiate plugin main: " + main, failure);
        }
    }

    /** Releases plugin class loaders after PluginManager.disableAll(). */
    public synchronized void close() throws IOException {
        IOException failure = null;
        for (URLClassLoader loader : classLoaders) {
            try { loader.close(); } catch (IOException e) { if (failure == null) failure = e; }
        }
        classLoaders.clear();
        if (failure != null) throw failure;
    }

    private static PluginDescription readDescription(URLClassLoader loader) throws IOException {
        try (InputStream input = loader.getResourceAsStream("plugin.yml")) {
            if (input == null) return null;
            Properties values = new Properties();
            Map<String, String> commands = new LinkedHashMap<>();
            Map<String, String> permissions = new LinkedHashMap<>();
            String section = null;
            String entry = null;
            for (String line : new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
                if (line.trim().isEmpty() || line.trim().startsWith("#")) continue;
                int indent = leadingSpaces(line);
                String trimmed = line.trim();
                int colon = trimmed.indexOf(':');
                if (colon <= 0) continue;
                String key = scalar(trimmed.substring(0, colon));
                String value = trimmed.substring(colon + 1).trim();
                if (indent == 0) {
                    section = key.equals("commands") || key.equals("permissions") ? key : null;
                    entry = null;
                    if (section == null) values.setProperty(key, value);
                } else if (section != null) {
                    if (indent <= 2) {
                        entry = key;
                        if (!value.isEmpty()) map(section, commands, permissions, entry, scalar(value));
                    } else if (entry != null && key.equals("description")) {
                        map(section, commands, permissions, entry, scalar(value));
                    }
                }
            }
            String name = values.getProperty("name");
            String version = values.getProperty("version", "0.0.0");
            String main = values.getProperty("main");
            if (name == null || main == null) throw new IllegalArgumentException("plugin.yml requires name and main");
            validateDependencyNames("depend", list(values.getProperty("depend")));
            validateDependencyNames("softdepend", list(values.getProperty("softdepend")));
            return new PluginDescription(name, version, main,
                    list(values.getProperty("depend")), list(values.getProperty("softdepend")),
                    list(values.getProperty("authors", values.getProperty("author"))),
                    scalar(values.getProperty("website")), scalar(values.getProperty("description")),
                    scalar(values.getProperty("prefix")), scalar(values.getProperty("api-version")),
                    load(values.getProperty("load")), commands, permissions);
        }
    }

    private static int leadingSpaces(String line) {
        int count = 0;
        while (count < line.length() && line.charAt(count) == ' ') count++;
        return count;
    }

    private static void map(String section, Map<String, String> commands,
                            Map<String, String> permissions, String key, String value) {
        ("commands".equals(section) ? commands : permissions).put(key, value == null ? "" : value);
    }

    private static String scalar(String value) {
        if (value == null) return null;
        String result = value.trim();
        if ((result.startsWith("\"") && result.endsWith("\"")) || (result.startsWith("'") && result.endsWith("'")))
            result = result.substring(1, result.length() - 1);
        return result.isBlank() ? null : result;
    }

    private static PluginDescription.LoadOrder load(String value) {
        return "STARTUP".equalsIgnoreCase(value == null ? "" : value.trim())
                ? PluginDescription.LoadOrder.STARTUP : PluginDescription.LoadOrder.POSTWORLD;
    }

    private static List<String> list(String value) {
        if (value == null || value.isBlank() || value.equals("[]")) return List.of();
        String clean = value.replaceAll("^[\\[]|[\\]]$", "");
        return Pattern.compile(",").splitAsStream(clean).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private static void validateDependencyNames(String field, List<String> names) {
        for (String dependency : names) {
            if (!dependency.matches("[A-Za-z0-9._-]+"))
                throw new IllegalArgumentException("Invalid " + field + " plugin name: " + dependency);
        }
    }

    private record DescribedPlugin(Plugin delegate, PluginDescription description) implements Plugin {
        public String name() { return description.name(); }
        public PluginDescription description() { return description; }
        public void onEnable() { delegate.onEnable(); }
        public void onDisable() { delegate.onDisable(); }
    }
}

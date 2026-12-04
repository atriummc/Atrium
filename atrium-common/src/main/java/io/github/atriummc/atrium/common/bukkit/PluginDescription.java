package io.github.atriummc.atrium.common.bukkit;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public record PluginDescription(String name, String version, String main,
                                List<String> depend, List<String> softDepend,
                                List<String> authors, String website, String description,
                                String prefix, String apiVersion, LoadOrder load,
                                Map<String, String> commands, Map<String, String> permissions) {
    public enum LoadOrder { STARTUP, POSTWORLD }

    public PluginDescription(String name, String version, String main,
                             List<String> depend, List<String> softDepend) {
        this(name, version, main, depend, softDepend, List.of(), null, null, null,
                null, LoadOrder.POSTWORLD, Map.of(), Map.of());
    }

    public PluginDescription {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(main, "main");
        if (name.isBlank() || version.isBlank() || main.isBlank()) throw new IllegalArgumentException("Plugin descriptor fields must not be blank");
        if (!name.matches("[A-Za-z0-9._-]+")) throw new IllegalArgumentException("Invalid plugin name: " + name);
        if (name.equals(".") || name.equals("..")) throw new IllegalArgumentException("Invalid plugin name: " + name);
        depend = List.copyOf(depend == null ? List.of() : depend);
        softDepend = List.copyOf(softDepend == null ? List.of() : softDepend);
        authors = List.copyOf(authors == null ? List.of() : authors);
        load = load == null ? LoadOrder.POSTWORLD : load;
        commands = Map.copyOf(commands == null ? Map.of() : commands);
        permissions = Map.copyOf(permissions == null ? Map.of() : permissions);
    }
    public static PluginDescription of(String name, String version, String main) { return new PluginDescription(name, version, main, List.of(), List.of()); }
}

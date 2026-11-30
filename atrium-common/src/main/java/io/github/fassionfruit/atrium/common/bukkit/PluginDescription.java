package io.github.fassionfruit.atrium.common.bukkit;

import java.util.List;
import java.util.Objects;

public record PluginDescription(String name, String version, String main,
                                List<String> depend, List<String> softDepend) {
    public PluginDescription {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(main, "main");
        if (name.isBlank() || version.isBlank() || main.isBlank()) throw new IllegalArgumentException("Plugin descriptor fields must not be blank");
        depend = List.copyOf(depend == null ? List.of() : depend);
        softDepend = List.copyOf(softDepend == null ? List.of() : softDepend);
    }
    public static PluginDescription of(String name, String version, String main) { return new PluginDescription(name, version, main, List.of(), List.of()); }
}

package io.github.fassionfruit.atrium.common.bukkit;

public interface Plugin {
    String name();
    default PluginDescription description() { return PluginDescription.of(name(), "0.0.0", getClass().getName()); }
    default void onEnable() { }
    default void onDisable() { }
}

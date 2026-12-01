package io.github.atriummc.atrium.common.bukkit;

public interface Plugin {
    String name();
    /** Bukkit-style alias for integrations that use bean naming. */
    default String getName() { return description().name(); }

    default PluginDescription description() { return PluginDescription.of(name(), "0.0.0", getClass().getName()); }
    default PluginDescription getDescription() { return description(); }
    default boolean isEnabled() { return false; }
    default void onEnable() { }
    default void onDisable() { }
}

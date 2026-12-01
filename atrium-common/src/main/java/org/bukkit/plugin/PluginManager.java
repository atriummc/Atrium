package org.bukkit.plugin;

import java.util.Collection;

public interface PluginManager {
    void registerEvents(Object listener, Plugin plugin);
    Plugin getPlugin(String name);
    Collection<? extends Plugin> getPlugins();
    boolean isPluginEnabled(String name);
}

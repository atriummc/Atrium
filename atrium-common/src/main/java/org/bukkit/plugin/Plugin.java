package org.bukkit.plugin;

/** Minimal Bukkit plugin contract used for source compatibility. */
public interface Plugin {
    String getName();
    boolean isEnabled();
    void onEnable();
    void onDisable();
}

package org.bukkit.plugin.java;

/** Bukkit-named base class backed by Atrium's existing JavaPlugin lifecycle. */
public abstract class JavaPlugin extends io.github.atriummc.atrium.common.bukkit.JavaPlugin
        implements org.bukkit.plugin.Plugin {
    @Override public void onEnable() { }
    @Override public void onDisable() { }
    @Override public String getName() { return super.getName(); }
    @Override public boolean isEnabled() { return super.isEnabled(); }
}

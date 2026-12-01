package org.bukkit;

import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;

/** Minimal Bukkit server facade exposed by Atrium's common runtime. */
public interface Server {
    PluginManager getPluginManager();
    BukkitScheduler getScheduler();
}

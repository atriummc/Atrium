package org.bukkit.command;

/** Marker facade implemented by Atrium's loader-neutral PluginCommand. */
public interface PluginCommand {
    String getName();
    String getDescription();
    String getUsage();
    String getPermission();
    void setExecutor(CommandExecutor executor);
    void setTabCompleter(TabCompleter completer);
}

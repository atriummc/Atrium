package org.bukkit.command;

import java.util.List;

@FunctionalInterface
public interface TabCompleter {
    List<String> onTabComplete(CommandSender sender, PluginCommand command, String alias, String[] args);
}

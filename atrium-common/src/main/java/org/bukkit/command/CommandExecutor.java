package org.bukkit.command;

@FunctionalInterface
public interface CommandExecutor {
    boolean onCommand(CommandSender sender, PluginCommand command, String label, String[] args);
}

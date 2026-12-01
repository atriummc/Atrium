package io.github.atriummc.atrium.common.bukkit;

@FunctionalInterface
public interface CommandExecutor {
    boolean onCommand(CommandSender sender, PluginCommand command, String label, String[] args);
}

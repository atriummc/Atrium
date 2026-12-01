package io.github.atriummc.atrium.common.bukkit;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/** Small, loader-neutral subset of Bukkit's PluginCommand API. */
public class PluginCommand implements org.bukkit.command.PluginCommand {
    private final String name;
    private final String description;
    private final String usage;
    private final String permission;
    private final List<String> aliases;
    private CommandExecutor executor;
    private TabCompleter completer;

    public PluginCommand(String name, String description, String usage, String permission, List<String> aliases) {
        this.name = normalize(name);
        this.description = description == null ? "" : description;
        this.usage = usage == null ? "" : usage;
        this.permission = permission;
        this.aliases = aliases == null ? List.of() : aliases.stream().map(PluginCommand::normalize).distinct().toList();
    }
    public PluginCommand(String name) { this(name, "", "", null, List.of()); }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getUsage() { return usage; }
    public String getPermission() { return permission; }
    public List<String> getAliases() { return aliases; }
    public CommandExecutor getExecutor() { return executor; }
    public TabCompleter getTabCompleter() { return completer; }
    @Override public void setExecutor(org.bukkit.command.CommandExecutor executor) {
        this.executor = executor == null ? null : (sender, command, label, args) -> executor.onCommand(sender, this, label, args);
    }
    @Override public void setTabCompleter(org.bukkit.command.TabCompleter completer) {
        this.completer = completer == null ? null : (sender, command, alias, args) -> completer.onTabComplete(sender, this, alias, args);
    }
    public boolean execute(CommandSender sender, String label, String... args) {
        if (permission != null && !sender.hasPermission(permission)) return false;
        return executor != null && executor.onCommand(sender, this, label, args == null ? new String[0] : args);
    }
    public List<String> tabComplete(CommandSender sender, String alias, String... args) {
        if (completer == null) return List.of();
        List<String> result = completer.onTabComplete(sender, this, alias, args == null ? new String[0] : args);
        return result == null ? List.of() : List.copyOf(result);
    }
    private static String normalize(String value) {
        Objects.requireNonNull(value, "command name");
        String normalized = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (normalized.isBlank() || normalized.contains(" ")) throw new IllegalArgumentException("Invalid command name: " + value);
        return normalized;
    }
}

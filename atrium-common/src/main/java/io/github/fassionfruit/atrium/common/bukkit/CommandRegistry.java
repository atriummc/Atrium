package io.github.fassionfruit.atrium.common.bukkit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CommandRegistry {
    private final Map<String, Command> commands = new LinkedHashMap<>();
    public synchronized void register(String name, Command command) {
        if (name.isBlank()) throw new IllegalArgumentException("Command name is blank");
        if (commands.putIfAbsent(name.toLowerCase(), Objects.requireNonNull(command)) != null) throw new IllegalArgumentException("Duplicate command: " + name);
    }
    public synchronized Result dispatch(String input, CommandSender sender) {
        String trimmed = input.trim(); if (trimmed.isEmpty()) return Result.NOT_FOUND;
        String[] parts = trimmed.split("\\s+"); Command command = commands.get(parts[0].toLowerCase());
        if (command == null) return Result.NOT_FOUND;
        return command.execute(sender, List.of(parts).subList(1, parts.length)) ? Result.EXECUTED : Result.REJECTED;
    }
    public synchronized List<String> tabComplete(String prefix) { List<String> result = new ArrayList<>(); commands.keySet().stream().filter(name -> name.startsWith(prefix.toLowerCase())).forEach(result::add); return List.copyOf(result); }
    public enum Result { EXECUTED, REJECTED, NOT_FOUND }
    @FunctionalInterface public interface Command { boolean execute(CommandSender sender, List<String> arguments); }
    @FunctionalInterface public interface CommandSender { void sendMessage(String message); }
}

package io.github.atriummc.atrium.common.command;

import java.util.*;

/** Thread-safe, loader-neutral command registration and dispatch API. */
public final class CommandRegistry {
    private final Map<String, CommandSpec> commands = new LinkedHashMap<>();
    public synchronized void register(CommandSpec command) {
        Objects.requireNonNull(command);
        List<String> names = new ArrayList<>(); names.add(command.name()); names.addAll(command.aliases());
        for (String name : names) if (commands.containsKey(name)) throw new IllegalArgumentException("Duplicate command: " + name);
        names.forEach(name -> commands.put(name, command));
    }
    public synchronized boolean unregister(String name) {
        CommandSpec command = commands.get(CommandSpec.normalize(name)); if (command == null) return false;
        commands.values().removeIf(value -> value == command); return true;
    }
    public synchronized Optional<CommandSpec> find(String name) { return Optional.ofNullable(commands.get(CommandSpec.normalize(name))); }
    public CommandResult dispatch(String input, CommandSender sender) {
        Objects.requireNonNull(sender); List<String> parts = tokenize(input); if (parts.isEmpty()) return CommandResult.NOT_FOUND;
        CommandSpec command = find(parts.get(0)).orElse(null); if (command == null) return CommandResult.NOT_FOUND;
        if (!sender.hasPermission(command.permission())) return CommandResult.NO_PERMISSION;
        CommandContext context = new CommandContext(sender, parts.get(0), parts.subList(1, parts.size()));
        return command.executor().execute(context) ? CommandResult.EXECUTED : CommandResult.REJECTED;
    }
    public List<String> tabComplete(String input, CommandSender sender) {
        List<String> parts = tokenize(input); if (parts.isEmpty()) return List.of();
        if (parts.size() == 1 && !input.endsWith(" ")) return commandsStarting(parts.get(0));
        CommandSpec command = find(parts.get(0)).orElse(null); if (command == null || !sender.hasPermission(command.permission()) || command.completer() == null) return List.of();
        return List.copyOf(command.completer().complete(new CommandContext(sender, parts.get(0), parts.subList(1, parts.size()))));
    }
    public synchronized List<String> names() { return commands.entrySet().stream().filter(e -> e.getKey().equals(e.getValue().name())).map(Map.Entry::getKey).toList(); }
    private synchronized List<String> commandsStarting(String prefix) { return commands.keySet().stream().filter(n -> n.startsWith(prefix.toLowerCase(Locale.ROOT))).distinct().toList(); }
    private static List<String> tokenize(String input) { return input == null || input.isBlank() ? List.of() : List.of(input.trim().split("\\s+")); }
}

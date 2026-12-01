package io.github.atriummc.atrium.common.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CommandDispatcher {
    private final Map<String, CommandNode> roots = new LinkedHashMap<>();

    public synchronized CommandRegistration register(CommandNode command) {
        Objects.requireNonNull(command);
        if (roots.putIfAbsent(command.name(), command) != null) throw new IllegalArgumentException("Duplicate command: " + command.name());
        return new Registration(command.name());
    }

    public synchronized CommandResult dispatch(String input, CommandSender sender) {
        if (input == null || input.isBlank()) return CommandResult.NOT_FOUND;
        String[] tokens = input.trim().split("\\s+");
        CommandNode node = roots.get(tokens[0].toLowerCase());
        if (node == null) return CommandResult.NOT_FOUND;
        int consumed = 1;
        while (consumed < tokens.length && node.child(tokens[consumed]) != null) node = node.child(tokens[consumed++]);
        List<String> args = List.of(Arrays.copyOfRange(tokens, consumed, tokens.length));
        CommandContext context = new CommandContext(sender, tokens[0], args);
        if (node.permission() != null && !sender.hasPermission(node.permission())) return CommandResult.NO_PERMISSION;
        if (node.handler() == null) return CommandResult.USAGE_ERROR;
        try { return node.handler().execute(context); } catch (RuntimeException ignored) { return CommandResult.REJECTED; }
    }

    public synchronized List<String> suggestions(String input, CommandSender sender) {
        if (input == null) return List.of();
        String trimmed = input.trim();
        String[] tokens = trimmed.isEmpty() ? new String[] { "" } : trimmed.split("\\s+");
        if (tokens.length == 1) return roots.keySet().stream().filter(n -> n.startsWith(tokens[0].toLowerCase())).toList();
        CommandNode node = roots.get(tokens[0].toLowerCase());
        if (node == null) return List.of();
        for (int i = 1; i < tokens.length - 1; i++) { node = node.child(tokens[i]); if (node == null) return List.of(); }
        String prefix = tokens[tokens.length - 1].toLowerCase();
        List<String> result = new ArrayList<>();
        node.children().stream().filter(n -> n.startsWith(prefix)).forEach(result::add);
        return List.copyOf(result);
    }

    public synchronized List<String> commands() { return List.copyOf(roots.keySet()); }

    private final class Registration implements CommandRegistration {
        private final String name; private boolean registered = true;
        private Registration(String name) { this.name = name; }
        public String name() { return name; }
        public boolean isRegistered() { return registered; }
        public void close() { synchronized (CommandDispatcher.this) { if (registered) { roots.remove(name); registered = false; } } }
    }
}

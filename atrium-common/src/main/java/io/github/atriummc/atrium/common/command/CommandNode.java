package io.github.atriummc.atrium.common.command;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CommandNode {
    private final String name;
    private final Map<String, CommandNode> children = new LinkedHashMap<>();
    private String permission;
    private CommandHandler handler;
    private CommandSuggestionProvider suggestions = context -> List.of();

    private CommandNode(String name) { this.name = validateName(name); }
    public static CommandNode literal(String name) { return new CommandNode(name); }
    public String name() { return name; }
    public CommandNode requires(String permission) { this.permission = Objects.requireNonNull(permission); return this; }
    public CommandNode executes(CommandHandler handler) { this.handler = Objects.requireNonNull(handler); return this; }
    public CommandNode suggests(CommandSuggestionProvider provider) { suggestions = Objects.requireNonNull(provider); return this; }
    public CommandNode then(CommandNode child) {
        Objects.requireNonNull(child);
        if (children.putIfAbsent(child.name, child) != null) throw new IllegalArgumentException("Duplicate child: " + child.name);
        return this;
    }
    public CommandNode child(String child) { return children.get(child.toLowerCase()); }
    public List<String> children() { return List.copyOf(children.keySet()); }
    String permission() { return permission; }
    CommandHandler handler() { return handler; }
    List<String> suggestions(CommandContext context) { return new ArrayList<>(suggestions.suggest(context)); }
    private static String validateName(String value) {
        Objects.requireNonNull(value, "name");
        if (value.isBlank() || value.chars().anyMatch(Character::isWhitespace)) throw new IllegalArgumentException("Invalid command name: " + value);
        return value.toLowerCase();
    }
}

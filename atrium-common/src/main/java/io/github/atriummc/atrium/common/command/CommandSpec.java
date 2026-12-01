package io.github.atriummc.atrium.common.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class CommandSpec {
    private final String name;
    private final List<String> aliases;
    private final String permission;
    private final String usage;
    private final CommandExecutor executor;
    private final TabCompleter completer;

    private CommandSpec(Builder b) {
        name = normalize(b.name);
        aliases = b.aliases.stream().map(CommandSpec::normalize).distinct().toList();
        permission = b.permission;
        usage = b.usage;
        executor = Objects.requireNonNull(b.executor, "executor");
        completer = b.completer;
    }
    public String name() { return name; }
    public List<String> aliases() { return aliases; }
    public String permission() { return permission; }
    public String usage() { return usage; }
    public CommandExecutor executor() { return executor; }
    public TabCompleter completer() { return completer; }
    static String normalize(String value) {
        Objects.requireNonNull(value, "name");
        String result = value.trim().toLowerCase(java.util.Locale.ROOT);
        if (result.isEmpty() || result.indexOf(' ') >= 0) throw new IllegalArgumentException("Invalid command name: " + value);
        return result;
    }
    public static Builder builder(String name) { return new Builder(name); }
    public static final class Builder {
        private final String name; private final List<String> aliases = new ArrayList<>();
        private String permission; private String usage = "/"; private CommandExecutor executor; private TabCompleter completer;
        private Builder(String name) { this.name = name; }
        public Builder aliases(String... values) { for (String value : values) aliases.add(value); return this; }
        public Builder permission(String value) { permission = value; return this; }
        public Builder usage(String value) { usage = Objects.requireNonNull(value); return this; }
        public Builder executor(CommandExecutor value) { executor = value; return this; }
        public Builder completer(TabCompleter value) { completer = value; return this; }
        public CommandSpec build() { return new CommandSpec(this); }
    }
}

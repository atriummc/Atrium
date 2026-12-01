package io.github.atriummc.atrium.common.operation;

import io.github.atriummc.atrium.common.command.CommandDispatcher;
import io.github.atriummc.atrium.common.command.CommandResult;
import io.github.atriummc.atrium.common.command.CommandSender;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Executes server-console input through the common command dispatcher. */
public final class ConsoleCommandService {
    private final CommandDispatcher dispatcher;
    private final ConsoleSender sender;
    public ConsoleCommandService(CommandDispatcher dispatcher, Consumer<String> output) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        this.sender = new ConsoleSender(Objects.requireNonNull(output, "output"));
    }
    public CommandResult execute(String input) { return dispatcher.dispatch(input, sender); }
    public List<String> suggest(String input) { return dispatcher.suggestions(input, sender); }
    public CommandSender sender() { return sender; }
    private static final class ConsoleSender implements CommandSender {
        private final Consumer<String> output;
        private ConsoleSender(Consumer<String> output) { this.output = output; }
        public String name() { return "CONSOLE"; }
        public void sendMessage(String message) { output.accept(message); }
        public boolean hasPermission(String permission) { return true; }
    }
}

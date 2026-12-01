package io.github.atriummc.atrium.common.command;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CommandDispatcherTest {
    private final CommandSender sender = new CommandSender() { public String name() { return "tester"; } public void sendMessage(String message) {} };

    @Test void dispatchesSubcommandsAndArguments() {
        CommandDispatcher dispatcher = new CommandDispatcher();
        List<String> seen = new ArrayList<>();
        dispatcher.register(CommandNode.literal("atrium").then(CommandNode.literal("reload").executes(c -> { seen.addAll(c.arguments()); return CommandResult.EXECUTED; })));
        assertEquals(CommandResult.EXECUTED, dispatcher.dispatch("atrium reload one two", sender));
        assertEquals(List.of("one", "two"), seen);
    }

    @Test void checksPermissionAndUnregisters() {
        CommandDispatcher dispatcher = new CommandDispatcher();
        CommandSender denied = new CommandSender() { public String name() { return "x"; } public void sendMessage(String message) {} public boolean hasPermission(String p) { return false; } };
        CommandRegistration registration = dispatcher.register(CommandNode.literal("admin").requires("atrium.admin").executes(c -> CommandResult.EXECUTED));
        assertEquals(CommandResult.NO_PERMISSION, dispatcher.dispatch("admin", denied));
        registration.close();
        assertEquals(CommandResult.NOT_FOUND, dispatcher.dispatch("admin", sender));
    }

    @Test void suggestsRootAndSubcommands() {
        CommandDispatcher dispatcher = new CommandDispatcher();
        dispatcher.register(CommandNode.literal("atrium").then(CommandNode.literal("reload")).then(CommandNode.literal("status")));
        assertEquals(List.of("atrium"), dispatcher.suggestions("at", sender));
        assertEquals(List.of("reload"), dispatcher.suggestions("atrium re", sender));
    }
}

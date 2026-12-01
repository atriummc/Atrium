package io.github.atriummc.atrium.common.command;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class CommandRegistryTest {
    private final CommandSender sender = new CommandSender() {
        public String name() { return "tester"; }
        public void sendMessage(String message) { }
    };

    @Test void aliasesPermissionsAndDispatchWork() {
        CommandRegistry registry = new CommandRegistry();
        registry.register(CommandSpec.builder("teleport").aliases("tp").permission("server.teleport")
                .executor(context -> context.arguments().size() == 2).build());
        assertEquals(CommandResult.EXECUTED, registry.dispatch("tp Alex spawn", new CommandSender() {
            public String name() { return "op"; }
            public void sendMessage(String message) { }
            public boolean hasPermission(String permission) { return true; }
        }));
        assertEquals(CommandResult.NO_PERMISSION, registry.dispatch("tp Alex spawn", sender));
    }

    @Test void completionAndUnregisterAreStable() {
        CommandRegistry registry = new CommandRegistry();
        registry.register(CommandSpec.builder("say").aliases("s").executor(c -> true)
                .completer(c -> List.of("hello", "world")).build());
        registry.register(CommandSpec.builder("server").executor(c -> true).build());
        assertEquals(List.of("say", "s", "server"), registry.tabComplete("s", sender));
        assertEquals(List.of("hello", "world"), registry.tabComplete("say ", sender));
        assertTrue(registry.unregister("s"));
        assertTrue(registry.find("say").isEmpty());
    }

    @Test void duplicateNamesAreRejected() {
        CommandRegistry registry = new CommandRegistry();
        registry.register(CommandSpec.builder("one").executor(c -> true).build());
        assertThrows(IllegalArgumentException.class, () -> registry.register(CommandSpec.builder("ONE").executor(c -> true).build()));
    }
}

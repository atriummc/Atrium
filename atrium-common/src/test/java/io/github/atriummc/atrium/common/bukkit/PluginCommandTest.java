package io.github.atriummc.atrium.common.bukkit;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class PluginCommandTest {
    @Test void executesAndCompletes() {
        PluginCommand command = new PluginCommand("greet", "hello", "/greet", null, List.of("hi"));
        StringBuilder output = new StringBuilder();
        CommandSender sender = output::append;
        command.setExecutor((s, c, label, args) -> { s.sendMessage(label + args[0]); return true; });
        command.setTabCompleter((s, c, label, args) -> List.of("world"));
        assertTrue(command.execute(sender, "greet", "hello"));
        assertEquals("greethello", output.toString());
        assertEquals(List.of("world"), command.tabComplete(sender, "greet"));
    }
}

package io.github.atriummc.atrium.common.operation;

import io.github.atriummc.atrium.common.command.CommandDispatcher;
import io.github.atriummc.atrium.common.command.CommandNode;
import io.github.atriummc.atrium.common.command.CommandResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class OperationTest {
    @Test void configurationRoundTrips() throws Exception {
        Path file = Files.createTempFile("atrium", ".properties");
        ServerConfiguration config = new ServerConfiguration(file).set("motd", "Atrium").set("port", "25565");
        config.save(); ServerConfiguration loaded = new ServerConfiguration(file); loaded.load();
        assertEquals("Atrium", loaded.get("motd", "")); assertEquals(25565, loaded.getInt("port", 0));
    }
    @Test void consoleDispatchesAndSuggests() {
        CommandDispatcher dispatcher = new CommandDispatcher(); List<String> output = new ArrayList<>();
        dispatcher.register(CommandNode.literal("say").executes(context -> { context.sender().sendMessage(String.join(" ", context.arguments())); return CommandResult.EXECUTED; }));
        ConsoleCommandService console = new ConsoleCommandService(dispatcher, output::add);
        assertEquals(CommandResult.EXECUTED, console.execute("say hello")); assertEquals(List.of("hello"), output); assertEquals(List.of("say"), console.suggest("sa"));
    }
    @Test void shutdownIsReverseOrderAndIdempotent() {
        List<String> order = new ArrayList<>(); ShutdownCoordinator coordinator = new ShutdownCoordinator(new AtriumLogger("test-shutdown"));
        coordinator.register("one", () -> order.add("one")).register("two", () -> order.add("two")); coordinator.close(); coordinator.close();
        assertEquals(List.of("two", "one"), order); assertTrue(coordinator.isStopping());
    }
}

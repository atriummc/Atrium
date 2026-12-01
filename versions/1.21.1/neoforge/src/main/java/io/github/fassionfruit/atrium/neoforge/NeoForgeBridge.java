package io.github.fassionfruit.atrium.neoforge;

import com.mojang.brigadier.CommandDispatcher;
import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import io.github.atriummc.atrium.common.bukkit.EventBus;
import io.github.atriummc.atrium.common.command.CommandSender;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Objects;

/** Minimal bridge from NeoForge's event/command systems to Atrium's common APIs. */
public final class NeoForgeBridge {
    private final EventBus events = new EventBus();
    private final io.github.atriummc.atrium.common.command.CommandDispatcher commands =
            new io.github.atriummc.atrium.common.command.CommandDispatcher();

    public EventBus events() { return events; }
    public io.github.atriummc.atrium.common.command.CommandDispatcher commands() { return commands; }

    public void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        for (String name : commands.commands()) {
            dispatcher.register(net.minecraft.commands.Commands.literal(name)
                    .executes(context -> execute(context.getSource(), name)));
        }
    }

    private int execute(CommandSourceStack source, String name) {
        var result = commands.dispatch(name, new SourceSender(source));
        return switch (result) {
            case EXECUTED -> 1;
            case NO_PERMISSION -> { source.sendFailure(Component.literal("You do not have permission.")); yield 0; }
            case USAGE_ERROR -> { source.sendFailure(Component.literal("Usage error.")); yield 0; }
            case REJECTED -> { source.sendFailure(Component.literal("Command failed.")); yield 0; }
            case NOT_FOUND -> 0;
        };
    }

    private record SourceSender(CommandSourceStack source) implements CommandSender {
        private SourceSender { Objects.requireNonNull(source, "source"); }
        @Override public String name() { return source.getTextName(); }
        @Override public void sendMessage(String message) { source.sendSuccess(() -> Component.literal(message), false); }
        @Override public boolean hasPermission(String permission) { return source.hasPermission(2); }
    }

    public <E extends AtriumEvent> void dispatch(E event) { events.dispatch(event); }

    /** Common lifecycle events emitted from the NeoForge server lifecycle. */
    public record ServerStarted() implements AtriumEvent { }
    public record ServerStopping() implements AtriumEvent { }
}

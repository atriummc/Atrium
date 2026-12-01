package io.github.fassionfruit.atrium.neoforge;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import io.github.atriummc.atrium.common.bukkit.EventBus;
import io.github.atriummc.atrium.common.command.CommandSender;
import io.github.atriummc.atrium.common.event.world.WorldLoadEvent;
import io.github.atriummc.atrium.common.event.world.WorldUnloadEvent;
import io.github.atriummc.atrium.common.world.World;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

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
            dispatcher.register(Commands.literal(name)
                    .executes(context -> execute(context.getSource(), name, ""))
                    .then(Commands.argument("atrium_args", StringArgumentType.greedyString())
                            .suggests(this::suggest)
                            .executes(context -> execute(
                                    context.getSource(),
                                    name,
                                    StringArgumentType.getString(context, "atrium_args")))));
        }
    }

    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            dispatch(new io.github.atriummc.atrium.common.event.player.PlayerJoinEvent(
                    new NeoForgePlayerAdapter(player), player.getGameProfile().getName() + " joined the game"));
        }
    }

    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            dispatch(new io.github.atriummc.atrium.common.event.player.PlayerQuitEvent(
                    new NeoForgePlayerAdapter(player), player.getGameProfile().getName() + " left the game"));
        }
    }

    public void onServerChat(ServerChatEvent event) {
        if (!(event.getPlayer() instanceof net.minecraft.server.level.ServerPlayer player)) return;
        var common = new io.github.atriummc.atrium.common.event.player.AsyncPlayerChatEvent(
                new NeoForgePlayerAdapter(player), event.getRawText());
        dispatch(common);
        if (common.isCancelled()) {
            event.setCanceled(true);
        } else if (!common.getMessage().equals(event.getRawText())) {
            event.setMessage(Component.literal(common.getMessage()));
        }
    }

    private int execute(CommandSourceStack source, String name, String arguments) {
        SourceSender sender = new SourceSender(source);
        String input = arguments == null || arguments.isBlank() ? name : name + " " + arguments;
        var result = commands.dispatch(input, sender);
        return switch (result) {
            case EXECUTED -> 1;
            case NO_PERMISSION -> { sender.sendError("You do not have permission."); yield 0; }
            case USAGE_ERROR -> { sender.sendError("Usage error."); yield 0; }
            case REJECTED -> { sender.sendError("Command failed."); yield 0; }
            case NOT_FOUND -> 0;
        };
    }

    private CompletableFuture<Suggestions> suggest(
            com.mojang.brigadier.context.CommandContext<CommandSourceStack> context,
            SuggestionsBuilder builder) {
        String root = context.getNodes().isEmpty()
                ? ""
                : context.getNodes().get(0).getNode().getName();
        String partial = builder.getRemaining();
        String input = partial.isBlank() ? root : root + " " + partial;
        SourceSender sender = new SourceSender(context.getSource());
        for (String suggestion : commands.suggestions(input, sender)) builder.suggest(suggestion);
        return builder.buildFuture();
    }

    private record SourceSender(CommandSourceStack source) implements CommandSender {
        private SourceSender { Objects.requireNonNull(source, "source"); }
        @Override public String name() { return source.getTextName(); }
        @Override public void sendMessage(String message) { source.sendSuccess(() -> Component.literal(message), false); }
        @Override public boolean hasPermission(String permission) {
            return permission == null || permission.isBlank() || source.hasPermission(2);
        }
        private void sendError(String message) { source.sendFailure(Component.literal(message)); }
    }

    public <E extends AtriumEvent> void dispatch(E event) { events.dispatch(event); }

    /** Common lifecycle events emitted from the NeoForge server lifecycle. */
    public record ServerStarted() implements AtriumEvent { }
    public record ServerStopping() implements AtriumEvent { }
    public record WorldLoaded(World world) implements AtriumEvent {
        public WorldLoaded { java.util.Objects.requireNonNull(world, "world"); }
        public void fire(EventBus bus) { bus.dispatch(new WorldLoadEvent(world)); }
    }
    public record WorldUnloaded(World world) implements AtriumEvent {
        public WorldUnloaded { java.util.Objects.requireNonNull(world, "world"); }
        public void fire(EventBus bus) { bus.dispatch(new WorldUnloadEvent(world)); }
    }
}

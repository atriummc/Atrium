package io.github.fassionfruit.atrium.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import io.github.atriummc.atrium.common.bukkit.EventBus;
import io.github.atriummc.atrium.common.command.CommandResult;
import io.github.atriummc.atrium.common.command.CommandSender;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.server.command.CommandManager;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import static net.minecraft.server.command.CommandManager.literal;

/** Minimal Fabric-to-Atrium event and command bridge. */
public final class FabricAtriumBridge {
    private final EventBus events = new EventBus();
    private final io.github.atriummc.atrium.common.command.CommandDispatcher commands =
            new io.github.atriummc.atrium.common.command.CommandDispatcher();
    private boolean registered;

    public EventBus events() { return events; }
    public io.github.atriummc.atrium.common.command.CommandDispatcher commands() { return commands; }

    public void registerCommands() {
        if (registered) return;
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
        registered = true;
    }

    public void registerCallbacks() {
        // CommandRegistrationCallback currently resolves an unavailable
        // intermediary class in the 1.21.1 runtime. Keep command registration
        // opt-in until that mapping is corrected; gameplay callbacks below are
        // independent and safe to register during bootstrap.
        // Player/network callbacks are intentionally isolated until the exact
        // 1.21.1 intermediary network-handler name is selected. Resolving the
        // old ServerPlayNetworkHandler descriptor during bootstrap crashes the
        // server, so these are registered by the mapping-specific adapter in a
        // later compatibility pass.
        // World/entity callbacks are kept out of bootstrap as well: the
        // current runtime exposes different intermediary names for ServerWorld
        // and related callback descriptors. The adapters are present and will
        // be enabled once the 1.21.1 mapping set is pinned consistently.
    }

    private void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        for (String name : commands.commands()) {
            dispatcher.register(literal(name)
                    .executes(context -> execute(context, name, ""))
                    .then(CommandManager.argument("atrium_args", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                            .suggests(this::suggest)
                            .executes(context -> execute(context, name,
                                    com.mojang.brigadier.arguments.StringArgumentType.getString(context, "atrium_args")))));
        }
    }

    private int execute(CommandContext<ServerCommandSource> context, String name, String arguments) {
        FabricCommandSender sender = new FabricCommandSender(context.getSource());
        String input = arguments == null || arguments.isBlank() ? name : name + " " + arguments;
        CommandResult result = commands.dispatch(input, sender);
        return switch (result) {
            case EXECUTED -> 1;
            case NO_PERMISSION -> { sender.error("You do not have permission."); yield 0; }
            case USAGE_ERROR -> { sender.error("Usage error."); yield 0; }
            case REJECTED -> { sender.error("Command failed."); yield 0; }
            case NOT_FOUND -> 0;
        };
    }

    private CompletableFuture<Suggestions> suggest(
            CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        String root = context.getNodes().isEmpty() ? "" : context.getNodes().get(0).getNode().getName();
        String partial = builder.getRemaining();
        String input = partial.isBlank() ? root : root + " " + partial;
        FabricCommandSender sender = new FabricCommandSender(context.getSource());
        for (String suggestion : commands.suggestions(input, sender)) builder.suggest(suggestion);
        return builder.buildFuture();
    }

    public <E extends AtriumEvent> void dispatch(E event) {
        events.dispatch(Objects.requireNonNull(event, "event"));
    }

    private record FabricCommandSender(ServerCommandSource source) implements CommandSender {
        @Override public String name() { return source.getName(); }
        @Override public void sendMessage(String message) {
            source.sendFeedback(() -> Text.literal(message), false);
        }
        @Override public boolean hasPermission(String permission) {
            return permission == null || permission.isBlank() || source.hasPermissionLevel(2);
        }
        private void error(String message) { source.sendError(Text.literal(message)); }
    }
}

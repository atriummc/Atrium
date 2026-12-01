package io.github.fassionfruit.atrium.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import io.github.atriummc.atrium.common.bukkit.EventBus;
import io.github.atriummc.atrium.common.command.CommandResult;
import io.github.atriummc.atrium.common.command.CommandSender;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Objects;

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

    private void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        for (String name : commands.commands()) {
            dispatcher.register(literal(name).executes(context -> execute(context)));
        }
    }

    private int execute(CommandContext<ServerCommandSource> context) {
        CommandResult result = commands.dispatch(context.getInput(), new FabricCommandSender(context.getSource()));
        return result == CommandResult.EXECUTED ? 1 : 0;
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
    }
}

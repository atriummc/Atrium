package io.github.fassionfruit.atrium.fabric;

import io.github.atriummc.atrium.common.player.ChatMessage;
import io.github.atriummc.atrium.common.player.Player;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.Objects;
import java.util.UUID;

/** Adapts a live Fabric server player to Atrium's loader-neutral player API. */
final class FabricPlayerAdapter implements Player {
    private final ServerPlayerEntity player;

    FabricPlayerAdapter(ServerPlayerEntity player) {
        this.player = Objects.requireNonNull(player, "player");
    }

    @Override public UUID uniqueId() { return player.getUuid(); }
    @Override public String name() { return player.getGameProfile().getName(); }
    @Override public void sendMessage(ChatMessage message) { player.sendMessage(Text.literal(message.plainText()), false); }
    @Override public void kick(ChatMessage reason) { player.networkHandler.disconnect(Text.literal(reason.plainText())); }
    @Override public String permissionName() { return "player"; }
    @Override public boolean isOperator() { return player.server.getPlayerManager().isOperator(player.getGameProfile()); }
    @Override public boolean hasPermission(String permission) { return isOperator(); }
}

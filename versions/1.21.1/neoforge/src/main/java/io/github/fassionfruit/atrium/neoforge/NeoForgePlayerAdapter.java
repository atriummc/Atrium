package io.github.fassionfruit.atrium.neoforge;

import io.github.atriummc.atrium.common.player.ChatMessage;
import io.github.atriummc.atrium.common.player.Player;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;
import java.util.UUID;

/** Adapts a live NeoForge player to Atrium's loader-neutral player contract. */
final class NeoForgePlayerAdapter implements Player {
    private final ServerPlayer player;

    NeoForgePlayerAdapter(ServerPlayer player) {
        this.player = Objects.requireNonNull(player, "player");
    }

    ServerPlayer nativePlayer() { return player; }

    @Override public UUID uniqueId() { return player.getUUID(); }
    @Override public String name() { return player.getGameProfile().getName(); }
    @Override public void sendMessage(ChatMessage message) {
        player.sendSystemMessage(net.minecraft.network.chat.Component.literal(message.plainText()));
    }
    @Override public boolean hasPermission(String permission) {
        return permission == null || permission.isBlank() || player.hasPermissions(2);
    }
    @Override public String permissionName() { return "player:" + uniqueId(); }
    @Override public boolean isOperator() { return player.hasPermissions(2); }
    @Override public void kick(ChatMessage reason) {
        player.connection.disconnect(net.minecraft.network.chat.Component.literal(reason.plainText()));
    }
}

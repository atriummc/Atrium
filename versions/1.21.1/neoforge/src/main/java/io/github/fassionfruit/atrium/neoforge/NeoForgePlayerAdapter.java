package io.github.fassionfruit.atrium.neoforge;

import io.github.atriummc.atrium.common.player.ChatMessage;
import io.github.atriummc.atrium.common.player.Player;
import io.github.atriummc.atrium.common.world.Location;
import io.github.atriummc.atrium.common.world.WorldKey;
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

    /** Returns the live server location, including rotation. */
    public Location location() {
        return new Location(WorldKey.parse(player.level().dimension().location().toString()),
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
    }

    /** Teleports on the server thread to a location in the current world. */
    public void teleport(Location location) {
        if (!location.world().equals(WorldKey.parse(player.level().dimension().location().toString()))) {
            throw new IllegalArgumentException("Cross-world player teleport is not available in this adapter");
        }
        player.teleportTo(location.x(), location.y(), location.z());
        player.setYRot(location.yaw());
        player.setXRot(location.pitch());
    }

    public double health() { return player.getHealth(); }
    public double maxHealth() { return player.getMaxHealth(); }
    public void setHealth(double health) {
        if (health < 0 || health > maxHealth()) throw new IllegalArgumentException("health out of range");
        player.setHealth((float) health);
    }
    public void damage(double amount) {
        if (amount < 0) throw new IllegalArgumentException("damage must be non-negative");
        if (amount > 0) player.hurt(player.damageSources().generic(), (float) amount);
    }
}

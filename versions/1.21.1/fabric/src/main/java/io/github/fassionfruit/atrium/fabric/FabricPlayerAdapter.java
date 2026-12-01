package io.github.fassionfruit.atrium.fabric;

import io.github.atriummc.atrium.common.player.ChatMessage;
import io.github.atriummc.atrium.common.player.Player;
import io.github.atriummc.atrium.common.world.Location;
import io.github.atriummc.atrium.common.world.WorldKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.entity.Entity.RemovalReason;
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
    @Override public void kick(ChatMessage reason) {
        // Avoid linking the intermediary network-handler name during Fabric
        // bootstrap; the 1.21.1 runtime uses a different remapped descriptor.
        try {
            var handler = player.getClass().getMethod("getNetworkHandler").invoke(player);
            handler.getClass().getMethod("disconnect", Text.class).invoke(handler, Text.literal(reason.plainText()));
        } catch (ReflectiveOperationException ignored) {
            player.remove(RemovalReason.DISCARDED);
        }
    }
    @Override public String permissionName() { return "player"; }
    @Override public boolean isOperator() { return player.server.getPlayerManager().isOperator(player.getGameProfile()); }
    @Override public boolean hasPermission(String permission) {
        return permission == null || permission.isBlank() || isOperator();
    }

    /** Returns the live server location, including rotation. */
    public Location location() {
        return new Location(WorldKey.parse(player.getWorld().getRegistryKey().getValue().toString()),
                player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
    }

    /** Teleports on the server thread to a location in the current world. */
    public void teleport(Location location) {
        if (!location.world().equals(WorldKey.parse(player.getWorld().getRegistryKey().getValue().toString()))) {
            throw new IllegalArgumentException("Cross-world player teleport is not available in this adapter");
        }
        player.teleport(player.getServerWorld(), location.x(), location.y(), location.z(),
                java.util.Set.of(), location.yaw(), location.pitch());
    }

    public double health() { return player.getHealth(); }
    public double maxHealth() { return player.getMaxHealth(); }
    public void setHealth(double health) {
        if (health < 0 || health > maxHealth()) throw new IllegalArgumentException("health out of range");
        player.setHealth((float) health);
    }
    public void damage(double amount) {
        if (amount < 0) throw new IllegalArgumentException("damage must be non-negative");
        if (amount > 0) player.damage(player.getDamageSources().generic(), (float) amount);
    }
}

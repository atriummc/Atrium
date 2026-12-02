package io.github.fassionfruit.atrium.fabric;

import io.github.atriummc.atrium.common.entity.LivingEntity;
import io.github.atriummc.atrium.common.world.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import java.util.Set;
import java.util.UUID;

final class FabricEntityAdapter implements LivingEntity {
    private final net.minecraft.entity.Entity entity;
    private final ServerWorld serverWorld;
    private final FabricWorld world;
    FabricEntityAdapter(net.minecraft.entity.Entity entity, ServerWorld world) { this.entity = entity; this.serverWorld = world; this.world = new FabricWorld(world); }
    @Override public UUID id() { return entity.getUuid(); }
    @Override public World world() { return world; }
    @Override public Location location() { return new Location(world.key(), entity.getX(), entity.getY(), entity.getZ(), entity.getYaw(), entity.getPitch()); }
    @Override public void teleport(Location location) {
        if (location == null) throw new IllegalArgumentException("location cannot be null");
        entity.teleport(serverWorld, location.x(), location.y(), location.z(), Set.of(), location.yaw(), location.pitch());
    }
    @Override public Vector3 velocity() { var v = entity.getVelocity(); return new Vector3(v.x, v.y, v.z); }
    @Override public void setVelocity(Vector3 v) {
        if (v == null) throw new IllegalArgumentException("velocity cannot be null");
        entity.setVelocity(v.x(), v.y(), v.z());
        entity.velocityDirty = true;
    }
    @Override public boolean valid() { return !entity.isRemoved(); }
    @Override public void remove() { entity.discard(); }
    @Override public double health() { return entity instanceof net.minecraft.entity.LivingEntity living ? living.getHealth() : 0; }
    @Override public double maxHealth() { return entity instanceof net.minecraft.entity.LivingEntity living ? living.getMaxHealth() : 0; }
    @Override public void setHealth(double health) {
        if (entity instanceof net.minecraft.entity.LivingEntity living) {
            living.setHealth((float) Math.max(0, Math.min(health, living.getMaxHealth())));
        }
    }
    @Override public void damage(double amount) {
        if (amount < 0 || !Double.isFinite(amount)) throw new IllegalArgumentException("damage must be finite and non-negative");
        if (entity instanceof net.minecraft.entity.LivingEntity living) {
            living.damage(serverWorld.getDamageSources().generic(), (float) amount);
        }
    }
}

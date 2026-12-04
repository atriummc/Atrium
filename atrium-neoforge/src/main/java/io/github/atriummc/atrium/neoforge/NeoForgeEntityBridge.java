package io.github.atriummc.atrium.neoforge;

import io.github.atriummc.atrium.common.bukkit.EventBus;
import io.github.atriummc.atrium.common.entity.Entity;
import io.github.atriummc.atrium.common.entity.LivingEntity;
import io.github.atriummc.atrium.common.event.entity.EntityDamageEvent;
import io.github.atriummc.atrium.common.event.entity.EntityDeathEvent;
import io.github.atriummc.atrium.common.event.entity.EntitySpawnEvent;
import io.github.atriummc.atrium.common.world.BlockPos;
import io.github.atriummc.atrium.common.world.BlockState;
import io.github.atriummc.atrium.common.world.Location;
import io.github.atriummc.atrium.common.world.Vector3;
import io.github.atriummc.atrium.common.world.World;
import io.github.atriummc.atrium.common.world.WorldKey;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

/** Maps NeoForge entity events to the loader-neutral Atrium event bus. */
public final class NeoForgeEntityBridge {
    private final EventBus events;

    public NeoForgeEntityBridge(EventBus events) {
        this.events = events;
    }

    public void onEntityJoin(EntityJoinLevelEvent event) {
        EntitySpawnEvent mapped = new EntitySpawnEvent(new EntityAdapter(event.getEntity()));
        events.dispatch(mapped);
        event.setCanceled(mapped.cancelled());
    }

    public void onLivingDamage(LivingIncomingDamageEvent event) {
        EntityAdapter entity = new EntityAdapter(event.getEntity());
        EntityAdapter damager = event.getSource().getEntity() == null
                ? null : new EntityAdapter(event.getSource().getEntity());
        EntityDamageEvent mapped = new EntityDamageEvent(entity, damager, event.getAmount());
        events.dispatch(mapped);
        event.setAmount((float) mapped.damage());
        event.setCanceled(mapped.cancelled());
    }

    public void onLivingDeath(LivingDeathEvent event) {
        EntityDeathEvent mapped = new EntityDeathEvent(new EntityAdapter(event.getEntity()));
        events.dispatch(mapped);
    }

    static class EntityAdapter implements LivingEntity {
        protected final net.minecraft.world.entity.Entity handle;

        EntityAdapter(net.minecraft.world.entity.Entity handle) { this.handle = handle; }
        @Override public UUID id() { return handle.getUUID(); }
        @Override public World world() { return new LevelAdapter(handle.level()); }
        @Override public Location location() {
            return new Location(world().key(), handle.getX(), handle.getY(), handle.getZ(), handle.getYRot(), handle.getXRot());
        }
        @Override public void teleport(Location location) {
            if (location == null) throw new IllegalArgumentException("location cannot be null");
            handle.teleportTo(location.x(), location.y(), location.z());
            handle.setYRot(location.yaw());
            handle.setXRot(location.pitch());
        }
        @Override public Vector3 velocity() { var v = handle.getDeltaMovement(); return new Vector3(v.x, v.y, v.z); }
        @Override public void setVelocity(Vector3 velocity) {
            if (velocity == null) throw new IllegalArgumentException("velocity cannot be null");
            handle.setDeltaMovement(velocity.x(), velocity.y(), velocity.z());
            handle.hurtMarked = true;
        }
        @Override public boolean valid() { return !handle.isRemoved(); }
        @Override public void remove() { handle.discard(); }
        @Override public double health() { return handle instanceof net.minecraft.world.entity.LivingEntity living ? living.getHealth() : 0; }
        @Override public double maxHealth() { return handle instanceof net.minecraft.world.entity.LivingEntity living ? living.getMaxHealth() : 0; }
        @Override public void setHealth(double health) {
            if (handle instanceof net.minecraft.world.entity.LivingEntity living) {
                living.setHealth((float) Math.max(0, Math.min(health, living.getMaxHealth())));
            }
        }
        @Override public void damage(double amount) {
            if (amount < 0 || !Double.isFinite(amount)) throw new IllegalArgumentException("damage must be finite and non-negative");
            if (handle instanceof net.minecraft.world.entity.LivingEntity living) {
                living.hurt(handle.damageSources().generic(), (float) amount);
            }
        }
    }

    private record LevelAdapter(net.minecraft.world.level.Level handle) implements World {
        @Override public WorldKey key() { var location = handle.dimension().location(); return WorldKey.parse(location.toString()); }
        @Override public String name() { return handle.dimension().location().toString(); }
        @Override public long gameTime() { return handle.getGameTime(); }
        @Override public BlockState blockAt(BlockPos position) { return new BlockState(handle.getBlockState(new net.minecraft.core.BlockPos(position.x(), position.y(), position.z())).getBlock().builtInRegistryHolder().key().location().toString()); }
        @Override public boolean setBlock(BlockPos position, BlockState state) { return false; }
        @Override public Collection<? extends Entity> entities() {
            return all(handle).stream().map(EntityAdapter::new).toList();
        }
        @Override public Optional<? extends Entity> entity(UUID id) {
            if (id == null) return Optional.empty();
            return all(handle).stream()
                    .filter(entity -> id.equals(entity.getUUID()))
                    .findFirst().map(EntityAdapter::new);
        }

        private static java.util.List<net.minecraft.world.entity.Entity> all(net.minecraft.world.level.Level level) {
            var bounds = new net.minecraft.world.phys.AABB(-3.0E7, -2.0E7, -3.0E7, 3.0E7, 2.0E7, 3.0E7);
            return level.getEntities(
                    net.minecraft.world.level.entity.EntityTypeTest.forClass(net.minecraft.world.entity.Entity.class),
                    bounds, ignored -> true);
        }
    }
}

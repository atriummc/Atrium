package io.github.atriummc.atrium.common.event.entity;

import io.github.atriummc.atrium.common.bukkit.CancellableEvent;
import io.github.atriummc.atrium.common.entity.Entity;

/** Fired when an entity is about to take damage. */
public final class EntityDamageEvent extends EntityEvent implements CancellableEvent {
    private final Entity damager;
    private double damage;
    private boolean cancelled;

    public EntityDamageEvent(Entity entity, double damage) { this(entity, null, damage); }

    public EntityDamageEvent(Entity entity, Entity damager, double damage) {
        super(entity);
        if (damage < 0 || Double.isNaN(damage) || Double.isInfinite(damage)) {
            throw new IllegalArgumentException("damage must be finite and non-negative");
        }
        this.damager = damager;
        this.damage = damage;
    }

    public Entity damager() { return damager; }
    public Entity getDamager() { return damager; }
    public double damage() { return damage; }
    public double getDamage() { return damage; }
    public void damage(double value) { setDamage(value); }
    public void setDamage(double value) {
        if (value < 0 || Double.isNaN(value) || Double.isInfinite(value)) {
            throw new IllegalArgumentException("damage must be finite and non-negative");
        }
        damage = value;
    }
    @Override public boolean cancelled() { return cancelled; }
    @Override public void cancelled(boolean value) { cancelled = value; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean value) { cancelled = value; }
}

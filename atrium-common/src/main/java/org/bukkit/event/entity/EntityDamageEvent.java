package org.bukkit.event.entity;
import org.bukkit.entity.Entity;
public class EntityDamageEvent extends EntityEvent implements org.bukkit.event.Cancellable { private double damage; private boolean cancelled; public EntityDamageEvent(Entity e,double d){super(e);damage=d;} public double getDamage(){return damage;} public void setDamage(double d){damage=d;} public boolean isCancelled(){return cancelled;} public void setCancelled(boolean v){cancelled=v;} }

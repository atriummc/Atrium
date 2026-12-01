package io.github.atriummc.atrium.common.event.entity;

import io.github.atriummc.atrium.common.entity.Entity;

/** Fired after an entity has died. */
public final class EntityDeathEvent extends EntityEvent {
    private String deathMessage;

    public EntityDeathEvent(Entity entity) { this(entity, null); }

    public EntityDeathEvent(Entity entity, String deathMessage) {
        super(entity);
        this.deathMessage = deathMessage;
    }

    public String deathMessage() { return deathMessage; }
    public String getDeathMessage() { return deathMessage; }
    public void deathMessage(String value) { deathMessage = value; }
    public void setDeathMessage(String value) { deathMessage = value; }
}

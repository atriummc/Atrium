package io.github.atriummc.atrium.common.event.entity;

import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import io.github.atriummc.atrium.common.entity.Entity;
import java.util.Objects;

/** Base type for events involving an entity. */
public abstract class EntityEvent implements AtriumEvent {
    private final Entity entity;

    protected EntityEvent(Entity entity) {
        this.entity = Objects.requireNonNull(entity, "entity");
    }

    public final Entity entity() { return entity; }
    public final Entity getEntity() { return entity; }
}

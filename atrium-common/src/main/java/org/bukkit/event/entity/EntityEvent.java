package org.bukkit.event.entity;

import org.bukkit.entity.Entity;
import java.util.Objects;

public abstract class EntityEvent implements org.bukkit.event.Event { private final Entity entity; protected EntityEvent(Entity e){entity=Objects.requireNonNull(e,"entity");} public Entity getEntity(){return entity;} }

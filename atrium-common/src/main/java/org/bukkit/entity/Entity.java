package org.bukkit.entity;

import org.bukkit.Location;
import org.bukkit.Vector;
import java.util.UUID;

public interface Entity {
    UUID getUniqueId();
    EntityType getType();
    Location getLocation();
    boolean teleport(Location location);
    Vector getVelocity();
    void setVelocity(Vector velocity);
    boolean isValid();
    void remove();
    org.bukkit.World getWorld();
}

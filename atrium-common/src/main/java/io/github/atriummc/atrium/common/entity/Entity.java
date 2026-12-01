package io.github.atriummc.atrium.common.entity;

import io.github.atriummc.atrium.common.world.Location;
import io.github.atriummc.atrium.common.world.Vector3;
import io.github.atriummc.atrium.common.world.World;
import java.util.UUID;

/** Common entity contract. Mutating operations are delegated to the platform adapter. */
public interface Entity {
    UUID id();
    World world();
    Location location();
    void teleport(Location location);
    Vector3 velocity();
    void setVelocity(Vector3 velocity);
    boolean valid();
    void remove();
    default double distanceSquared(Entity other) { return location().position().subtract(other.location().position()).lengthSquared(); }
}

package io.github.atriummc.atrium.common.entity;

import io.github.atriummc.atrium.common.world.Location;
import io.github.atriummc.atrium.common.world.Vector3;
import io.github.atriummc.atrium.common.world.World;
import java.util.UUID;
import java.util.Objects;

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
    default double distanceSquared(Entity other) {
        Objects.requireNonNull(other, "other");
        Location ownLocation = Objects.requireNonNull(location(), "location");
        Location otherLocation = Objects.requireNonNull(other.location(), "other.location");
        if (!ownLocation.world().equals(otherLocation.world())) return Double.POSITIVE_INFINITY;
        return ownLocation.position().subtract(otherLocation.position()).lengthSquared();
    }
}

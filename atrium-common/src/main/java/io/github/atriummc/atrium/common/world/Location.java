package io.github.atriummc.atrium.common.world;

import java.util.Objects;

/** A precise position and rotation in a world. */
public record Location(WorldKey world, double x, double y, double z, float yaw, float pitch) {
    public Location { Objects.requireNonNull(world, "world"); }
    public Location(WorldKey world, double x, double y, double z) { this(world, x, y, z, 0, 0); }
    public Vector3 position() { return new Vector3(x, y, z); }
    public BlockPos block() { return new BlockPos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)); }
    public Location withPosition(Vector3 position) { return new Location(world, position.x(), position.y(), position.z(), yaw, pitch); }
    public Location withRotation(float yaw, float pitch) { return new Location(world, x, y, z, yaw, pitch); }
}

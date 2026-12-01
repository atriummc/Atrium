package io.github.atriummc.atrium.common.world;

import java.util.Objects;

/** Immutable three-dimensional position or velocity. */
public record Vector3(double x, double y, double z) {
    public static final Vector3 ZERO = new Vector3(0, 0, 0);
    public Vector3 add(Vector3 other) { Objects.requireNonNull(other, "other"); return new Vector3(x + other.x, y + other.y, z + other.z); }
    public Vector3 subtract(Vector3 other) { Objects.requireNonNull(other, "other"); return new Vector3(x - other.x, y - other.y, z - other.z); }
    public Vector3 multiply(double scalar) { return new Vector3(x * scalar, y * scalar, z * scalar); }
    public double lengthSquared() { return x * x + y * y + z * z; }
}

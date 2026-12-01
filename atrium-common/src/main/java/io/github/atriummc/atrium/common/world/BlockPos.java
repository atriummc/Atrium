package io.github.atriummc.atrium.common.world;

import java.util.Objects;

/** Immutable integer position of a block in a world. */
public record BlockPos(int x, int y, int z) {
    public BlockPos add(int dx, int dy, int dz) { return new BlockPos(x + dx, y + dy, z + dz); }
    public BlockPos add(BlockPos other) { Objects.requireNonNull(other, "other"); return add(other.x, other.y, other.z); }
    public BlockPos subtract(BlockPos other) { Objects.requireNonNull(other, "other"); return new BlockPos(x - other.x, y - other.y, z - other.z); }
    public double distanceSquared(BlockPos other) { Objects.requireNonNull(other, "other"); long dx = (long) x - other.x, dy = (long) y - other.y, dz = (long) z - other.z; return (double) (dx * dx + dy * dy + dz * dz); }
}

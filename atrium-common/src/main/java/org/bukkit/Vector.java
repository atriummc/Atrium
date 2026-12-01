package org.bukkit;

import java.util.Objects;

public class Vector implements Cloneable {
    private double x, y, z;
    public Vector() { this(0, 0, 0); }
    public Vector(double x, double y, double z) { this.x=x; this.y=y; this.z=z; }
    public double getX() { return x; } public double getY() { return y; } public double getZ() { return z; }
    public Vector setX(double x) { this.x=x; return this; } public Vector setY(double y) { this.y=y; return this; } public Vector setZ(double z) { this.z=z; return this; }
    public Vector add(Vector other) { Objects.requireNonNull(other); return setX(x+other.x).setY(y+other.y).setZ(z+other.z); }
    public Vector subtract(Vector other) { Objects.requireNonNull(other); return setX(x-other.x).setY(y-other.y).setZ(z-other.z); }
    public Vector multiply(double scalar) { return setX(x*scalar).setY(y*scalar).setZ(z*scalar); }
    public double lengthSquared() { return x*x+y*y+z*z; }
    @Override public Vector clone() { return new Vector(x,y,z); }
}

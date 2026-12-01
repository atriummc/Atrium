package org.bukkit;

import java.util.Objects;

public class Location implements Cloneable {
    private final World world; private double x,y,z; private float yaw,pitch;
    public Location(World world, double x, double y, double z) { this(world,x,y,z,0,0); }
    public Location(World world, double x, double y, double z, float yaw, float pitch) { this.world=world; this.x=x; this.y=y; this.z=z; this.yaw=yaw; this.pitch=pitch; }
    public World getWorld(){return world;} public double getX(){return x;} public double getY(){return y;} public double getZ(){return z;}
    public float getYaw(){return yaw;} public float getPitch(){return pitch;}
    public Location setX(double v){x=v;return this;} public Location setY(double v){y=v;return this;} public Location setZ(double v){z=v;return this;}
    public Location setYaw(float v){yaw=v;return this;} public Location setPitch(float v){pitch=v;return this;}
    public Vector toVector(){return new Vector(x,y,z);} @Override public Location clone(){return new Location(world,x,y,z,yaw,pitch);}
    @Override public boolean equals(Object o){if(!(o instanceof Location l))return false;return Objects.equals(world,l.world)&&x==l.x&&y==l.y&&z==l.z&&yaw==l.yaw&&pitch==l.pitch;}
    @Override public int hashCode(){return Objects.hash(world,x,y,z,yaw,pitch);}
}

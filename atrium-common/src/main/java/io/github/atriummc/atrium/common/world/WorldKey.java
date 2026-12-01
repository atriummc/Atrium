package io.github.atriummc.atrium.common.world;

import java.util.Objects;

/** Stable identifier for a world/dimension. */
public record WorldKey(String namespace, String value) {
    public WorldKey {
        namespace = requirePart(namespace, "namespace");
        value = requirePart(value, "value");
    }
    public static WorldKey parse(String key) {
        Objects.requireNonNull(key, "key");
        int separator = key.indexOf(':');
        return separator < 1 ? new WorldKey("minecraft", key) : new WorldKey(key.substring(0, separator), key.substring(separator + 1));
    }
    @Override public String toString() { return namespace + ":" + value; }
    private static String requirePart(String value, String name) { return Objects.requireNonNull(value, name).isBlank() ? throwInvalid(name) : value; }
    private static String throwInvalid(String name) { throw new IllegalArgumentException(name + " must not be blank"); }
}

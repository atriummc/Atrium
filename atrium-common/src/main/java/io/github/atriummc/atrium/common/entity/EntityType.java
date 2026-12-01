package io.github.atriummc.atrium.common.entity;

import java.util.Objects;

/** Stable namespaced entity type identifier. */
public record EntityType(String namespace, String value) {
    public EntityType {
        namespace = checked(namespace, "namespace");
        value = checked(value, "value");
    }
    public static EntityType parse(String id) {
        Objects.requireNonNull(id, "id");
        int separator = id.indexOf(':');
        return separator < 1 ? new EntityType("minecraft", id) : new EntityType(id.substring(0, separator), id.substring(separator + 1));
    }
    @Override public String toString() { return namespace + ":" + value; }
    private static String checked(String value, String name) {
        Objects.requireNonNull(value, name);
        if (value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
        return value;
    }
}

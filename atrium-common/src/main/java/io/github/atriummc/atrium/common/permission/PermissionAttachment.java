package io.github.atriummc.atrium.common.permission;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class PermissionAttachment {
    private final String owner;
    private final Map<String, Boolean> permissions = new ConcurrentHashMap<>();

    public PermissionAttachment(String owner) {
        this.owner = Objects.requireNonNull(owner, "owner");
    }

    public String owner() { return owner; }
    public void setPermission(String permission, boolean value) {
        permissions.put(normalize(permission), value);
    }
    public void unsetPermission(String permission) { permissions.remove(normalize(permission)); }
    public Boolean value(String permission) { return permissions.get(normalize(permission)); }
    public Map<String, Boolean> permissions() { return Map.copyOf(permissions); }
    private static String normalize(String permission) { return Objects.requireNonNull(permission, "permission").toLowerCase(java.util.Locale.ROOT); }
}

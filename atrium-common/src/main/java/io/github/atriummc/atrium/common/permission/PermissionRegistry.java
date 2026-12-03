package io.github.atriummc.atrium.common.permission;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Locale;

public final class PermissionRegistry {
    private final Map<String, PermissionNode> nodes = new ConcurrentHashMap<>();
    public PermissionNode register(PermissionNode node) {
        if (node == null) throw new NullPointerException("node");
        nodes.put(normalize(node.name()), node);
        return node;
    }
    public PermissionNode get(String name) { return name == null ? null : nodes.get(normalize(name)); }
    public Map<String, PermissionNode> all() { return Map.copyOf(nodes); }

    private static String normalize(String name) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("permission name cannot be blank");
        return name.trim().toLowerCase(Locale.ROOT);
    }
}

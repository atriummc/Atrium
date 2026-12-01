package io.github.atriummc.atrium.common.permission;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class PermissionRegistry {
    private final Map<String, PermissionNode> nodes = new ConcurrentHashMap<>();
    public PermissionNode register(PermissionNode node) { nodes.put(node.name(), node); return node; }
    public PermissionNode get(String name) { return nodes.get(name.toLowerCase(java.util.Locale.ROOT)); }
    public Map<String, PermissionNode> all() { return Map.copyOf(nodes); }
}

package io.github.atriummc.atrium.common.permission;

public interface PermissionSubject {
    /**
     * Stable permission subject identifier.
     *
     * The default keeps older Player implementations source-compatible while
     * platform adapters can override it with a UUID or username.
     */
    default String permissionName() { return ""; }
    boolean isOperator();
    boolean hasPermission(String permission);
    default boolean hasPermission(PermissionNode node) { return hasPermission(node.name()); }
}

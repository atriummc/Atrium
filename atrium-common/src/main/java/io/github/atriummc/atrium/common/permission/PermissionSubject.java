package io.github.atriummc.atrium.common.permission;

public interface PermissionSubject {
    String permissionName();
    boolean isOperator();
    boolean hasPermission(String permission);
    default boolean hasPermission(PermissionNode node) { return hasPermission(node.name()); }
}

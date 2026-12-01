package io.github.atriummc.atrium.common.permission;

import java.util.Objects;

public record PermissionNode(String name, String description, PermissionDefault defaultValue) {
    public PermissionNode {
        name = Objects.requireNonNull(name, "name").toLowerCase(java.util.Locale.ROOT);
        description = description == null ? "" : description;
        defaultValue = defaultValue == null ? PermissionDefault.FALSE : defaultValue;
    }
    public PermissionNode(String name) { this(name, "", PermissionDefault.FALSE); }
}

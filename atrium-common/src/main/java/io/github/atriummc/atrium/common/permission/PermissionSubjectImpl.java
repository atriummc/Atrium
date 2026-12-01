package io.github.atriummc.atrium.common.permission;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PermissionSubjectImpl implements PermissionSubject {
    private final String name;
    private final boolean operator;
    private final PermissionRegistry registry;
    private final List<PermissionAttachment> attachments = new CopyOnWriteArrayList<>();
    public PermissionSubjectImpl(String name, boolean operator, PermissionRegistry registry) {
        this.name = name; this.operator = operator; this.registry = registry;
    }
    public String permissionName() { return name; }
    public boolean isOperator() { return operator; }
    public PermissionAttachment addAttachment(String owner) { PermissionAttachment a = new PermissionAttachment(owner); attachments.add(a); return a; }
    public void removeAttachment(PermissionAttachment attachment) { attachments.remove(attachment); }
    public boolean hasPermission(String permission) {
        String key = permission.toLowerCase(java.util.Locale.ROOT);
        Boolean explicit = null;
        for (PermissionAttachment a : attachments) { if (a.value(key) != null) explicit = a.value(key); }
        if (explicit != null) return explicit;
        PermissionNode node = registry.get(key);
        if (node == null) return false;
        return switch (node.defaultValue()) { case TRUE -> true; case OP -> operator; case NOT_OP -> !operator; case FALSE -> false; };
    }
}

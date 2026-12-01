package io.github.atriummc.atrium.common.entity;

import java.util.UUID;

/** Platform-neutral player surface used by common plugins. */
public interface Player extends LivingEntity {
    String name();
    void sendMessage(String message);
    default boolean hasPermission(String permission) { return false; }
    default UUID uniqueId() { return id(); }
}

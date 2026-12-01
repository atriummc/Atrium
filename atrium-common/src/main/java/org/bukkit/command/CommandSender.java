package org.bukkit.command;

/** Minimal source-compatible Bukkit command sender facade. */
public interface CommandSender {
    void sendMessage(String message);
    default boolean hasPermission(String permission) { return permission == null || permission.isBlank(); }
}

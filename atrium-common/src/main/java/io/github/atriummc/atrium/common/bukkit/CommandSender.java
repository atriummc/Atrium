package io.github.atriummc.atrium.common.bukkit;

/** Minimal Bukkit-compatible command sender contract. */
public interface CommandSender {
    void sendMessage(String message);
    default boolean hasPermission(String permission) { return permission == null || permission.isBlank(); }
}

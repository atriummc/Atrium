package io.github.atriummc.atrium.common.command;

/** Source capable of executing commands and receiving feedback. */
public interface CommandSender {
    String name();
    void sendMessage(String message);
    default boolean hasPermission(String permission) { return permission == null || permission.isBlank(); }
}

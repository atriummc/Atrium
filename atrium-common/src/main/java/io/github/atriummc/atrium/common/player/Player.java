package io.github.atriummc.atrium.common.player;

import io.github.atriummc.atrium.common.permission.PermissionSubject;
import java.util.UUID;

public interface Player extends ChatSink, PermissionSubject {
    UUID uniqueId();
    String name();
    void kick(ChatMessage reason);
    default void sendMessage(String message) { sendMessage(ChatMessage.of(message)); }
}

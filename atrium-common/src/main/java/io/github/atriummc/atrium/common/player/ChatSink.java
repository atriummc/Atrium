package io.github.atriummc.atrium.common.player;

@FunctionalInterface
public interface ChatSink { void sendMessage(ChatMessage message); }

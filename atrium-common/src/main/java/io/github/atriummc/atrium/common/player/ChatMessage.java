package io.github.atriummc.atrium.common.player;

import java.util.Objects;

public record ChatMessage(String plainText) {
    public ChatMessage { plainText = Objects.requireNonNull(plainText, "plainText"); }
    public static ChatMessage of(String text) { return new ChatMessage(text); }
}

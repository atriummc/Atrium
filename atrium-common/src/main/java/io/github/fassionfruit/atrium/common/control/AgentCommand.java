package io.github.fassionfruit.atrium.common.control;

import java.util.Objects;

public record AgentCommand(String action, String bearerToken) {
    public AgentCommand {
        if (action == null || action.isBlank()) throw new IllegalArgumentException("action is blank");
        Objects.requireNonNull(bearerToken, "bearerToken");
    }
}

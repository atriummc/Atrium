package io.github.fassionfruit.atrium.common.control;

import java.util.Objects;

public final class AgentAuthorizer {
    private final String token;

    public AgentAuthorizer(String token) {
        if (token == null || token.length() < 32) throw new IllegalArgumentException("Agent token must be at least 32 characters");
        this.token = token;
    }

    public boolean authorized(AgentCommand command) {
        return Objects.equals(token, command.bearerToken());
    }
}

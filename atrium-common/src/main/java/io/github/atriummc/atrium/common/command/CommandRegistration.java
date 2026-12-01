package io.github.atriummc.atrium.common.command;

/** Idempotent handle returned when a command is registered. */
public interface CommandRegistration extends AutoCloseable {
    String name();
    boolean isRegistered();
    @Override void close();
}

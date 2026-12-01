package io.github.atriummc.atrium.common.command;

@FunctionalInterface
public interface CommandExecutor {
    boolean execute(CommandContext context);
}

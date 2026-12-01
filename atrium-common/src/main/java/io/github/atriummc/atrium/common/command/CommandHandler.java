package io.github.atriummc.atrium.common.command;

@FunctionalInterface
public interface CommandHandler {
    CommandResult execute(CommandContext context);
}

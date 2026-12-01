package io.github.atriummc.atrium.common.command;

import java.util.List;
import java.util.Objects;

public record CommandContext(CommandSender sender, String label, List<String> arguments) {
    public CommandContext {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(label, "label");
        arguments = List.copyOf(arguments);
    }
}

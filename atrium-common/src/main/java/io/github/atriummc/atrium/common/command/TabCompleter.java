package io.github.atriummc.atrium.common.command;

import java.util.List;

@FunctionalInterface
public interface TabCompleter {
    List<String> complete(CommandContext context);
}

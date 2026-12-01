package io.github.atriummc.atrium.common.command;

import java.util.List;

@FunctionalInterface
public interface CommandSuggestionProvider {
    List<String> suggest(CommandContext context);
}

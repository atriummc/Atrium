package io.github.atriummc.atrium.common.event.player;

import io.github.atriummc.atrium.common.bukkit.AtriumEvent;
import io.github.atriummc.atrium.common.player.Player;
import java.util.Objects;

/** Base type for events caused by a player. */
public abstract class PlayerEvent implements AtriumEvent {
    private final Player player;

    protected PlayerEvent(Player player) {
        this.player = Objects.requireNonNull(player, "player");
    }

    public final Player player() { return player; }
    public final Player getPlayer() { return player; }
}

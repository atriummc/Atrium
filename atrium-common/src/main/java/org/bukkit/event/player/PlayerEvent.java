package org.bukkit.event.player;

import org.bukkit.entity.Player;
import java.util.Objects;

public abstract class PlayerEvent implements org.bukkit.event.Event {
    private final Player player;
    protected PlayerEvent(Player player) { this.player = Objects.requireNonNull(player, "player"); }
    public Player getPlayer() { return player; }
}

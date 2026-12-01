package io.github.atriummc.atrium.common.event.player;

import io.github.atriummc.atrium.common.player.Player;

/** Fired after a player has joined the server. */
public final class PlayerJoinEvent extends PlayerEvent {
    private String joinMessage;

    public PlayerJoinEvent(Player player) { this(player, null); }

    public PlayerJoinEvent(Player player, String joinMessage) {
        super(player);
        this.joinMessage = joinMessage;
    }

    public String joinMessage() { return joinMessage; }
    public String getJoinMessage() { return joinMessage; }
    public void joinMessage(String message) { joinMessage = message; }
    public void setJoinMessage(String message) { joinMessage = message; }
}

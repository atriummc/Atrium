package io.github.atriummc.atrium.common.event.player;

import io.github.atriummc.atrium.common.player.Player;

/** Fired when a player leaves the server. */
public final class PlayerQuitEvent extends PlayerEvent {
    private String quitMessage;

    public PlayerQuitEvent(Player player) { this(player, null); }

    public PlayerQuitEvent(Player player, String quitMessage) {
        super(player);
        this.quitMessage = quitMessage;
    }

    public String quitMessage() { return quitMessage; }
    public String getQuitMessage() { return quitMessage; }
    public void quitMessage(String message) { quitMessage = message; }
    public void setQuitMessage(String message) { quitMessage = message; }
}

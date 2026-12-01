package org.bukkit.event.player;

import org.bukkit.entity.Player;

public class PlayerQuitEvent extends PlayerEvent {
    private String quitMessage;
    public PlayerQuitEvent(Player player, String message) { super(player); quitMessage=message; }
    public String getQuitMessage(){return quitMessage;} public void setQuitMessage(String value){quitMessage=value;}
}

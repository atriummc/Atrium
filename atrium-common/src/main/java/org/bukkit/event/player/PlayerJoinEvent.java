package org.bukkit.event.player;

import org.bukkit.entity.Player;

public class PlayerJoinEvent extends PlayerEvent {
    private String joinMessage;
    public PlayerJoinEvent(Player player, String message) { super(player); joinMessage=message; }
    public String getJoinMessage(){return joinMessage;} public void setJoinMessage(String value){joinMessage=value;}
}

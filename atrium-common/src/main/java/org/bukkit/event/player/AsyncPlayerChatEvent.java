package org.bukkit.event.player;

import org.bukkit.entity.Player;
import java.util.Set;

public class AsyncPlayerChatEvent extends PlayerEvent implements org.bukkit.event.Cancellable {
    private final Set<Player> recipients; private String message; private String format; private boolean cancelled;
    public AsyncPlayerChatEvent(boolean async, Player player, String message, Set<Player> recipients) { this(player,message,"<%1$s> %2$s",recipients); }
    public AsyncPlayerChatEvent(Player player, String message, String format, Set<Player> recipients) { super(player); this.message=message;this.format=format;this.recipients=recipients; }
    public String getMessage(){return message;} public void setMessage(String v){message=v;} public String getFormat(){return format;} public void setFormat(String v){format=v;} public Set<Player> getRecipients(){return recipients;}
    public boolean isCancelled(){return cancelled;} public void setCancelled(boolean v){cancelled=v;}
}

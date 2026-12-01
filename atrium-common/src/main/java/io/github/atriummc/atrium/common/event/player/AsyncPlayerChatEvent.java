package io.github.atriummc.atrium.common.event.player;

import io.github.atriummc.atrium.common.bukkit.CancellableEvent;
import io.github.atriummc.atrium.common.player.Player;
import java.util.Objects;

/** Fired when a player sends chat; handlers may cancel or rewrite the message. */
public final class AsyncPlayerChatEvent extends PlayerEvent implements CancellableEvent {
    private String message;
    private String format;
    private boolean cancelled;

    public AsyncPlayerChatEvent(Player player, String message) {
        this(player, message, "<%s> %s");
    }

    public AsyncPlayerChatEvent(Player player, String message, String format) {
        super(player);
        this.message = Objects.requireNonNull(message, "message");
        this.format = Objects.requireNonNull(format, "format");
    }

    public String message() { return message; }
    public String getMessage() { return message; }
    public void message(String value) { message = Objects.requireNonNull(value, "message"); }
    public void setMessage(String value) { message(value); }
    public String format() { return format; }
    public String getFormat() { return format; }
    public void format(String value) { format = Objects.requireNonNull(value, "format"); }
    public void setFormat(String value) { format(value); }
    @Override public boolean cancelled() { return cancelled; }
    @Override public void cancelled(boolean value) { cancelled = value; }
    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean value) { cancelled = value; }
}

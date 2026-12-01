package io.github.atriummc.atrium.common.event.player;

import static org.junit.jupiter.api.Assertions.*;

import io.github.atriummc.atrium.common.bukkit.EventBus;
import io.github.atriummc.atrium.common.player.ChatMessage;
import io.github.atriummc.atrium.common.player.Player;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerEventTest {
    @Test void joinAndQuitExposePlayerAndMutableMessages() {
        Player player = player();
        PlayerJoinEvent join = new PlayerJoinEvent(player, "joined");
        PlayerQuitEvent quit = new PlayerQuitEvent(player, "left");
        assertSame(player, join.getPlayer());
        join.setJoinMessage("welcome");
        quit.setQuitMessage("goodbye");
        assertEquals("welcome", join.joinMessage());
        assertEquals("goodbye", quit.quitMessage());
    }

    @Test void chatCanBeRewrittenAndCancelledThroughEventBus() {
        Player player = player();
        AsyncPlayerChatEvent chat = new AsyncPlayerChatEvent(player, "hello");
        EventBus bus = new EventBus();
        bus.register(AsyncPlayerChatEvent.class, EventBus.Priority.NORMAL, event -> {
            event.setMessage("rewritten");
            event.setCancelled(true);
        });
        bus.dispatch(chat);
        assertEquals("rewritten", chat.getMessage());
        assertTrue(chat.isCancelled());
    }

    private static Player player() {
        return new Player() {
            public UUID uniqueId() { return UUID.randomUUID(); }
            public String name() { return "tester"; }
            public void kick(ChatMessage reason) { }
            public void sendMessage(ChatMessage message) { }
            public boolean hasPermission(String permission) { return true; }
            public boolean isOperator() { return true; }
        };
    }
}

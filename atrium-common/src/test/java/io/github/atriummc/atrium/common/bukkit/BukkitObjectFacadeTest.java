package io.github.atriummc.atrium.common.bukkit;

import io.github.atriummc.atrium.common.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BukkitObjectFacadeTest {
    @Test void bukkitPrimitivesExposeExpectedMutableOperations() {
        org.bukkit.Vector vector = new org.bukkit.Vector(1, 2, 3).add(new org.bukkit.Vector(2, 0, -1));
        assertEquals(3, vector.getX());
        assertEquals(2, vector.getY());
        assertEquals(2, vector.getZ());

        org.bukkit.Location location = new org.bukkit.Location(null, 1, 2, 3, 90, 10);
        assertEquals(90, location.getYaw());
        assertEquals(3, location.toVector().getZ());
        assertTrue(org.bukkit.Material.AIR.isAir());
    }

    @Test void internalEventsAreBukkitEventsAndCancellableEventsAreCompatible() {
        io.github.atriummc.atrium.common.player.Player player = new io.github.atriummc.atrium.common.player.Player() {
            public java.util.UUID uniqueId() { return java.util.UUID.randomUUID(); }
            public String name() { return "test"; }
            public void sendMessage(io.github.atriummc.atrium.common.player.ChatMessage ignored) { }
            public boolean hasPermission(String ignored) { return true; }
            public boolean isOperator() { return true; }
            public void kick(io.github.atriummc.atrium.common.player.ChatMessage ignored) { }
        };
        PlayerJoinEvent event = new PlayerJoinEvent(player, "joined");
        assertInstanceOf(org.bukkit.event.Event.class, event);
        assertEquals("joined", event.joinMessage());
        var chat = new io.github.atriummc.atrium.common.event.player.AsyncPlayerChatEvent(player, "hello");
        assertInstanceOf(org.bukkit.event.Cancellable.class, chat);
        chat.setCancelled(true);
        assertTrue(chat.isCancelled());
    }
}

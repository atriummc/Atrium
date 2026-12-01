package io.github.atriummc.atrium.common.event.entity;

import static org.junit.jupiter.api.Assertions.*;

import io.github.atriummc.atrium.common.entity.Entity;
import io.github.atriummc.atrium.common.event.entity.EntityDamageEvent;
import io.github.atriummc.atrium.common.event.entity.EntityDeathEvent;
import io.github.atriummc.atrium.common.event.entity.EntitySpawnEvent;
import io.github.atriummc.atrium.common.world.Location;
import io.github.atriummc.atrium.common.world.Vector3;
import io.github.atriummc.atrium.common.world.World;
import io.github.atriummc.atrium.common.world.WorldKey;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EntityEventTest {
    @Test void spawnEventExposesEntityAndSupportsCancellation() {
        Entity entity = entity();
        EntitySpawnEvent event = new EntitySpawnEvent(entity);
        assertSame(entity, event.getEntity());
        assertFalse(event.isCancelled());
        event.setCancelled(true);
        assertTrue(event.cancelled());
    }

    @Test void damageEventExposesDamagerAndAllowsDamageRewrite() {
        Entity entity = entity();
        Entity damager = entity();
        EntityDamageEvent event = new EntityDamageEvent(entity, damager, 4.5);
        event.setDamage(2.0);
        event.setCancelled(true);
        assertSame(damager, event.getDamager());
        assertEquals(2.0, event.damage());
        assertTrue(event.isCancelled());
        assertThrows(IllegalArgumentException.class, () -> event.setDamage(-1));
    }

    @Test void deathMessageCanBeChanged() {
        EntityDeathEvent event = new EntityDeathEvent(entity(), "old");
        event.setDeathMessage("new");
        assertEquals("new", event.deathMessage());
    }

    @Test void distanceAcrossWorldsIsInfinite() {
        Entity first = entity();
        Entity second = new Entity() {
            public UUID id() { return UUID.randomUUID(); }
            public World world() { return null; }
            public Location location() { return new Location(new WorldKey("minecraft", "nether"), 0, 0, 0); }
            public void teleport(Location value) { }
            public Vector3 velocity() { return Vector3.ZERO; }
            public void setVelocity(Vector3 value) { }
            public boolean valid() { return true; }
            public void remove() { }
        };
        assertEquals(Double.POSITIVE_INFINITY, first.distanceSquared(second));
        assertThrows(NullPointerException.class, () -> first.distanceSquared(null));
    }

    private static Entity entity() {
        return new Entity() {
            private Location location = new Location(new WorldKey("minecraft", "overworld"), 0, 0, 0);
            public UUID id() { return UUID.randomUUID(); }
            public World world() { return null; }
            public Location location() { return location; }
            public void teleport(Location value) { location = value; }
            public Vector3 velocity() { return new Vector3(0, 0, 0); }
            public void setVelocity(Vector3 value) { }
            public boolean valid() { return true; }
            public void remove() { }
        };
    }
}

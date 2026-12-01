package io.github.atriummc.atrium.common.world;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class WorldModelTest {
    @Test void coordinatesAndLocationsAreStable() {
        var location = new Location(WorldKey.parse("minecraft:overworld"), -1.2, 64.9, 3.0);
        assertEquals(new BlockPos(-2, 64, 3), location.block());
        assertEquals("minecraft:overworld", location.world().toString());
    }

    @Test void blockPropertiesAreImmutable() {
        var state = new BlockState("minecraft:stone", Map.of("axis", "x"));
        assertEquals("x", state.property("axis"));
        assertThrows(UnsupportedOperationException.class, () -> state.properties().put("x", "y"));
    }
}

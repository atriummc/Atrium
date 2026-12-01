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

    @Test void vectorOperationsRejectMissingOperands() {
        assertThrows(NullPointerException.class, () -> Vector3.ZERO.add(null));
        assertThrows(NullPointerException.class, () -> Vector3.ZERO.subtract(null));
    }

    @Test void worldDefaultsAreSafeAndConservative() {
        World world = new World() {
            public WorldKey key() { return WorldKey.parse("minecraft:overworld"); }
            public long gameTime() { return 0; }
            public BlockState blockAt(BlockPos position) { return new BlockState("minecraft:air"); }
            public boolean setBlock(BlockPos position, BlockState state) { return false; }
        };
        assertEquals("minecraft:overworld", world.name());
        assertTrue(world.entities().isEmpty());
        assertTrue(world.entity(null).isEmpty());
        assertFalse(world.isChunkLoaded(0, 0));
    }
}

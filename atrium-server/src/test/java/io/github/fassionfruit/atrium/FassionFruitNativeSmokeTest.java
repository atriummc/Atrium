package io.github.fassionfruit.atrium;

import io.github.fassionfruit.atrium.bindings.AtriumNative;
import java.lang.foreign.Arena;
import java.lang.foreign.ValueLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class FassionFruitNativeSmokeTest {
    @Test
    void callsTheNativeAbiAndChunkAccessorsThroughFfm() {
        assertEquals(1, AtriumNative.petal_native_abi_version());

        try (Arena arena = Arena.ofConfined()) {
            var handle = arena.allocate(ValueLayout.ADDRESS);
            assertEquals(0, AtriumNative.petal_chunk_create(2, -3, 0, 16, 8, handle));

            var chunk = handle.get(ValueLayout.ADDRESS, 0);
            var block = arena.allocate(ValueLayout.JAVA_SHORT);
            assertEquals(0, AtriumNative.petal_chunk_set_block(chunk, (byte) 1, 4, (byte) 2, (short) 1));
            assertEquals(0, AtriumNative.petal_chunk_get_block(chunk, (byte) 1, 4, (byte) 2, block));
            assertEquals(1, block.get(ValueLayout.JAVA_SHORT, 0));

            AtriumNative.petal_chunk_destroy(chunk);
        }
    }
}

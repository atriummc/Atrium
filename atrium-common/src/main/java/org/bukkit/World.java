package org.bukkit;

import java.util.UUID;

public interface World {
    String getName();
    UUID getUID();
    long getGameTime();
    Material getBlockTypeAt(int x, int y, int z);
    boolean setBlockTypeAt(int x, int y, int z, Material material);
}

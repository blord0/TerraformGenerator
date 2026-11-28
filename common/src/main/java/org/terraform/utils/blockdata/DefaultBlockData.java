package org.terraform.utils.blockdata;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Shared default block data per material. Material.createBlockData() builds
 * and parses a new instance on every call, which adds up when it is done for
 * every block of terrain.
 * <br>
 * The returned instances are shared, so never modify them. Only pass them to
 * methods that read the data, such as ChunkData.setBlock or setBlockData.
 */
public final class DefaultBlockData {
    private static final AtomicReferenceArray<BlockData> CACHE = new AtomicReferenceArray<>(Material.values().length);

    private DefaultBlockData() {
    }

    public static @NotNull BlockData of(@NotNull Material material) {
        BlockData data = CACHE.get(material.ordinal());
        if (data == null) {
            data = material.createBlockData();
            CACHE.set(material.ordinal(), data);
        }
        return data;
    }
}

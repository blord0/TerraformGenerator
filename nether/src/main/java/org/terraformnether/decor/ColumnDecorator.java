package org.terraformnether.decor;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.jetbrains.annotations.NotNull;
import org.terraformnether.NetherConfig;
import org.terraformnether.NetherNoise;
import org.terraformnether.NetherTerrain;

/**
 * Places the small decorations of a chunk, one column at a time. Each column only looks at
 * itself, so there's nothing for neighbouring chunks to disagree on.
 */
public final class ColumnDecorator {

    private static final long SALT = 0x452821E638D01377L;
    private static final int MIN_HEIGHT = 3;

    private final NetherTerrain terrain;
    private final ChunkData chunk;
    private int x;
    private int z;

    private ColumnDecorator(NetherTerrain terrain, ChunkData chunk) {
        this.terrain = terrain;
        this.chunk = chunk;
    }

    public static void decorate(@NotNull NetherTerrain terrain, @NotNull ChunkData chunk, int chunkX, int chunkZ) {
        ColumnDecorator column = new ColumnDecorator(terrain, chunk);
        for (int x = chunkX << 4; x < (chunkX << 4) + 16; x++) {
            for (int z = chunkZ << 4; z < (chunkZ << 4) + 16; z++) {
                column.x = x;
                column.z = z;
                column.decorate(BiomeStyles.of(terrain.biome(x, z)));
            }
        }
    }

    private void decorate(BiomeStyle style) {
        int y = terrain.config().lavaLevel();
        while (y < terrain.topY() - 1) {
            if (!type(y).isAir()) {
                y++;
                continue;
            }
            int floor = y - 1;
            while (y < terrain.topY() - 1 && type(y).isAir()) {
                y++;
            }
            Spot spot = new Spot(x, z, floor, y, type(floor) == Material.LAVA);
            if (spot.height() >= MIN_HEIGHT) {
                style.decorate(this, spot);
            }
        }
    }

    @NotNull NetherConfig.Decoration settings() {
        return terrain.config().decoration();
    }

    @NotNull Material type(int y) {
        return chunk.getType(x & 15, y, z & 15);
    }

    void set(int y, @NotNull BlockData data) {
        chunk.setBlock(x & 15, y, z & 15, data);
    }

    /**
     * @return a random number from 0 to 1, always the same for this block and salt
     */
    double random(int y, int salt) {
        return NetherNoise.SeedNoise.hash01(terrain.noise().seed() ^ SALT * (salt + 1), x, y, z);
    }

    /**
     * @return about -1 to 1, for things that grow in patches
     */
    double patch(int salt, double size) {
        return terrain.noise().sampleSurface2D(x + salt * 1931.0, z - salt * 2417.0, size);
    }
}

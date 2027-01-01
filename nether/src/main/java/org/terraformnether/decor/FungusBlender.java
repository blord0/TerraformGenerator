package org.terraformnether.decor;

import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraformnether.NetherBiomeProvider;
import org.terraformnether.NetherChunkGenerator;
import org.terraformnether.NetherConfig;
import org.terraformnether.NetherNoise;
import org.terraformnether.NetherTerrain;
import org.terraformnether.TerraformNetherPlugin;

import java.util.BitSet;
import java.util.Random;

/**
 * Vanilla's huge fungi in the mixed forest are plain warped ones. This gives them the same mix of
 * both kinds as the rest.
 */
public final class FungusBlender extends BlockPopulator {

    /** The stem of a thick one goes on a block past where it was planted, maybe in the next chunk. */
    private static final int STEM_MARGIN = 1;
    /** How far a cap reaches from its stem. */
    private static final int CAP = 4;
    /** How far a cap hangs down from the top of the stem. */
    private static final int HANG = 9;

    private final TerraformNetherPlugin plugin;
    private final NetherChunkGenerator generator;

    public FungusBlender(@NotNull TerraformNetherPlugin plugin, @NotNull NetherChunkGenerator generator) {
        this.plugin = plugin;
        this.generator = generator;
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                         @NotNull LimitedRegion region) {
        NetherConfig config = plugin.getNetherConfig();
        if (!config.decoration().enabled()) {
            return;
        }
        FeaturePlanner features = generator.features(worldInfo);
        NetherTerrain terrain = features.terrain();
        int minX = (chunkX << 4) - STEM_MARGIN;
        int minZ = (chunkZ << 4) - STEM_MARGIN;
        int size = 16 + 2 * STEM_MARGIN;
        // Only worked out if there's something to change
        @Nullable BitSet planned = null;
        for (int x = minX; x < minX + size; x++) {
            for (int z = minZ; z < minZ + size; z++) {
                if (terrain.biome(x, z) != NetherBiomeProvider.IDX_MIXED) {
                    continue;
                }
                for (int y = config.lavaLevel(); y < terrain.topY() - 1; y++) {
                    if (!isStem(region.getType(x, y, z))) {
                        continue;
                    }
                    int bottom = y;
                    while (y < terrain.topY() - 1 && isStem(region.getType(x, y + 1, z))) {
                        y++;
                    }
                    if (planned == null) {
                        planned = features.planned(chunkX, chunkZ);
                    }
                    blendStem(region, terrain.noise(), x, bottom, y, z);
                    blendCap(region, terrain, planned, chunkX, chunkZ, x, y, z);
                }
            }
        }
    }

    private static void blendStem(LimitedRegion region, NetherNoise.SeedNoise noise, int x, int bottom, int top, int z) {
        for (int y = bottom; y <= top; y++) {
            double level = 0.1 + 0.9 * (y - bottom) / Math.max(1, top - bottom);
            boolean crimson = FusedBlend.bark(noise, x, y, z, level) == Blocks.CRIMSON_HYPHAE;
            region.setType(x, y, z, crimson ? Material.CRIMSON_STEM : Material.WARPED_STEM);
        }
    }

    private static void blendCap(LimitedRegion region, NetherTerrain terrain, BitSet planned, int chunkX, int chunkZ,
                                 int stemX, int top, int stemZ) {
        for (int x = stemX - CAP; x <= stemX + CAP; x++) {
            for (int z = stemZ - CAP; z <= stemZ + CAP; z++) {
                for (int y = Math.max(1, top - HANG); y <= Math.min(top + 1, terrain.topY() - 1); y++) {
                    // The ground and the giant ones have a mix of their own
                    if (region.getType(x, y, z) == Material.WARPED_WART_BLOCK && !terrain.isSolid(x, y, z)
                            && !planned.get(FeaturePlanner.plannedIndex(x, y, z, chunkX, chunkZ))) {
                        double level = 0.05 + (y - top + 4) / 5.0;
                        region.setType(x, y, z, FusedBlend.flesh(terrain.noise(), x, y, z, level, 0.45).getMaterial());
                    }
                }
            }
        }
    }

    /**
     * @return whether it's part of a vanilla fungus. The stems of the giant ones are all hyphae.
     */
    private static boolean isStem(Material type) {
        return type == Material.WARPED_STEM || type == Material.CRIMSON_STEM;
    }
}

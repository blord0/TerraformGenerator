package org.terraform.biome.chinaregions;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.chunkdata.ITfgChunkData;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.GenUtils;
import org.terraform.utils.noise.FastNoise;

/**
 * Long bare ridges of red, orange, yellow and pale strata, tilted so that the
 * stripes run across the slopes
 */
public class ZhangyeDanxiaHandler extends BiomeHandler {

    // From the bottom of one run of strata to the top
    private static final Material[] STRATA = {
            Material.RED_TERRACOTTA, Material.RED_TERRACOTTA, Material.ORANGE_TERRACOTTA,
            Material.YELLOW_TERRACOTTA, Material.WHITE_TERRACOTTA, Material.TERRACOTTA,
            Material.RED_TERRACOTTA, Material.ORANGE_TERRACOTTA, Material.ORANGE_TERRACOTTA,
            Material.LIGHT_GRAY_TERRACOTTA, Material.BROWN_TERRACOTTA, Material.RED_TERRACOTTA,
            Material.YELLOW_TERRACOTTA, Material.TERRACOTTA, Material.WHITE_TERRACOTTA,
            Material.ORANGE_TERRACOTTA, Material.CYAN_TERRACOTTA
    };

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.BADLANDS;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.ZHANGYE_DANXIA;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.ORANGE_TERRACOTTA,
                Material.ORANGE_TERRACOTTA,
                Material.ORANGE_TERRACOTTA,
                Material.ORANGE_TERRACOTTA
        };
    }

    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        return HeightMap.CORE.getHeight(tw, x, z)
               + 3 * ChinaTerrain.edge(tw, BiomeBank.ZHANGYE_DANXIA, x, z, 1);
    }

    @Override
    public BiomeHandler getTransformHandler() {
        return this;
    }

    @Override
    public void transformTerrain(@NotNull ChunkCache cache,
                                 @NotNull TerraformWorld tw,
                                 Random random,
                                 @NotNull ITfgChunkData chunk,
                                 int x,
                                 int z,
                                 int chunkX,
                                 int chunkZ)
    {
        int rawX = chunkX * 16 + x;
        int rawZ = chunkZ * 16 + z;
        int ground = cache.getTransformedHeight(x, z);
        double edge = ChinaTerrain.edge(tw, BiomeBank.ZHANGYE_DANXIA, rawX, rawZ, 0.7);
        // The ridges and their stripes both run along this direction
        float along = rawX * 0.8f + rawZ * 0.6f;
        float across = rawZ * 0.8f - rawX * 0.6f;
        FastNoise ridges = ChinaTerrain.noise(tw, 7701, 0.018f);
        double ridge = Math.max(0, 1 - Math.abs(ridges.GetNoise(along * 0.3f, across)) * 2.4);
        double gullies = ChinaTerrain.noise(tw, 7702, 0.07f).GetNoise(rawX, rawZ);
        int top = ground + (int) Math.round(Math.max(0, 30 * Math.pow(ridge, 1.4) + 3 * gullies) * edge);

        double warp = 4 * ChinaTerrain.noise(tw, 7703, 0.012f).GetNoise(rawX, rawZ);
        for (int y = ground - 6; y <= top; y++) {
            int layer = (int) Math.floor((y + along * 0.16 + warp) / 2);
            chunk.setBlock(x, y, z, STRATA[Math.floorMod(layer, STRATA.length)]);
        }
        cache.writeTransformedHeight(x, z, (short) top);
    }

    @Override
    public void populateSmallItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        // Nearly bare: a few dry plants where soil collects at the foot of the ridges
        if (surfaceY < HeightMap.getBlockHeight(tw, rawX, rawZ) + 3
            && GenUtils.chance(random, 1, 90)
            && data.getType(rawX, surfaceY + 1, rawZ).isAir()
            && data.getType(rawX, surfaceY, rawZ).name().endsWith("TERRACOTTA"))
        {
            PlantBuilder.build(random, data, rawX, surfaceY + 1, rawZ,
                    PlantBuilder.DEAD_BUSH, PlantBuilder.SHORT_DRY_GRASS);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        ChinaDecor.herd(tw, random, data, BiomeBank.ZHANGYE_DANXIA, EntityType.RABBIT, 1, 2, 3);
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.BADLANDS_BEACH;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.BADLANDS_RIVER;
    }
}

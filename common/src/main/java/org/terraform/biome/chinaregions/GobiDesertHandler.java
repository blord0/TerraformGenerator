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
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.chunkdata.ITfgChunkData;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.GenUtils;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.version.V_1_20;

/**
 * Stony desert: wide gravel flats, patches of sand and bare earth, wind-carved
 * outcrops and camels
 */
public class GobiDesertHandler extends BiomeHandler {

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.DESERT;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.GOBI_DESERT;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.SAND,
                Material.SANDSTONE,
                Material.SANDSTONE,
                Material.STONE
        };
    }

    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        return ChinaTerrain.flattened(tw, BiomeBank.GOBI_DESERT, x, z, TerraformGenerator.seaLevel + 7, 0.75);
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
        double edge = ChinaTerrain.edge(tw, BiomeBank.GOBI_DESERT, rawX, rawZ, 1);
        // Outcrops are drawn out in the direction of the wind, and flat topped
        double outcrop = ChinaTerrain.noise(tw, 8801, 0.028f).GetNoise(rawX * 0.4f, rawZ * 1.3f);
        if (outcrop > 0.42 && edge > 0.5) {
            int height = (int) Math.round(Math.min(1, (outcrop - 0.42) * 7) * 8
                                          + 2 * ChinaTerrain.noise(tw, 8802, 0.09f).GetNoise(rawX, rawZ));
            if (height > 0) {
                for (int y = ground; y <= ground + height; y++) {
                    chunk.setBlock(x, y, z, Math.floorMod(y, 4) == 0 ? Material.TERRACOTTA
                            : Math.floorMod(y, 7) == 1 ? Material.BROWN_TERRACOTTA : Material.SANDSTONE);
                }
                cache.writeTransformedHeight(x, z, (short) (ground + height));
                return;
            }
        }

        double patch = ChinaTerrain.noise(tw, 8803, 0.02f).GetNoise(rawX, rawZ)
                       + 0.25 * ChinaTerrain.noise(tw, 8804, 0.2f).GetNoise(rawX, rawZ);
        Material surface = patch > 0.28 ? Material.SAND
                           : patch < -0.28 ? Material.COARSE_DIRT : Material.GRAVEL;
        chunk.setBlock(x, ground, z, surface);
    }

    @Override
    public void populateSmallItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        Material ground = data.getType(rawX, surfaceY, rawZ);
        // These plants can't sit on gravel
        if ((ground == Material.SAND || ground == Material.COARSE_DIRT)
            && GenUtils.chance(random, 1, 18)
            && data.getType(rawX, surfaceY + 1, rawZ).isAir())
        {
            PlantBuilder.build(random, data, rawX, surfaceY + 1, rawZ,
                    PlantBuilder.DEAD_BUSH, PlantBuilder.SHORT_DRY_GRASS, PlantBuilder.TALL_DRY_GRASS);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        ChinaDecor.herd(tw, random, data, BiomeBank.GOBI_DESERT, V_1_20.CAMEL, 1, 3, 3);
        ChinaDecor.herd(tw, random, data, BiomeBank.GOBI_DESERT, EntityType.DONKEY, 2, 3, 1);
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.DESERT_RIVER;
    }
}

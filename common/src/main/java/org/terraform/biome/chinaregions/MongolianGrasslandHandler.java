package org.terraform.biome.chinaregions;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.GenUtils;

/**
 * Open steppe: long low swells of grass and wildflowers with no trees, herds of
 * horses and sheep
 */
public class MongolianGrasslandHandler extends BiomeHandler {

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.PLAINS;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.MONGOLIAN_GRASSLAND;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE)
        };
    }

    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        double swell = 7 + 8 * ChinaTerrain.noise(tw, 3301, 0.011f).GetNoise(x, z);
        return HeightMap.CORE.getHeight(tw, x, z)
               + swell * ChinaTerrain.edge(tw, BiomeBank.MONGOLIAN_GRASSLAND, x, z, 1);
    }

    @Override
    public void populateSmallItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK
            || !data.getType(rawX, surfaceY + 1, rawZ).isAir())
        {
            return;
        }
        int roll = random.nextInt(100);
        if (roll < 45) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 49) {
            PlantBuilder.TALL_GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 53 && ChinaTerrain.noise(tw, 3302, 0.04f).GetNoise(rawX, rawZ) > 0.2) {
            // Wildflowers come in drifts of one kind
            double kind = ChinaTerrain.noise(tw, 3303, 0.015f).GetNoise(rawX, rawZ);
            PlantBuilder flower = kind > 0.15 ? PlantBuilder.CORNFLOWER
                                  : kind < -0.15 ? PlantBuilder.DANDELION : PlantBuilder.ALLIUM;
            flower.build(data, rawX, surfaceY + 1, rawZ);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (random.nextInt(40) == 0) {
            int x = data.getChunkX() * 16 + 3 + random.nextInt(10);
            int z = data.getChunkZ() * 16 + 3 + random.nextInt(10);
            int y = GenUtils.getHighestGround(data, x, z);
            if (data.getType(x, y, z) == Material.GRASS_BLOCK
                && ChinaDecor.inBiome(tw, BiomeBank.MONGOLIAN_GRASSLAND, x, y, z))
            {
                ChinaDecor.boulder(random, data, x, y, z, Material.STONE, Material.ANDESITE, Material.COBBLESTONE);
            }
        }
        ChinaDecor.herd(tw, random, data, BiomeBank.MONGOLIAN_GRASSLAND, EntityType.HORSE, 3, 5, 5);
        ChinaDecor.herd(tw, random, data, BiomeBank.MONGOLIAN_GRASSLAND, EntityType.SHEEP, 4, 7, 7);
    }
}

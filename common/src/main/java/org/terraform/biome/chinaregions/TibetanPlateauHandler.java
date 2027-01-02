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
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.GenUtils;

/**
 * High, cold, treeless grassland with stony patches, boulders and ridges that
 * carry snow
 */
public class TibetanPlateauHandler extends BiomeHandler {

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.MEADOW;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.TIBETAN_PLATEAU;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE),
                Material.STONE
        };
    }

    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        double ridge = Math.max(0, 1 - Math.abs(ChinaTerrain.noise(tw, 5501, 0.006f).GetNoise(x, z)) * 3.5);
        double rise = 40 + 6 * ChinaTerrain.noise(tw, 5502, 0.014f).GetNoise(x, z) + 30 * ridge * ridge;
        return HeightMap.CORE.getHeight(tw, x, z)
               + rise * ChinaTerrain.edge(tw, BiomeBank.TIBETAN_PLATEAU, x, z, 0.5);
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
        double stony = ChinaTerrain.noise(tw, 5503, 0.035f).GetNoise(rawX, rawZ);
        if (surfaceY > TerraformGenerator.seaLevel + 58 + random.nextInt(4)) {
            data.setType(rawX, surfaceY + 1, rawZ, Material.SNOW);
        }
        else if (stony > 0.3) {
            data.setType(rawX, surfaceY, rawZ,
                    GenUtils.randChoice(random, Material.GRAVEL, Material.STONE, Material.COARSE_DIRT));
        }
        else if (GenUtils.chance(random, 1, 6)) {
            int roll = random.nextInt(20);
            PlantBuilder plant = roll < 11 ? PlantBuilder.GRASS
                                 : roll < 17 ? PlantBuilder.SHORT_DRY_GRASS
                                 : roll < 19 ? PlantBuilder.AZURE_BLUET : PlantBuilder.ALLIUM;
            plant.build(data, rawX, surfaceY + 1, rawZ);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (random.nextInt(12) == 0) {
            int x = data.getChunkX() * 16 + 3 + random.nextInt(10);
            int z = data.getChunkZ() * 16 + 3 + random.nextInt(10);
            int y = GenUtils.getHighestGround(data, x, z);
            if (ChinaDecor.inBiome(tw, BiomeBank.TIBETAN_PLATEAU, x, y, z)) {
                ChinaDecor.boulder(random, data, x, y, z, Material.STONE, Material.ANDESITE, Material.TUFF);
            }
        }
        ChinaDecor.herd(tw, random, data, BiomeBank.TIBETAN_PLATEAU, EntityType.GOAT, 2, 4, 5);
        ChinaDecor.herd(tw, random, data, BiomeBank.TIBETAN_PLATEAU, EntityType.SHEEP, 3, 5, 4);
        ChinaDecor.herd(tw, random, data, BiomeBank.TIBETAN_PLATEAU, EntityType.COW, 2, 3, 2);
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.ROCKY_BEACH;
    }
}

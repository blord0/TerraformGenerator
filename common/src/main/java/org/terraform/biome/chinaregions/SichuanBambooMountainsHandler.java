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
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.GenUtils;

/**
 * Steep green ridges in mist, thick with bamboo, with firs on the heights and
 * pandas among the groves
 */
public class SichuanBambooMountainsHandler extends BiomeHandler {

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.BAMBOO_JUNGLE;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.SICHUAN_BAMBOO_MOUNTAINS;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE),
                Material.STONE
        };
    }

    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        double ridge = 1 - Math.abs(ChinaTerrain.noise(tw, 6601, 0.012f).GetNoise(x, z)) * 1.6;
        double rise = 5 + 45 * Math.pow(Math.max(0, ridge), 2);
        return HeightMap.CORE.getHeight(tw, x, z)
               + rise * ChinaTerrain.edge(tw, BiomeBank.SICHUAN_BAMBOO_MOUNTAINS, x, z, 0.5);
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
        double floor = ChinaTerrain.noise(tw, 6602, 0.06f).GetNoise(rawX, rawZ);
        if (floor > 0.25) {
            data.setType(rawX, surfaceY, rawZ, Material.PODZOL);
        }
        else if (floor < -0.3) {
            data.setType(rawX, surfaceY, rawZ, Material.MOSS_BLOCK);
        }
        int roll = random.nextInt(100);
        if (roll < 15) {
            PlantBuilder.FERN.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 19) {
            PlantBuilder.LARGE_FERN.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 30) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        int startX = data.getChunkX() * 16;
        int startZ = data.getChunkZ() * 16;
        for (SimpleLocation spot : GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 11)) {
            int y = GenUtils.getHighestGround(data, spot.getX(), spot.getZ());
            if (y > TerraformGenerator.seaLevel + 22
                && isForestFloor(tw, data, spot.getX(), y, spot.getZ()))
            {
                ChinaDecor.fir(random, data, spot.getX(), y + 1, spot.getZ());
            }
        }
        if (TConfig.arePlantsEnabled()) {
            for (int x = startX; x < startX + 16; x++) {
                for (int z = startZ; z < startZ + 16; z++) {
                    // Groves with clearings between them
                    if (ChinaTerrain.noise(tw, 6603, 0.025f).GetNoise(x, z) < -0.05 || random.nextInt(10) >= 3) {
                        continue;
                    }
                    int y = GenUtils.getHighestGround(data, x, z);
                    if (isForestFloor(tw, data, x, y, z)) {
                        ChinaDecor.bamboo(random, data, x, y + 1, z);
                    }
                }
            }
        }
        ChinaDecor.herd(tw, random, data, BiomeBank.SICHUAN_BAMBOO_MOUNTAINS, EntityType.PANDA, 1, 2, 8);
        ChinaDecor.herd(tw, random, data, BiomeBank.SICHUAN_BAMBOO_MOUNTAINS, EntityType.CHICKEN, 2, 3, 3);
    }

    private static boolean isForestFloor(TerraformWorld tw, PopulatorDataAbstract data, int x, int y, int z) {
        Material ground = data.getType(x, y, z);
        return (ground == Material.GRASS_BLOCK || ground == Material.PODZOL || ground == Material.MOSS_BLOCK)
               && data.getType(x, y + 1, z) != Material.WATER
               && ChinaDecor.inBiome(tw, BiomeBank.SICHUAN_BAMBOO_MOUNTAINS, x, y, z);
    }
}

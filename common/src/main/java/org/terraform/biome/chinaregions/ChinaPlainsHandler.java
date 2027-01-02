package org.terraform.biome.chinaregions;

import java.util.Random;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

/**
 * Farming country: long fields of wheat and vegetables, water channels, dirt paths
 * and rows of poplars between stretches of meadow
 */
public class ChinaPlainsHandler extends BiomeHandler {

    // Fields repeat every FIELD_LENGTH along x and FIELD_WIDTH along z. A channel
    // every nine blocks keeps all of the farmland within reach of water.
    private static final int FIELD_LENGTH = 24;
    private static final int FIELD_WIDTH = 9;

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
        return CustomBiomeType.CHINA_PLAINS;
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
        return ChinaTerrain.flattened(tw, BiomeBank.CHINA_PLAINS, x, z, TerraformGenerator.seaLevel + 5, 0.85);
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
        int along = Math.floorMod(rawX, FIELD_LENGTH);
        int across = Math.floorMod(rawZ, FIELD_WIDTH);
        if (!isFarmed(tw, rawX, rawZ) || along == 1) {
            meadow(random, data, rawX, surfaceY, rawZ);
            return;
        }
        if (along == 0) {
            data.setType(rawX, surfaceY, rawZ, Material.DIRT_PATH);
            return;
        }
        if (across == 0) {
            if (holdsWater(data, rawX, surfaceY, rawZ)) {
                data.setType(rawX, surfaceY, rawZ, Material.WATER);
            }
            return;
        }

        int plot = Math.floorMod(Math.floorDiv(rawX, FIELD_LENGTH) * 31 + Math.floorDiv(rawZ, FIELD_WIDTH) * 17
                                 + (int) tw.getSeed(), 6);
        if (plot >= 4 || !TConfig.arePlantsEnabled()) {
            // Rapeseed in flower, or a field left fallow
            if (plot == 4 && random.nextInt(3) != 0) {
                PlantBuilder.DANDELION.build(data, rawX, surfaceY + 1, rawZ);
            }
            else {
                meadow(random, data, rawX, surfaceY, rawZ);
            }
            return;
        }
        Farmland soil = (Farmland) Bukkit.createBlockData(Material.FARMLAND);
        soil.setMoisture(soil.getMaximumMoisture());
        data.setBlockData(rawX, surfaceY, rawZ, soil);
        Material crop = plot < 2 ? Material.WHEAT : plot == 2 ? Material.CARROTS : Material.POTATOES;
        Ageable plant = (Ageable) Bukkit.createBlockData(crop);
        plant.setAge(GenUtils.randInt(random, plant.getMaximumAge() - 2, plant.getMaximumAge()));
        data.setBlockData(rawX, surfaceY + 1, rawZ, plant);
    }

    private static boolean isFarmed(TerraformWorld tw, int x, int z) {
        // Judged by the field's middle, so that fields keep straight edges
        int midX = Math.floorDiv(x, FIELD_LENGTH) * FIELD_LENGTH + FIELD_LENGTH / 2;
        int midZ = Math.floorDiv(z, FIELD_WIDTH) * FIELD_WIDTH + FIELD_WIDTH / 2;
        return ChinaTerrain.noise(tw, 2203, 0.012f).GetNoise(midX, midZ) > -0.05;
    }

    // Water only goes where it is walled in, so channels never spill down a step
    private static boolean holdsWater(PopulatorDataAbstract data, int x, int y, int z) {
        for (BlockFace face : BlockUtils.directBlockFaces) {
            Material side = data.getType(x + face.getModX(), y, z + face.getModZ());
            if (!side.isSolid() && side != Material.WATER) {
                return false;
            }
        }
        return data.getType(x, y - 1, z).isSolid();
    }

    private static void meadow(Random random, PopulatorDataAbstract data, int x, int y, int z) {
        int roll = random.nextInt(100);
        if (roll < 22) {
            PlantBuilder.GRASS.build(data, x, y + 1, z);
        }
        else if (roll < 24) {
            PlantBuilder.OXEYE_DAISY.build(data, x, y + 1, z);
        }
        else if (roll < 25) {
            PlantBuilder.POPPY.build(data, x, y + 1, z);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        int startX = data.getChunkX() * 16;
        int startZ = data.getChunkZ() * 16;
        for (int x = startX; x < startX + 16; x++) {
            if (Math.floorMod(x, FIELD_LENGTH) != 1) {
                continue;
            }
            for (int z = startZ; z < startZ + 16; z++) {
                if (Math.floorMod(z, 5) != 2 || !isFarmed(tw, x, z)) {
                    continue;
                }
                int y = GenUtils.getHighestGround(data, x, z);
                if (data.getType(x, y, z) == Material.GRASS_BLOCK
                    && ChinaDecor.inBiome(tw, BiomeBank.CHINA_PLAINS, x, y, z))
                {
                    ChinaDecor.poplar(random, data, x, y + 1, z);
                }
            }
        }
        ChinaDecor.herd(tw, random, data, BiomeBank.CHINA_PLAINS, EntityType.PIG, 2, 3, 4);
        ChinaDecor.herd(tw, random, data, BiomeBank.CHINA_PLAINS, EntityType.COW, 2, 3, 4);
        ChinaDecor.herd(tw, random, data, BiomeBank.CHINA_PLAINS, EntityType.CHICKEN, 2, 4, 4);
    }
}

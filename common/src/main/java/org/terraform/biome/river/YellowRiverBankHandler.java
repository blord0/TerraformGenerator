package org.terraform.biome.river;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeHandler;
import org.terraform.utils.BlockUtils;
import org.terraform.tree.FractalTypes;
import org.terraform.data.SimpleLocation;
import org.terraform.data.SimpleBlock;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * Low, mossy land beside a YellowRiverHandler
 */
public class YellowRiverBankHandler extends BiomeHandler {

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.RIVER;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.YELLOW_RIVER;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE),
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE)
        };
    }

    @Override
    public void populateSmallItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK) {
            return;
        }
        if (GenUtils.chance(random, 2, 5)) {
            data.setType(rawX, surfaceY, rawZ, Material.MOSS_BLOCK);
        }

        switch (random.nextInt(10)) {
            case 0, 1 -> PlantBuilder.MOSS_CARPET.build(data, rawX, surfaceY + 1, rawZ);
            case 2, 3 -> PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
            case 4 -> PlantBuilder.TALL_GRASS.build(data, rawX, surfaceY + 1, rawZ);
            default -> {
            }
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        // A few oaks, whose leaves take the yellow foliage colour
        for (SimpleLocation sLoc : GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 14)) {
            int y = GenUtils.getHighestGround(data, sLoc.getX(), sLoc.getZ());
            if (tw.getBiomeBank(sLoc.getX(), sLoc.getZ()) == BiomeBank.YELLOW_RIVER_BANK
                && BlockUtils.isTreeGround(data.getType(sLoc.getX(), y, sLoc.getZ())))
            {
                FractalTypes.Tree.NORMAL_SMALL.build(tw, new SimpleBlock(data, sLoc.getX(), y, sLoc.getZ()));
            }
        }
    }
}

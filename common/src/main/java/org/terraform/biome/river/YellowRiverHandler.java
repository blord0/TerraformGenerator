package org.terraform.biome.river;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * The water of a wide yellow river. Its banks are YellowRiverBankHandler.
 */
public class YellowRiverHandler extends RiverHandler {

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.YELLOW_RIVER;
    }

    @Override
    public void populateSmallItems(@NotNull TerraformWorld world,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (surfaceY >= TerraformGenerator.seaLevel) {
            return;
        }

        // Mossy shallows
        boolean shallow = surfaceY >= TerraformGenerator.seaLevel - 4;
        if (shallow && GenUtils.chance(random, 1, 2)) {
            data.setType(rawX, surfaceY, rawZ, Material.MOSS_BLOCK);
            if (GenUtils.chance(random, 1, 8)) {
                generateSeagrass(rawX, surfaceY + 1, rawZ, data);
            }
        }
        else {
            super.populateSmallItems(world, random, rawX, surfaceY, rawZ, data);
        }
    }
}

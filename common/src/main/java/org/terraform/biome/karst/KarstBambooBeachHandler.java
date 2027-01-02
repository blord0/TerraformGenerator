package org.terraform.biome.karst;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.beach.CherryGroveBeachHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;

public class KarstBambooBeachHandler extends CherryGroveBeachHandler {

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.KARST_BAMBOO_VALLEY;
    }
}

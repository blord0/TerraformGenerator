package org.terraform.biome.river;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.custombiomes.CustomBiomeType;

/**
 * Water in the Woke Grove, which takes the grove's colours
 */
public class WokeGroveRiverHandler extends RiverHandler {

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.WOKE_GROVE;
    }
}

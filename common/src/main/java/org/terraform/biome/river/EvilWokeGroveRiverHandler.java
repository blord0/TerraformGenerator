package org.terraform.biome.river;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.custombiomes.CustomBiomeType;

/**
 * Water in the Evil Woke Grove, carrying the grove's darkened colours.
 */
public class EvilWokeGroveRiverHandler extends RiverHandler {

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.EVIL_WOKE_GROVE;
    }
}

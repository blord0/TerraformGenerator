package org.terraform.biome.ocean;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;

/**
 * A mushroom island that swaps in for a normal one (biome.blueshroomisland.chance).
 * Same shape and placement, but the land is Blueshroom Beach: blue grass and
 * glowing warped mushrooms.
 */
public class BlueshroomIslandHandler extends MushroomIslandHandler {

    public static boolean isBlueshroomBiome(@Nullable BiomeBank bank) {
        return bank == BiomeBank.BLUESHROOM_ISLANDS || bank == BiomeBank.BLUESHROOM_BEACH;
    }

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.BLUESHROOM_ISLANDS;
    }

    @Override
    protected boolean isOwnColumn(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data, int x, int z) {
        return isBlueshroomBiome(tw.getBiomeBank(x, z));
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.BLUESHROOM_FIELDS;
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.BLUESHROOM_BEACH;
    }
}

package org.terraform.biome.flat;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * Arched cliffs with rainbow strata and the Woke Grove's trees and flowers
 */
public class WokeArchedCliffsHandler extends ArchedCliffsHandler {

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.WOKE_ARCHED_CLIFFS;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.WOKE_GROVE;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.WOKE_GROVE_RIVER;
    }

    @Override
    protected void populateSurfaceItems(TerraformWorld world,
                                        @NotNull Random random,
                                        int rawX,
                                        int surfaceY,
                                        int rawZ,
                                        @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) == Material.GRASS_BLOCK && GenUtils.chance(random, 3, 10)) {
            WokeGroveHandler.buildStripeFlower(random, data, rawX, surfaceY, rawZ);
        }
    }

    // Two blocks per colour, red on top
    @Override
    protected @NotNull Material getArchMaterial(int y) {
        return WokeGroveHandler.ARCH[Math.floorMod(-Math.floorDiv(y, 2), WokeGroveHandler.ARCH.length)];
    }

    @Override
    protected void populateTree(@NotNull TerraformWorld tw,
                                @NotNull Random random,
                                @NotNull PopulatorDataAbstract data,
                                int x,
                                int y,
                                int z)
    {
        // Thin out the trees
        if (random.nextInt(100) < 65) {
            return;
        }
        WokeGroveHandler.buildTree(random, new SimpleBlock(data, x, y + 1, z));
    }
}

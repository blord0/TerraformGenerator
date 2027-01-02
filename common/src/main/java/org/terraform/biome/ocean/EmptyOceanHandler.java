package org.terraform.biome.ocean;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeType;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * A very deep ocean with nothing in it
 */
public class EmptyOceanHandler extends AbstractOceanHandler {

    public EmptyOceanHandler() {
        super(BiomeType.DEEP_OCEANIC);
    }

    @Override
    public boolean isOcean() {
        return true;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.DEEP_OCEAN;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.EMPTY_OCEAN;
    }

    // Around y=8, some 20 blocks under a normal deep ocean. Never negative.
    @Override
    public double calculateHeight(TerraformWorld tw, int x, int z) {
        return Math.max(4, HeightMap.CORE.getHeight(tw, x, z) - 63);
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRAVEL,
                Material.GRAVEL,
                GenUtils.randChoice(rand, Material.STONE, Material.GRAVEL, Material.STONE),
                Material.STONE,
                Material.STONE
        };
    }

    @Override
    public void populateSmallItems(@NotNull TerraformWorld world,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        // Bare floor
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        // Nothing here either
    }
}

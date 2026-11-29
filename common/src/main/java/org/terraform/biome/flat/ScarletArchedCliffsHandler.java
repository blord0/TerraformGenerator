package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.FractalTreeBuilder;
import org.terraform.tree.FractalTypes;
import org.terraform.utils.GenUtils;
import org.terraform.utils.version.V_1_21_5;
import org.terraform.utils.version.Version;

import java.util.Random;

/**
 * Autumn-red arches. The red comes from the Scarlet Forest custom biome
 * tinting the leaves, including the ones hanging off the overhangs.
 */
public class ScarletArchedCliffsHandler extends ArchedCliffsHandler {

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.SCARLET_ARCHED_CLIFFS;
    }

    /**
     * Only shows when custom biomes are off. No other handler checks for this
     * biome, so its features can't spill onto these arches.
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.OLD_GROWTH_BIRCH_FOREST;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.SCARLET_FOREST;
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.SCARLET_FOREST_BEACH;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.SCARLET_FOREST_RIVER;
    }

    @Override
    protected void populateSurfaceItems(TerraformWorld world,
                                        @NotNull Random random,
                                        int rawX,
                                        int surfaceY,
                                        int rawZ,
                                        @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK
            || data.getType(rawX, surfaceY + 1, rawZ) != Material.AIR
            || !GenUtils.chance(random, 1, 8))
        {
            return;
        }
        int roll = random.nextInt(10);
        if (roll < 4) {
            // Fallen leaves, on versions that have them
            if (Version.VERSION.isAtLeast(Version.v1_21_5) && TConfig.arePlantsEnabled()) {
                data.setType(rawX, surfaceY + 1, rawZ, V_1_21_5.LEAF_LITTER);
            }
            else {
                PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
            }
        }
        else if (roll < 7) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 9) {
            PlantBuilder.POPPY.build(data, rawX, surfaceY + 1, rawZ);
        }
        else {
            PlantBuilder.ROSE_BUSH.build(data, rawX, surfaceY + 1, rawZ);
        }
    }

    @Override
    protected void populateTree(@NotNull TerraformWorld tw,
                                @NotNull Random random,
                                @NotNull PopulatorDataAbstract data,
                                int x,
                                int y,
                                int z)
    {
        FractalTypes.Tree tree = GenUtils.chance(random, 1, 6)
                                 ? FractalTypes.Tree.SCARLET_BIG
                                 : FractalTypes.Tree.SCARLET_SMALL;
        new FractalTreeBuilder(tree).build(tw, data, x, y, z);
    }
}

package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.data.Snowable;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.FractalTypes;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * Snow-capped arches with small snowy spruce on top and icicles hanging off
 * the overhangs. The ground under the arches stays sheltered from the snow.
 */
public class SnowyArchedCliffsHandler extends ArchedCliffsHandler {

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.SNOWY_ARCHED_CLIFFS;
    }

    /**
     * No other handler checks for this biome, so its features can't spill
     * onto these arches
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.GROVE;
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.ICY_BEACH;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.FROZEN_RIVER;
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
            || data.getType(rawX, surfaceY + 1, rawZ) != Material.AIR)
        {
            return;
        }
        if (GenUtils.chance(random, 1, 25)) {
            PlantBuilder.FERN.build(data, rawX, surfaceY + 1, rawZ);
            return;
        }
        // Snow over the tops of the arches and the open ground, with the grass
        // under it showing as snowy
        data.setType(rawX, surfaceY + 1, rawZ, Material.SNOW);
        if (data.getBlockData(rawX, surfaceY, rawZ) instanceof Snowable snowable) {
            snowable.setSnowy(true);
            data.setBlockData(rawX, surfaceY, rawZ, snowable);
        }
    }

    // Icicles hanging off the overhangs
    @Override
    protected @NotNull Material getUndersideLeaves() {
        return Material.ICE;
    }

    // Ferns instead of big mushrooms under the arches
    @Override
    protected void populateUndersideFeature(@NotNull TerraformWorld tw,
                                            @NotNull Random random,
                                            @NotNull PopulatorDataAbstract data,
                                            @NotNull SimpleBlock floor)
    {
        if (GenUtils.chance(random, 1, 3)) {
            PlantBuilder.FERN.build(floor.getUp());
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
        FractalTypes.Tree.TAIGA_SMALL.build(tw,
                new SimpleBlock(data, x, y, z),
                (builder) -> builder.getFractalLeaves().setSnowy(true)
        );
    }
}

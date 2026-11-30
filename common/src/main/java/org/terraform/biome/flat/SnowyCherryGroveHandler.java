package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.data.Snowable;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.FractalTypes;
import org.terraform.utils.GenUtils;
import org.terraform.utils.version.V_1_20;
import org.terraform.utils.version.Version;

import java.util.Random;

/**
 * A rare take on the Cherry Grove (biome.snowycherrygrove.chance): the same
 * cherry trees with snow on their leaves, snow over the ground and pink
 * petals poking through it.
 */
public class SnowyCherryGroveHandler extends CherryGroveHandler {

    /**
     * Snowy, so it snows here and the snow stays. No other handler checks for
     * this biome, so its features can't spill into the grove
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.SNOWY_SLOPES;
    }

    // Cherry leaves aren't tinted, so the vanilla snowy colours suit it better
    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.NONE;
    }

    @Override
    protected @NotNull BiomeBank getOwnBank() {
        return BiomeBank.SNOWY_CHERRY_GROVE;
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
    public void populateSmallItems(TerraformWorld world,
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
        // Pink petals through the snow in places, snow everywhere else
        if (TConfig.arePlantsEnabled() && Version.VERSION.isAtLeast(Version.v1_20) && GenUtils.chance(random, 1, 12)) {
            data.setBlockData(rawX, surfaceY + 1, rawZ, V_1_20.getPinkPetalData(GenUtils.randInt(random, 1, 4)));
            return;
        }
        if (GenUtils.chance(random, 1, 40)) {
            PlantBuilder.FERN.build(data, rawX, surfaceY + 1, rawZ);
            return;
        }
        data.setType(rawX, surfaceY + 1, rawZ, Material.SNOW);
        if (data.getBlockData(rawX, surfaceY, rawZ) instanceof Snowable snowable) {
            snowable.setSnowy(true);
            data.setBlockData(rawX, surfaceY, rawZ, snowable);
        }
    }

    @Override
    protected void buildTree(@NotNull TerraformWorld tw,
                             @NotNull PopulatorDataAbstract data,
                             @NotNull FractalTypes.Tree type,
                             int x,
                             int y,
                             int z)
    {
        type.build(tw, new SimpleBlock(data, x, y, z), (builder) -> builder.getFractalLeaves().setSnowy(true));
    }
}

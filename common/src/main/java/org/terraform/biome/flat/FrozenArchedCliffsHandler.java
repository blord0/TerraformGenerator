package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * A rare take on Snowy Arched Cliffs (biome.frozenarchedcliffs.chance):
 * arches made of bands of packed ice, ice and blue ice under a snow crust,
 * with icicles hanging off the overhangs and small ice spikes underneath.
 */
public class FrozenArchedCliffsHandler extends ArchedCliffsHandler {

    private static final Material[] BANDS = {
            Material.PACKED_ICE, Material.PACKED_ICE, Material.BLUE_ICE, Material.PACKED_ICE, Material.ICE
    };

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.FROZEN_ARCHED_CLIFFS;
    }

    /**
     * No other handler checks for this biome, so its features can't spill
     * onto these arches
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.FROZEN_PEAKS;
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
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.SNOW_BLOCK,
                Material.SNOW_BLOCK,
                Material.PACKED_ICE,
                GenUtils.randChoice(rand, Material.PACKED_ICE, Material.BLUE_ICE),
                Material.PACKED_ICE
        };
    }

    @Override
    protected @NotNull Material getArchMaterial(int y) {
        return BANDS[Math.floorMod(Math.floorDiv(y, 3), BANDS.length)];
    }

    @Override
    protected void populateSurfaceItems(TerraformWorld world,
                                        @NotNull Random random,
                                        int rawX,
                                        int surfaceY,
                                        int rawZ,
                                        @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) == Material.SNOW_BLOCK
            && data.getType(rawX, surfaceY + 1, rawZ) == Material.AIR
            && GenUtils.chance(random, 1, 3))
        {
            data.setType(rawX, surfaceY + 1, rawZ, Material.SNOW);
        }
    }

    // Icicles hanging off the overhangs
    @Override
    protected @NotNull Material getUndersideLeaves() {
        return Material.ICE;
    }

    @Override
    protected boolean isUndersideFloor(@NotNull Material material) {
        return material == Material.SNOW_BLOCK || material == Material.PACKED_ICE;
    }

    // Small ice spikes under the arches
    @Override
    protected void populateUndersideFeature(@NotNull TerraformWorld tw,
                                            @NotNull Random random,
                                            @NotNull PopulatorDataAbstract data,
                                            @NotNull SimpleBlock floor)
    {
        int h = GenUtils.randInt(random, 2, 6);
        floor.getUp().LPillar(h, random, Material.PACKED_ICE);
        floor.getUp(h + 1).LPillar(GenUtils.randInt(random, 1, 2), random, Material.BLUE_ICE);
    }

    // Ice spikes on top instead of trees
    @Override
    protected void populateTree(@NotNull TerraformWorld tw,
                                @NotNull Random random,
                                @NotNull PopulatorDataAbstract data,
                                int x,
                                int y,
                                int z)
    {
        if (GenUtils.chance(random, 1, 3)) {
            SimpleBlock base = new SimpleBlock(data, x, y + 1, z);
            int h = GenUtils.randInt(random, 3, 8);
            base.LPillar(h, random, Material.PACKED_ICE);
            base.getUp(h).LPillar(GenUtils.randInt(random, 1, 3), random, Material.BLUE_ICE);
        }
    }
}

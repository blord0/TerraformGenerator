package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * Red sandstone and terracotta arches over red sand, like desert canyon
 * country. No trees or underside plants, just dead bushes and the odd cactus.
 */
public class RedRockArchedCliffsHandler extends ArchedCliffsHandler {

    // Layers the arches are banded in, two blocks per layer, like badlands
    private static final Material[] BANDS = {
            Material.TERRACOTTA,
            Material.ORANGE_TERRACOTTA,
            Material.TERRACOTTA,
            Material.RED_TERRACOTTA,
            Material.YELLOW_TERRACOTTA,
            Material.TERRACOTTA,
            Material.BROWN_TERRACOTTA,
            Material.RED_SANDSTONE
    };

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.RED_ROCK_ARCHED_CLIFFS;
    }

    /**
     * No other handler checks for this biome, so its features can't spill
     * onto these arches
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.WOODED_BADLANDS;
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.BADLANDS_BEACH;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.BADLANDS_RIVER;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.RED_SAND,
                Material.RED_SAND,
                Material.RED_SANDSTONE,
                GenUtils.randChoice(rand, Material.RED_SANDSTONE, Material.TERRACOTTA),
                Material.TERRACOTTA
        };
    }

    @Override
    protected @NotNull Material getArchMaterial(int y) {
        return BANDS[Math.floorMod(Math.floorDiv(y, 2), BANDS.length)];
    }

    @Override
    protected void populateSurfaceItems(TerraformWorld world,
                                        @NotNull Random random,
                                        int rawX,
                                        int surfaceY,
                                        int rawZ,
                                        @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) != Material.RED_SAND
            || data.getType(rawX, surfaceY + 1, rawZ) != Material.AIR)
        {
            return;
        }
        if (GenUtils.chance(random, 1, 40)) {
            PlantBuilder.DEAD_BUSH.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (GenUtils.chance(random, 1, 120) && TConfig.arePlantsEnabled()) {
            // Cacti break if anything is right next to them
            SimpleBlock base = new SimpleBlock(data, rawX, surfaceY + 1, rawZ);
            for (BlockFace face : BlockUtils.directBlockFaces) {
                if (!BlockUtils.isAir(base.getRelative(face).getType())) {
                    return;
                }
            }
            PlantBuilder.CACTUS.build(base, random, 1, 3);
        }
    }

    // Nothing grows under these arches
    @Override
    protected void populateUndersideItems(@NotNull Random random,
                                          int rawX,
                                          int surfaceY,
                                          int rawZ,
                                          @NotNull PopulatorDataAbstract data)
    {
    }

    @Override
    protected boolean isUndersideFloor(@NotNull Material material) {
        return material == Material.RED_SAND;
    }

    @Override
    protected void populateUndersideFeature(@NotNull TerraformWorld tw,
                                            @NotNull Random random,
                                            @NotNull PopulatorDataAbstract data,
                                            @NotNull SimpleBlock floor)
    {
    }

    @Override
    protected void populateTree(@NotNull TerraformWorld tw,
                                @NotNull Random random,
                                @NotNull PopulatorDataAbstract data,
                                int x,
                                int y,
                                int z)
    {
    }
}

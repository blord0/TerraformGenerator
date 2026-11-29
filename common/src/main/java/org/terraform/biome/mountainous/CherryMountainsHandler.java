package org.terraform.biome.mountainous;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeSection;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.FractalTreeBuilder;
import org.terraform.tree.FractalTypes;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.SphereBuilder;
import org.terraform.utils.version.V_1_20;
import org.terraform.utils.version.Version;

import java.util.Random;

/**
 * Gentle cherry-covered hills. Kept as low as Birch Mountains so the slopes
 * stay green enough for cherry trees, and rivers can still cut through.
 */
public class CherryMountainsHandler extends AbstractMountainHandler {

    @Override
    protected double getPeakMultiplier(@NotNull BiomeSection section, @NotNull Random sectionRandom) {
        return GenUtils.randDouble(sectionRandom, 1.1, 1.3);
    }

    @Override
    public boolean isOcean() {
        return false;
    }

    /**
     * Only shows when the custom biome isn't applied. No other handler checks
     * for this biome when placing decorations, so neighbouring biomes' features
     * can't spill onto these hills.
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.SUNFLOWER_PLAINS;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.CHERRY_GROVE;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE),
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE)
        };
    }

    @Override
    public void populateSmallItems(TerraformWorld tw,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        setRock(new SimpleBlock(data, rawX, 0, rawZ).getGround());

        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK
            || data.getType(rawX, surfaceY + 1, rawZ) != Material.AIR)
        {
            return;
        }

        if (GenUtils.chance(random, 2, 10)) {
            if (GenUtils.chance(random, 8, 10)) {
                if (Version.VERSION.isAtLeast(Version.v1_20)
                    && TConfig.arePlantsEnabled()
                    && GenUtils.chance(random, 6, 10))
                {
                    data.setBlockData(rawX, surfaceY + 1, rawZ, V_1_20.getPinkPetalData(GenUtils.randInt(1, 4)));
                }
                else {
                    PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
                }
            }
            else if (GenUtils.chance(random, 7, 10)) {
                PlantBuilder.ALLIUM.build(data, rawX, surfaceY + 1, rawZ);
            }
            else {
                PlantBuilder.PEONY.build(data, rawX, surfaceY + 1, rawZ);
            }
        }
    }

    /**
     * Steep slopes turn to bare rock, like the other forested mountains.
     */
    private void setRock(@NotNull SimpleBlock target) {
        double gradient = HeightMap.getTrueHeightGradient(target.getPopData(), target.getX(), target.getZ(), 3);
        if (gradient > TConfig.c.MISC_TREES_GRADIENT_LIMIT) {
            Material rock = gradient > TConfig.c.MISC_TREES_GRADIENT_LIMIT * 2 ? Material.ANDESITE : Material.STONE;
            while (BlockUtils.isExposedToNonSolid(target)) {
                target.setType(rock);
                target = target.getDown();
            }
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        SimpleLocation[] trees = GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 16);

        for (SimpleLocation sLoc : trees) {
            if (tw.getBiomeBank(sLoc.getX(), sLoc.getZ()) != BiomeBank.CHERRY_MOUNTAINS) {
                continue;
            }
            int treeY = GenUtils.getHighestGround(data, sLoc.getX(), sLoc.getZ());
            sLoc = sLoc.getAtY(treeY);
            if (!BlockUtils.isTreeGround(data.getType(sLoc.getX(), sLoc.getY(), sLoc.getZ()))) {
                continue;
            }

            if (random.nextInt(10) == 0) {
                // Mossy boulder
                new SphereBuilder(random,
                        new SimpleBlock(data, sLoc),
                        Material.COBBLESTONE,
                        Material.STONE,
                        Material.STONE,
                        Material.MOSSY_COBBLESTONE
                ).setRadius(GenUtils.randInt(random, 2, 4)).setRY(GenUtils.randInt(random, 4, 7)).build();
            }
            else {
                new FractalTreeBuilder(random.nextBoolean()
                                       ? FractalTypes.Tree.CHERRY_SMALL
                                       : FractalTypes.Tree.CHERRY_THICK).build(tw,
                        data,
                        sLoc.getX(),
                        sLoc.getY(),
                        sLoc.getZ()
                );
            }
        }
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.CHERRY_GROVE_BEACH;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.CHERRY_GROVE_RIVER;
    }

    /**
     * Like Birch Mountains, rivers deep enough are allowed to carve through.
     */
    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        double coreRawHeight = HeightMap.CORE.getHeight(tw, x, z);
        double height = super.calculateHeight(tw, x, z);

        double riverDepth = HeightMap.getRawRiverDepth(tw, x, z);
        if (coreRawHeight - riverDepth <= TerraformGenerator.seaLevel - 4) {
            double makeup = 0;
            if (coreRawHeight - riverDepth > TerraformGenerator.seaLevel - 10) {
                makeup = (coreRawHeight - riverDepth) - (TerraformGenerator.seaLevel - 10);
            }
            height = coreRawHeight - makeup;
        }
        return height;
    }
}

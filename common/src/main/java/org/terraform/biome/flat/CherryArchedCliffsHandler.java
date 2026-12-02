package org.terraform.biome.flat;

import org.bukkit.Material;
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
import org.terraform.utils.version.V_1_20;
import org.terraform.utils.version.Version;

import java.util.Random;

public class CherryArchedCliffsHandler extends ArchedCliffsHandler {

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.CHERRY_ARCHED_CLIFFS;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.CHERRY_GROVE;
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.CHERRY_GROVE_BEACH;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.CHERRY_GROVE_RIVER;
    }

    @Override
    protected void populateSurfaceItems(TerraformWorld world,
                                       @NotNull Random random,
                                       int rawX,
                                       int surfaceY,
                                       int rawZ,
                                       @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK || !GenUtils.chance(random, 2, 10)) {
            return;
        }

        if (GenUtils.chance(random, 8, 10)) {
            if (Version.VERSION.isAtLeast(Version.v1_20)
                && TConfig.arePlantsEnabled()
                && GenUtils.chance(random, 6, 10))
            {
                data.setBlockData(rawX,
                        surfaceY + 1,
                        rawZ,
                        V_1_20.getPinkPetalData(GenUtils.randInt(random, 1, 4)));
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

    @Override
    protected @NotNull Material getUndersideLeaves() {
        return V_1_20.CHERRY_LEAVES != null ? V_1_20.CHERRY_LEAVES : Material.OAK_LEAVES;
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
        if (random.nextInt(100) < 55) {
            return;
        }
        FractalTypes.Tree tree = random.nextBoolean()
                                  ? FractalTypes.Tree.CHERRY_SMALL
                                  : FractalTypes.Tree.CHERRY_THICK;
        new FractalTreeBuilder(tree).build(tw, data, x, y, z);
    }
}

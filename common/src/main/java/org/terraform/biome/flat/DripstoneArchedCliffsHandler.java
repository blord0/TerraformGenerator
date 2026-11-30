package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * A rare take on Arched Cliffs (biome.dripstonearchedcliffs.chance): arches
 * of dripstone streaked with calcite and tuff, with pointed dripstone hanging
 * from the overhangs and growing up from the ground beneath them.
 */
public class DripstoneArchedCliffsHandler extends ArchedCliffsHandler {

    private static final Material[] BANDS = {
            Material.DRIPSTONE_BLOCK, Material.DRIPSTONE_BLOCK, Material.CALCITE,
            Material.DRIPSTONE_BLOCK, Material.TUFF, Material.DRIPSTONE_BLOCK
    };

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.DRIPSTONE_ARCHED_CLIFFS;
    }

    /**
     * No other handler checks for this biome, so its features can't spill
     * onto these arches
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.STONY_PEAKS;
    }

    @Override
    protected @NotNull Material getArchMaterial(int y) {
        return BANDS[Math.floorMod(Math.floorDiv(y, 2), BANDS.length)];
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.DIRT, Material.DRIPSTONE_BLOCK),
                Material.DRIPSTONE_BLOCK,
                GenUtils.randChoice(rand, Material.DRIPSTONE_BLOCK, Material.CALCITE)
        };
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
            || !BlockUtils.isAir(data.getType(rawX, surfaceY + 1, rawZ)))
        {
            return;
        }
        if (GenUtils.chance(random, 1, 8)) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (GenUtils.chance(random, 1, 40)) {
            // Small stalagmites poking out of the grass
            data.setType(rawX, surfaceY, rawZ, Material.DRIPSTONE_BLOCK);
            BlockUtils.upLPointedDripstone(GenUtils.randInt(random, 1, 3),
                    new SimpleBlock(data, rawX, surfaceY + 1, rawZ));
        }
    }

    // Pointed dripstone hanging off the overhangs
    @Override
    protected void populateUndersideItems(@NotNull Random random,
                                          int rawX,
                                          int surfaceY,
                                          int rawZ,
                                          @NotNull PopulatorDataAbstract data)
    {
        SimpleBlock target = new SimpleBlock(data, rawX, surfaceY, rawZ);
        SimpleBlock underside = target.findAirPocket(30);
        if (underside == null || !GenUtils.chance(random, 1, 4)) {
            return;
        }
        SimpleBlock roof = underside.getUp();
        if (!roof.isSolid()) {
            return;
        }
        roof.setType(Material.DRIPSTONE_BLOCK);
        BlockUtils.downLPointedDripstone(GenUtils.randInt(random, 1, 5), underside);
    }

    // Stalagmites and dripstone mounds under the arches
    @Override
    protected void populateUndersideFeature(@NotNull TerraformWorld tw,
                                            @NotNull Random random,
                                            @NotNull PopulatorDataAbstract data,
                                            @NotNull SimpleBlock floor)
    {
        floor.setType(Material.DRIPSTONE_BLOCK);
        if (random.nextBoolean()) {
            int h = GenUtils.randInt(random, 1, 3);
            floor.getUp().LPillar(h, random, Material.DRIPSTONE_BLOCK);
            BlockUtils.upLPointedDripstone(GenUtils.randInt(random, 2, 5), floor.getUp(h + 1));
        }
        else {
            BlockUtils.upLPointedDripstone(GenUtils.randInt(random, 2, 6), floor.getUp());
        }
    }

    // Calcite boulders on top instead of trees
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
            base.setType(Material.CALCITE);
            base.getUp().LPillar(GenUtils.randInt(random, 0, 2), random, Material.CALCITE);
        }
    }
}

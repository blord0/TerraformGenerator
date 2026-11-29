package org.terraform.biome.flat;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.TreeDB;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * Moss and azalea-covered arches. Azalea trees root down through the arches,
 * and the shaded ground underneath gets moss, with glow berry vines hanging
 * from the overhangs.
 */
public class LushArchedCliffsHandler extends ArchedCliffsHandler {

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.LUSH_ARCHED_CLIFFS;
    }

    /**
     * No other handler checks for this biome, so its features can't spill
     * onto these arches
     */
    @Override
    public @NotNull Biome getBiome() {
        return Biome.SUNFLOWER_PLAINS;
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
            || !GenUtils.chance(random, 3, 10))
        {
            return;
        }
        int roll = random.nextInt(10);
        if (roll < 4) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 7) {
            PlantBuilder.MOSS_CARPET.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 9) {
            PlantBuilder.AZALEA.build(data, rawX, surfaceY + 1, rawZ);
        }
        else {
            PlantBuilder.FLOWERING_AZALEA.build(data, rawX, surfaceY + 1, rawZ);
        }
    }

    @Override
    protected @NotNull Material getUndersideLeaves() {
        return Material.AZALEA_LEAVES;
    }

    /**
     * A patch of moss under the arch, with glow berry vines hanging from the
     * overhang above it
     */
    @Override
    protected void populateUndersideFeature(@NotNull TerraformWorld tw,
                                            @NotNull Random random,
                                            @NotNull PopulatorDataAbstract data,
                                            @NotNull SimpleBlock floor)
    {
        int radius = GenUtils.randInt(random, 2, 4);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                SimpleBlock ground = floor.getRelative(dx, 0, dz);
                if (ground.getType() != Material.GRASS_BLOCK) {
                    continue;
                }
                ground.setType(Material.MOSS_BLOCK);
                if (TConfig.arePlantsEnabled()
                    && BlockUtils.isAir(ground.getUp().getType())
                    && GenUtils.chance(random, 1, 3))
                {
                    ground.getUp().setType(Material.MOSS_CARPET);
                }
            }
        }

        if (!TConfig.arePlantsEnabled()) {
            return;
        }
        // Find the overhang above and hang vines from it
        SimpleBlock ceiling = floor.getUp();
        int height = 0;
        while (BlockUtils.isAir(ceiling.getType()) && height < 40) {
            ceiling = ceiling.getUp();
            height++;
        }
        if (!ceiling.isSolid() || height < 4) {
            return;
        }
        int vines = GenUtils.randInt(random, 2, 5);
        for (int i = 0; i < vines; i++) {
            SimpleBlock top = ceiling.getRelative(GenUtils.randInt(random, -2, 2), -1, GenUtils.randInt(random, -2, 2));
            if (!BlockUtils.isAir(top.getType()) || !top.getUp().isSolid()) {
                continue;
            }
            int length = GenUtils.randInt(random, 1, height - 2);
            for (int j = 0; j < length; j++) {
                SimpleBlock vine = top.getDown(j);
                if (!BlockUtils.isAir(vine.getType()) || !BlockUtils.isAir(vine.getDown().getType())) {
                    break;
                }
                boolean last = j == length - 1;
                vine.setBlockData(Bukkit.createBlockData((last ? "minecraft:cave_vines" : "minecraft:cave_vines_plant")
                                                         + "[berries=" + GenUtils.chance(random, 1, 4) + "]"));
            }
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
        // Short roots: through an arch into the air under it, but never deep
        // into solid ground
        TreeDB.spawnAzalea(random, tw, data, x, y + 1, z, 8);
    }
}

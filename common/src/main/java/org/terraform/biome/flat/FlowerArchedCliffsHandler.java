package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Random;

public class FlowerArchedCliffsHandler extends ArchedCliffsHandler {

    @Override
    public @NotNull Biome getBiome() {
        return Biome.FLOWER_FOREST;
    }

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.FLOWER_ARCHED_CLIFFS;
    }

    @Override
    protected void populateSurfaceItems(TerraformWorld world,
                                        @NotNull Random random,
                                        int rawX,
                                        int surfaceY,
                                        int rawZ,
                                        @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK || !GenUtils.chance(random, 1, 8)) {
            return;
        }

        switch (random.nextInt(12)) {
            case 0 -> PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
            case 1 -> PlantBuilder.BUSH.build(data, rawX, surfaceY + 1, rawZ);
            case 2, 3, 4 -> BlockUtils.pickTallFlower().build(data, rawX, surfaceY + 1, rawZ);
            default -> BlockUtils.pickFlower().build(data, rawX, surfaceY + 1, rawZ);
        }
    }
}

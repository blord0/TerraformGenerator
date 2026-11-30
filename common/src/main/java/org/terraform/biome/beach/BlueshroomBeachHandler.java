package org.terraform.biome.beach;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.biome.ocean.BlueshroomIslandHandler;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.MushroomBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * The land of a Blueshroom Island. Grass (tinted blue by the custom biome)
 * instead of mycelium, giant warped mushrooms with shroomlight spots and
 * warped roots and fungi on the ground.
 */
public class BlueshroomBeachHandler extends MushroomBeachHandler {

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.BLUESHROOM_FIELDS;
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.BLUESHROOM_BEACH;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.STONE, Material.DIRT, Material.DIRT),
                GenUtils.randChoice(rand, Material.STONE, Material.DIRT)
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
        if (surfaceY < TerraformGenerator.seaLevel) {
            return;
        }
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK
            || !BlockUtils.isAir(data.getType(rawX, surfaceY + 1, rawZ)))
        {
            return;
        }

        // Warped plants sit on grass like they do on nylium
        int roll = random.nextInt(100);
        if (roll < 9) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (TConfig.arePlantsEnabled()) {
            if (roll < 16) {
                data.setType(rawX, surfaceY + 1, rawZ, Material.WARPED_ROOTS);
            }
            else if (roll < 19) {
                data.setType(rawX, surfaceY + 1, rawZ, Material.NETHER_SPROUTS);
            }
            else if (roll < 21) {
                data.setType(rawX, surfaceY + 1, rawZ, Material.WARPED_FUNGUS);
            }
        }
    }

    @Override
    protected boolean isOwnColumn(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data, int x, int z) {
        return BlueshroomIslandHandler.isBlueshroomBiome(tw.getBiomeBank(x, z));
    }

    @Override
    protected @NotNull MushroomBuilder giantMushroom(@NotNull Random random) {
        return super.giantMushroom(random).warped();
    }

    @Override
    protected @NotNull MushroomBuilder smallMushroom(@NotNull Random random) {
        return super.smallMushroom(random).warped();
    }

    @Override
    protected @NotNull Material bracketFungus(@NotNull Random random) {
        return Material.WARPED_WART_BLOCK;
    }
}

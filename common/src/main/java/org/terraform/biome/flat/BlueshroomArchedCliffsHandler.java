package org.terraform.biome.flat;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.FractalTypes;
import org.terraform.tree.MushroomBuilder;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.blockdata.MultipleFacingBuilder;

import java.util.Random;

/**
 * A rare take on Arched Cliffs (biome.blueshroomarchedcliffs.chance) in the
 * Blueshroom style: blue grass arches with small warped mushrooms on top, and
 * warped wart, shroomlight and glowing warped mushrooms under the overhangs,
 * so the space under each arch glows at night.
 */
public class BlueshroomArchedCliffsHandler extends ArchedCliffsHandler {

    @Override
    protected @NotNull BiomeBank getBiomeBank() {
        return BiomeBank.BLUESHROOM_ARCHED_CLIFFS;
    }

    // Blue grass and leaves, and mob spawns like mushroom fields
    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.BLUESHROOM_FIELDS;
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
        int roll = random.nextInt(100);
        if (roll < 8) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (TConfig.arePlantsEnabled()) {
            if (roll < 14) {
                data.setType(rawX, surfaceY + 1, rawZ, Material.WARPED_ROOTS);
            }
            else if (roll < 17) {
                data.setType(rawX, surfaceY + 1, rawZ, Material.NETHER_SPROUTS);
            }
            else if (roll < 19) {
                data.setType(rawX, surfaceY + 1, rawZ, Material.WARPED_FUNGUS);
            }
        }
    }

    // Warped wart hangs off the overhangs instead of leaves
    @Override
    protected @NotNull Material getUndersideLeaves() {
        return Material.WARPED_WART_BLOCK;
    }

    // Glowing warped mushrooms under the arches, with shroomlight drips and
    // lichen around them
    @Override
    protected void populateUndersideFeature(@NotNull TerraformWorld tw,
                                            @NotNull Random random,
                                            @NotNull PopulatorDataAbstract data,
                                            @NotNull SimpleBlock floor)
    {
        FractalTypes.Mushroom type = switch (random.nextInt(4)) {
            case 0 -> FractalTypes.Mushroom.MEDIUM_RED_MUSHROOM;
            case 1 -> FractalTypes.Mushroom.MEDIUM_BROWN_FUNNEL_MUSHROOM;
            case 2 -> FractalTypes.Mushroom.SMALL_BROWN_MUSHROOM;
            default -> FractalTypes.Mushroom.SMALL_POINTY_RED_MUSHROOM;
        };
        new MushroomBuilder(type).warped().build(tw, data, floor.getX(), floor.getY() + 1, floor.getZ());

        // A shroomlight drip from the arch above
        SimpleBlock ceil = floor.getUp().findCeiling(40);
        if (ceil != null && GenUtils.chance(random, 1, 2)) {
            int h = GenUtils.randInt(random, 1, 3);
            for (int i = 1; i <= h; i++) {
                SimpleBlock b = ceil.getDown(i);
                if (!b.isAir()) {
                    break;
                }
                b.setType(i == h ? Material.SHROOMLIGHT : Material.WARPED_WART_BLOCK);
            }
        }
        if (TConfig.arePlantsEnabled()) {
            for (BlockFace face : BlockUtils.directBlockFaces) {
                SimpleBlock side = floor.getUp().getRelative(face);
                if (side.isAir() && GenUtils.chance(random, 1, 3)) {
                    new MultipleFacingBuilder(Material.GLOW_LICHEN).setFace(BlockFace.DOWN, true).apply(side);
                }
            }
        }
    }

    // Small warped mushrooms instead of trees on top
    @Override
    protected void populateTree(@NotNull TerraformWorld tw,
                                @NotNull Random random,
                                @NotNull PopulatorDataAbstract data,
                                int x,
                                int y,
                                int z)
    {
        FractalTypes.Mushroom type = random.nextBoolean()
                                     ? FractalTypes.Mushroom.SMALL_BROWN_MUSHROOM
                                     : FractalTypes.Mushroom.SMALL_RED_MUSHROOM;
        new MushroomBuilder(type).warped().build(tw, data, x, y + 1, z);
    }
}

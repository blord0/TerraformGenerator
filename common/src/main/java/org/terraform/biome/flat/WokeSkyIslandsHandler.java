package org.terraform.biome.flat;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.Levelled;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * The Woke Grove with grassy islands floating over it
 */
public class WokeSkyIslandsHandler extends WokeGroveHandler {

    @Override
    protected @NotNull BiomeBank getOwnBank() {
        return BiomeBank.WOKE_SKY_ISLANDS;
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        super.populateLargeItems(tw, random, data);

        // From the middle of the chunk, so an island and its trees never reach
        // past the neighbouring chunks
        int x = data.getChunkX() * 16 + 8;
        int z = data.getChunkZ() * 16 + 8;
        if (GenUtils.chance(random, 1, 5) && tw.getBiomeBank(x, z) == getOwnBank()) {
            int ground = GenUtils.getTransformedHeight(tw, x, z);
            buildIsland(tw, random, new SimpleBlock(data, x, ground + GenUtils.randInt(random, 35, 55), z));
        }
    }

    private void buildIsland(@NotNull TerraformWorld tw, @NotNull Random random, @NotNull SimpleBlock centre) {
        int radius = GenUtils.randInt(random, 7, 11);
        // Uneven edge
        double phase = random.nextDouble() * Math.PI * 2;

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double edge = radius * (0.88 + 0.12 * Math.sin(3 * Math.atan2(z, x) + phase));
                double out = Math.sqrt(x * x + z * z) / edge;
                if (out > 1) {
                    continue;
                }
                int depth = 2 + (int) Math.round((1 - out * out) * radius) + random.nextInt(2);
                for (int down = 0; down < depth; down++) {
                    Material type = down == 0 ? Material.GRASS_BLOCK : down < 3 ? Material.DIRT : Material.STONE;
                    centre.getRelative(x, -down, z).lsetType(type);
                }
                if (GenUtils.chance(random, 3, 10)) {
                    SimpleBlock top = centre.getRelative(x, 0, z);
                    buildStripeFlower(random, top.getPopData(), top.getX(), top.getY(), top.getZ());
                }
            }
        }

        buildWaterfall(tw, centre, radius);

        // A tree in the middle, sometimes with a neighbour on the far side
        // from the water
        buildTree(random, centre.getUp());
        if (random.nextBoolean()) {
            buildTree(random, centre.getRelative(-radius / 2, 1, GenUtils.randInt(random, -2, 2)));
        }
    }

    /**
     * Water spilling off the east side into a pool on the ground
     */
    private void buildWaterfall(@NotNull TerraformWorld tw, @NotNull SimpleBlock centre, int radius) {
        // First column past the edge
        int reach = radius + 1;
        // A channel with a floor and walls, from a spring to the edge
        for (int x = radius / 2; x < reach; x++) {
            centre.getRelative(x, -1, 0).setType(Material.STONE);
            centre.getRelative(x, 0, -1).setType(Material.GRASS_BLOCK);
            centre.getRelative(x, 0, 1).setType(Material.GRASS_BLOCK);
            centre.getRelative(x, 0, 0).setType(Material.WATER);
            centre.getRelative(x, 1, 0).setType(Material.AIR);
        }
        centre.getRelative(radius / 2 - 1, 0, 0).setType(Material.GRASS_BLOCK);

        SimpleBlock lip = centre.getRelative(reach, 0, 0);
        int ground = GenUtils.getTransformedHeight(tw, lip.getX(), lip.getZ());
        Levelled falling = (Levelled) Bukkit.createBlockData(Material.WATER);
        falling.setLevel(8);
        for (int y = lip.getY(); y > ground; y--) {
            new SimpleBlock(lip.getPopData(), lip.getX(), y, lip.getZ()).setBlockData(falling);
        }

        // Landing pool
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (x * x + z * z <= 5) {
                    SimpleBlock pool = new SimpleBlock(lip.getPopData(), lip.getX() + x, ground, lip.getZ() + z);
                    if (GenUtils.getTransformedHeight(tw, pool.getX(), pool.getZ()) == ground) {
                        pool.setType(Material.WATER);
                        pool.getRelative(0, 1, 0).lsetType(Material.AIR);
                    }
                }
            }
        }
    }
}

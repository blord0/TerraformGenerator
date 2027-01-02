package org.terraform.biome.chinaregions;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.type.Bamboo;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.GenUtils;

import java.util.Random;

/**
 * Small trees, boulders and animals shared by the regional Chinese biomes
 */
final class ChinaDecor {

    private ChinaDecor() {
    }

    static boolean inBiome(@NotNull TerraformWorld tw, @NotNull BiomeBank bank, int x, int y, int z) {
        return tw.getBiomeBank(x, y, z) == bank;
    }

    static void leaf(@NotNull PopulatorDataAbstract data, int x, int y, int z, @NotNull Material type) {
        if (!data.getType(x, y, z).isAir()) {
            return;
        }
        Leaves leaves = (Leaves) Bukkit.createBlockData(type);
        leaves.setPersistent(true);
        data.setBlockData(x, y, z, leaves);
    }

    private static void disc(PopulatorDataAbstract data, int x, int y, int z, int radius, Material leaves) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius) {
                    leaf(data, x + dx, y, z + dz, leaves);
                }
            }
        }
    }

    // Tall and narrow, as planted along field paths
    static void poplar(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        int height = GenUtils.randInt(random, 7, 10);
        for (int i = 0; i < height; i++) {
            data.setType(x, y + i, z, Material.BIRCH_LOG);
        }
        for (int i = 2; i <= height; i++) {
            disc(data, x, y + i, z, i < height - 1 ? 1 : 0, Material.OAK_LEAVES);
        }
        leaf(data, x, y + height + 1, z, Material.OAK_LEAVES);
    }

    // A low spreading tree, like the jujubes of the loess country
    static void jujube(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        int height = GenUtils.randInt(random, 2, 4);
        for (int i = 0; i < height; i++) {
            data.setType(x, y + i, z, Material.OAK_LOG);
        }
        disc(data, x, y + height - 1, z, 2, Material.ACACIA_LEAVES);
        disc(data, x, y + height, z, 2, Material.ACACIA_LEAVES);
        disc(data, x, y + height + 1, z, 1, Material.ACACIA_LEAVES);
    }

    static void fir(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        int height = GenUtils.randInt(random, 8, 13);
        for (int i = 0; i < height; i++) {
            data.setType(x, y + i, z, Material.SPRUCE_LOG);
        }
        for (int i = 3; i < height; i++) {
            disc(data, x, y + i, z, (height - i) % 2 == 0 ? 2 : 1, Material.SPRUCE_LEAVES);
        }
        disc(data, x, y + height, z, 1, Material.SPRUCE_LEAVES);
        leaf(data, x, y + height + 1, z, Material.SPRUCE_LEAVES);
    }

    static void bamboo(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        int height = GenUtils.randInt(random, 8, 16);
        for (int i = 0; i < height; i++) {
            if (!data.getType(x, y + i, z).isAir()) {
                return;
            }
            Bamboo stalk = (Bamboo) Bukkit.createBlockData(Material.BAMBOO);
            if (i >= height - 2) {
                stalk.setLeaves(Bamboo.Leaves.LARGE);
            }
            else if (i == height - 3) {
                stalk.setLeaves(Bamboo.Leaves.SMALL);
            }
            data.setBlockData(x, y + i, z, stalk);
        }
    }

    // A rounded rock sitting half in the ground, y being the ground
    static void boulder(@NotNull Random random,
                        @NotNull PopulatorDataAbstract data,
                        int x,
                        int y,
                        int z,
                        @NotNull Material... rocks)
    {
        int r = GenUtils.randInt(random, 1, 2);
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -1; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy * 2 + dz * dz <= r * r + 1) {
                        data.setType(x + dx, y + dy, z + dz, rocks[random.nextInt(rocks.length)]);
                    }
                }
            }
        }
    }

    /**
     * Sometimes puts a few animals of one kind in the chunk, on open ground of
     * this biome
     *
     * @param chance percent of chunks
     */
    static void herd(@NotNull TerraformWorld tw,
                     @NotNull Random random,
                     @NotNull PopulatorDataAbstract data,
                     @NotNull BiomeBank bank,
                     EntityType type,
                     int min,
                     int max,
                     int chance)
    {
        if (type == null || random.nextInt(100) >= chance) {
            return;
        }
        int count = GenUtils.randInt(random, min, max);
        int startX = data.getChunkX() * 16;
        int startZ = data.getChunkZ() * 16;
        for (int tries = 0; tries < 20 && count > 0; tries++) {
            int x = startX + 2 + random.nextInt(12);
            int z = startZ + 2 + random.nextInt(12);
            int y = GenUtils.getHighestGround(data, x, z);
            if (inBiome(tw, bank, x, y, z)
                && data.getType(x, y + 1, z) != Material.WATER
                && !data.getType(x, y + 1, z).isSolid()
                && !data.getType(x, y + 2, z).isSolid())
            {
                data.addEntity(x + 0.5f, y + 1, z + 0.5f, type);
                count--;
            }
        }
    }
}

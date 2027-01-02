package org.terraform.biome.karst;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.type.Bamboo;
import org.bukkit.block.data.type.Leaves;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.utils.GenUtils;
import org.terraform.utils.version.V_1_20;

import java.util.Random;

final class KarstPlants {

    private KarstPlants() {
    }

    static void bamboo(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        int height = GenUtils.randInt(random, 7, 14);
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

    /**
     * A gnarled plum tree: dark crooked boughs with loose clusters of blossom
     */
    static void plum(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        int trunk = GenUtils.randInt(random, 3, 5);
        for (int i = 0; i < trunk; i++) {
            data.setType(x, y + i, z, Material.DARK_OAK_WOOD);
        }
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int skip = random.nextInt(4);
        for (int w = 0; w < 4; w++) {
            if (w == skip) {
                continue;
            }
            int bx = x, by = y + trunk - 1 - random.nextInt(2), bz = z;
            int length = GenUtils.randInt(random, 2, 4);
            for (int i = 0; i < length; i++) {
                bx += ways[w][0];
                bz += ways[w][1];
                if (random.nextBoolean()) {
                    by++;
                }
                data.setType(bx, by, bz, Material.DARK_OAK_WOOD);
            }
            blossom(random, data, bx, by + 1, bz);
        }
        data.setType(x, y + trunk, z, Material.DARK_OAK_WOOD);
        blossom(random, data, x, y + trunk + 1, z);
    }

    private static void blossom(Random random, PopulatorDataAbstract data, int x, int y, int z) {
        Material leaf = V_1_20.CHERRY_LEAVES == null ? Material.OAK_LEAVES : V_1_20.CHERRY_LEAVES;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz + dy * dy * 3 <= 5 && random.nextInt(10) < 7) {
                        leaf(data, x + dx, y + dy, z + dz, leaf);
                    }
                }
            }
        }
    }

    /**
     * A small wind-shaped pine with flat layers, for ledges and summits
     */
    static void pine(@NotNull Random random, @NotNull PopulatorDataAbstract data, int x, int y, int z) {
        int height = GenUtils.randInt(random, 3, 6);
        int lean = random.nextInt(3) - 1;
        int px = x;
        for (int i = 0; i < height; i++) {
            if (i == height / 2) {
                px += lean;
            }
            data.setType(px, y + i, z, Material.SPRUCE_WOOD);
        }
        layer(data, px, y + height, z, 2);
        layer(data, px, y + height + 1, z, 1);
        layer(data, px + (lean == 0 ? 1 : -lean), y + height - 2, z + 1, 1);
    }

    private static void layer(PopulatorDataAbstract data, int x, int y, int z, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius + 1) {
                    leaf(data, x + dx, y, z + dz, Material.SPRUCE_LEAVES);
                }
            }
        }
    }

    static void leaf(@NotNull PopulatorDataAbstract data, int x, int y, int z, @NotNull Material type) {
        if (!data.getType(x, y, z).isAir()) {
            return;
        }
        Leaves leaves = (Leaves) Bukkit.createBlockData(type);
        leaves.setPersistent(true);
        data.setBlockData(x, y, z, leaves);
    }
}

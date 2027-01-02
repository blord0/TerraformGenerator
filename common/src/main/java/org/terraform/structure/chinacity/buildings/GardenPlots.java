package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

/**
 * An imperial garden: a walled ground with a lotus lake crossed by a zigzag
 * bridge, pavilions, rockeries, cherries and willows. Where the mandate is lost
 * the lake is dry and everything has run wild.
 */
public final class GardenPlots {
    private GardenPlots() {
    }

    public static void build(@NotNull PopulatorDataAbstract data, @NotNull Random rand, int minX, int minZ,
                             int sizeX, int sizeZ, int groundY, @NotNull BlockFace front, boolean withered)
    {
        RichFrame fr = new RichFrame(data, minX, minZ, sizeX, sizeZ, groundY, front, false);
        int w = fr.width;
        int d = fr.depth;
        int midU = (w - 1) / 2;
        int midV = (d - 1) / 2;

        boolean[][] lake = new boolean[w][d];
        double phase = rand.nextDouble() * 7;
        for (int u = 5; u < w - 5; u++) {
            for (int v = 5; v < d - 5; v++) {
                double a = (u - midU) / (w / 2.0 - 6);
                double b = (v - midV) / (d / 2.0 - 6);
                double angle = Math.atan2(b, a);
                double edge = 0.85 + 0.1 * Math.sin(3 * angle + phase) + 0.07 * Math.sin(5 * angle - phase);
                lake[u][v] = Math.hypot(a, b) < edge;
            }
        }

        ground(fr, rand, lake, withered);
        enclosure(fr, rand, withered);
        zigzag(fr, lake, midU, midV, withered);

        // Pavilions in two opposite corners, and a third on the shore in the larger gardens
        RichWorks.pavilion(fr, 7, d - 8, 0, RichWorks.Tiles.GREEN);
        RichWorks.pavilion(fr, w - 8, 7, 0, rand.nextBoolean() ? RichWorks.Tiles.GOLDEN : RichWorks.Tiles.GREY);
        if (w >= 56) {
            RichWorks.pavilion(fr, w - 9, d - 9, 0, RichWorks.Tiles.GOLDEN);
        }

        rockery(fr, rand, lake, 8, 8);
        for (int i = 0; i < 2 + w * d / 900; i++) {
            rockery(fr, rand, lake, 4 + rand.nextInt(w - 8), 4 + rand.nextInt(d - 8));
        }

        // Trees round the edge of the lake
        int step = 9;
        for (int u = 5; u < w - 5; u += step) {
            for (int v = 5; v < d - 5; v += step) {
                int tu = u + rand.nextInt(3) - 1;
                int tv = v + rand.nextInt(3) - 1;
                if (dryRound(lake, tu, tv) && fr.empty(tu, 1, tv) && !nearPavilion(w, d, tu, tv)
                    && Math.abs(tu - midU) > 3 && Math.abs(tv - midV) > 3)
                {
                    if (withered) {
                        deadTree(fr, rand, tu, tv);
                    }
                    else if (rand.nextBoolean()) {
                        willow(fr, rand, tu, tv);
                    }
                    else {
                        cherry(fr, rand, tu, tv);
                    }
                }
            }
        }
        fr.finish();
    }

    private static boolean nearPavilion(int w, int d, int u, int v) {
        return near(u, v, 7, d - 8) || near(u, v, w - 8, 7) || w >= 56 && near(u, v, w - 9, d - 9);
    }

    private static boolean near(int u, int v, int a, int b) {
        return Math.max(Math.abs(u - a), Math.abs(v - b)) <= 5;
    }

    private static boolean dryRound(boolean[][] lake, int u, int v) {
        for (int a = u - 1; a <= u + 1; a++) {
            for (int b = v - 1; b <= v + 1; b++) {
                if (a < 0 || b < 0 || a >= lake.length || b >= lake[0].length || lake[a][b]) {
                    return false;
                }
            }
        }
        return true;
    }

    // Every bit of water has stone or more water on all four sides, and clay beneath
    private static void ground(RichFrame fr, Random rand, boolean[][] lake, boolean withered) {
        for (int u = 0; u < fr.width; u++) {
            for (int v = 0; v < fr.depth; v++) {
                fr.fill(u, u, 1, 6, v, v, Material.AIR);
                fr.set(u, -2, v, Material.CLAY);
                if (lake[u][v]) {
                    if (withered) {
                        fr.set(u, -1, v, rand.nextInt(3) == 0 ? Material.PACKED_MUD : Material.COARSE_DIRT);
                        fr.set(u, 0, v, Material.AIR);
                        if (rand.nextInt(9) == 0) {
                            fr.set(u, 0, v, Material.DEAD_BUSH);
                        }
                    }
                    else {
                        fr.set(u, -1, v, Material.WATER);
                        fr.set(u, 0, v, Material.WATER);
                        if (rand.nextInt(7) == 0) {
                            fr.set(u, 1, v, Material.LILY_PAD);
                        }
                    }
                    continue;
                }
                boolean shore = u > 0 && lake[u - 1][v] || u < fr.width - 1 && lake[u + 1][v]
                                || v > 0 && lake[u][v - 1] || v < fr.depth - 1 && lake[u][v + 1];
                if (shore) {
                    fr.set(u, -1, v, Material.STONE);
                    fr.set(u, 0, v, rand.nextInt(withered ? 2 : 5) == 0 ? Material.MOSSY_STONE_BRICKS
                            : Material.STONE_BRICKS);
                    continue;
                }
                fr.set(u, -1, v, Material.DIRT);
                int edge = Math.min(Math.min(u, fr.width - 1 - u), Math.min(v, fr.depth - 1 - v));
                if (edge == 2 || edge == 3) {
                    // The walk round inside the wall
                    fr.set(u, 0, v, withered && rand.nextInt(3) == 0 ? Material.COARSE_DIRT : Material.GRAVEL);
                    fr.set(u, -1, v, Material.STONE);
                    continue;
                }
                fr.set(u, 0, v, withered && rand.nextInt(4) == 0 ? Material.COARSE_DIRT : Material.GRASS_BLOCK);
                if (withered && rand.nextInt(4) == 0) {
                    fr.set(u, 0, v, Material.GRASS_BLOCK);
                    fr.set(u, 1, v, rand.nextBoolean() ? Material.FERN : Material.GRASS);
                }
                int roll = rand.nextInt(30);
                if (roll < 3 && fr.empty(u, 1, v)) {
                    if (withered) {
                        fr.set(u, 0, v, Material.COARSE_DIRT);
                        fr.set(u, 1, v, Material.DEAD_BUSH);
                    }
                    else if (roll == 0) {
                        fr.data(u, 1, v, "minecraft:pink_petals[flower_amount=4]");
                    }
                    else {
                        fr.set(u, 1, v, roll == 1 ? Material.ALLIUM : Material.FLOWERING_AZALEA);
                    }
                }
            }
        }
    }

    // A white wall with a tiled cap, opened by a round gate on every side
    private static void enclosure(RichFrame fr, Random rand, boolean withered) {
        int w = fr.width;
        int d = fr.depth;
        for (int u = 0; u < w; u++) {
            for (int v = 0; v < d; v++) {
                boolean acrossU = v == 0 || v == d - 1;
                if (!acrossU && u != 0 && u != w - 1) {
                    continue;
                }
                int off = Math.abs(acrossU ? u - (w - 1) / 2 : v - (d - 1) / 2);
                boolean broken = withered && off > 4 && rand.nextInt(9) == 0;
                int height = broken ? 1 + rand.nextInt(2) : 4;
                fr.set(u, 1, v, Material.STONE_BRICKS);
                for (int h = 2; h <= height; h++) {
                    boolean window = off % 6 == 5 && h == 2;
                    if (window) {
                        fr.fence(u, h, v, RichWorks.LATTICE);
                    }
                    else {
                        fr.set(u, h, v, withered && rand.nextInt(6) == 0 ? Material.MOSSY_COBBLESTONE
                                : Material.CALCITE);
                    }
                }
                if (!broken) {
                    fr.slab(u, 5, v, Material.DARK_PRISMARINE_SLAB, false);
                }
                // The moon gate
                if (off <= 2) {
                    int top = off == 2 ? 3 : 4;
                    fr.fill(u, u, 1, top, v, v, Material.AIR);
                    fr.set(u, 0, v, Material.SMOOTH_QUARTZ);
                    fr.set(u, 5, v, Material.DARK_PRISMARINE);
                    if (off == 2) {
                        fr.slab(u, 1, v, Material.SMOOTH_QUARTZ_SLAB, false);
                    }
                }
            }
        }
    }

    // A bridge from shore to shore that turns every six blocks
    private static void zigzag(RichFrame fr, boolean[][] lake, int midU, int midV, boolean withered) {
        int from = 0;
        while (from < midU && !lake[from][midV] && !lake[from][midV + 3]) {
            from++;
        }
        int to = fr.width - 1;
        while (to > midU && !lake[to][midV] && !lake[to][midV + 3]) {
            to--;
        }
        for (int u = from - 1; u <= to + 1; u++) {
            int leg = Math.floorDiv(u - from + 1, 6);
            int base = midV + (leg % 2 == 0 ? 0 : 3);
            boolean turn = leg > 0 && Math.floorMod(u - from + 1, 6) <= 1;
            int v0 = turn ? midV : base;
            int v1 = turn ? midV + 4 : base + 1;
            for (int v = v0; v <= v1; v++) {
                fr.slab(u, 1, v, Material.STONE_BRICK_SLAB, false);
                // Piers down to the bed
                if (Math.floorMod(u - from, 6) == 3 && lake[u][v]) {
                    fr.fill(u, u, -1, 0, v, v, Material.STONE_BRICKS);
                }
                else if (withered && lake[u][v] && Math.floorMod(u - from, 6) == 0) {
                    fr.set(u, 0, v, Material.STONE_BRICKS);
                }
            }
        }
    }

    // A scholar's rock: a clump of weathered columns, tallest in the middle
    private static void rockery(RichFrame fr, Random rand, boolean[][] lake, int u, int v) {
        if (!dryRound(lake, u, v) || !dryRound(lake, u + 1, v + 1) || nearPavilion(fr.width, fr.depth, u, v)
            || u < 5 || v < 5 || u > fr.width - 6 || v > fr.depth - 6)
        {
            return;
        }
        Material[] stones = {Material.TUFF, Material.ANDESITE, Material.MOSSY_COBBLESTONE, Material.STONE};
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                int height = a == 0 && b == 0 ? 4 + rand.nextInt(3) : rand.nextInt(4 - Math.abs(a) - Math.abs(b));
                for (int h = 1; h <= height; h++) {
                    fr.set(u + a, h, v + b, stones[rand.nextInt(stones.length)]);
                }
                if (a == 0 && b == 0) {
                    fr.fence(u, height + 1, v, Material.MOSSY_COBBLESTONE_WALL);
                }
            }
        }
    }

    private static void leaf(RichFrame fr, int u, int h, int v, String type) {
        if (fr.empty(u, h, v)) {
            fr.data(u, h, v, "minecraft:" + type + "_leaves[persistent=true]");
        }
    }

    // A crown with long strands hanging from its rim
    private static void willow(RichFrame fr, Random rand, int u, int v) {
        fr.fill(u, u, 1, 5, v, v, Material.OAK_LOG);
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                int dist = Math.abs(a) + Math.abs(b);
                if (dist > 4) {
                    continue;
                }
                leaf(fr, u + a, 6, v + b, "oak");
                if (dist <= 2) {
                    leaf(fr, u + a, 7, v + b, "oak");
                }
                if (dist >= 3 && rand.nextInt(3) > 0) {
                    for (int h = 5; h >= 2 + rand.nextInt(3); h--) {
                        leaf(fr, u + a, h, v + b, "oak");
                    }
                }
            }
        }
    }

    private static void cherry(RichFrame fr, Random rand, int u, int v) {
        int height = 4 + rand.nextInt(2);
        fr.fill(u, u, 1, height, v, v, Material.CHERRY_LOG);
        for (int a = -3; a <= 3; a++) {
            for (int b = -3; b <= 3; b++) {
                for (int h = 0; h <= 2; h++) {
                    if (Math.abs(a) + Math.abs(b) + 2 * h <= 4) {
                        leaf(fr, u + a, height + h, v + b, "cherry");
                    }
                }
            }
        }
    }

    private static void deadTree(RichFrame fr, Random rand, int u, int v) {
        int height = 3 + rand.nextInt(3);
        fr.fill(u, u, 1, height, v, v, Material.STRIPPED_OAK_LOG);
        fr.fence(u, height + 1, v, Material.OAK_FENCE);
        fr.fence(u - 1, height, v, Material.OAK_FENCE);
        fr.fence(u, height - 1, v + 1, Material.OAK_FENCE);
        // Brambles about the roots
        if (rand.nextBoolean()) {
            leaf(fr, u + 1, 1, v, "azalea");
            leaf(fr, u, 1, v - 1, "azalea");
        }
    }
}

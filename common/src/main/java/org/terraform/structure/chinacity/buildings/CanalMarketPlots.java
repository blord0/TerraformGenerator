package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

/**
 * A canal market: shops along the front and back, two canals with boats and
 * floating stalls crossed by arched bridges, and a lantern street between them
 */
public final class CanalMarketPlots {
    // Width of a canal, and how far it keeps from the ends of the plot
    private static final int WIDE = 5, END = 3;

    private CanalMarketPlots() {
    }

    public static void build(@NotNull PopulatorDataAbstract data, @NotNull Random rand, int minX, int minZ,
                             int sizeX, int sizeZ, int groundY, @NotNull BlockFace front)
    {
        RichFrame fr = new RichFrame(data, minX, minZ, sizeX, sizeZ, groundY, front, false);
        int w = fr.width;
        int d = fr.depth;
        for (int u = 0; u < w; u++) {
            for (int v = 0; v < d; v++) {
                fr.fill(u, u, 1, 8, v, v, Material.AIR);
                fr.set(u, -1, v, Material.STONE);
                fr.set(u, -2, v, Material.STONE);
                fr.set(u, 0, v, rand.nextInt(6) == 0 ? Material.CRACKED_STONE_BRICKS : Material.STONE_BRICKS);
            }
        }

        // Shops are seven deep, then a quay, then the canal
        int near = 8;
        int far = d - 9 - WIDE;
        // Three bridges in the wider markets, two otherwise
        int[] bridges = w >= 44 ? new int[] {7, w / 2 - 1, w - 10} : new int[] {8, w - 11};
        for (int v : new int[] {near, far}) {
            canal(fr, v);
            traffic(fr, rand, v, bridges);
            for (int u : bridges) {
                RichWorks.bridge(fr, u, u + 2, v, v + WIDE - 1);
            }
        }

        // Shops facing the water
        for (int u = 2; u + 7 <= w - 2; u += 10) {
            shop(fr, rand, u, 1, 6, true);
            shop(fr, rand, u, d - 7, d - 2, false);
        }

        lanternStreet(fr, rand, near + WIDE + 2, far - 3, bridges);
        fr.finish();
    }

    private static void canal(RichFrame fr, int v0) {
        for (int u = END; u < fr.width - END; u++) {
            for (int v = v0; v < v0 + WIDE; v++) {
                fr.set(u, -2, v, u % 7 == 3 && v == v0 + 2 ? Material.SEA_LANTERN : Material.STONE_BRICKS);
                fr.fill(u, u, -1, 0, v, v, Material.WATER);
            }
            // A kerb of darker stone
            fr.set(u, 0, v0 - 1, Material.POLISHED_ANDESITE);
            fr.set(u, 0, v0 + WIDE, Material.POLISHED_ANDESITE);
        }
    }

    // Boats and floating stalls, in the stretches between the bridges
    private static void traffic(RichFrame fr, Random rand, int v0, int[] bridges) {
        int u = END + 1;
        while (u + 5 < fr.width - END) {
            boolean clear = true;
            for (int b : bridges) {
                clear &= u + 5 < b || u > b + 2;
            }
            if (!clear) {
                u++;
                continue;
            }
            if (rand.nextBoolean()) {
                boat(fr, rand, u, v0 + 1 + rand.nextInt(2));
                u += 8;
            }
            else {
                floatingStall(fr, rand, u + 1, v0 + 1);
                u += 7;
            }
        }
    }

    // Two wide and five long, with an awning over the middle of some
    private static void boat(RichFrame fr, Random rand, int u, int v) {
        for (int b = v; b <= v + 1; b++) {
            fr.stair(u, 0, b, Material.SPRUCE_STAIRS, RichFrame.LEFT);
            fr.fill(u + 1, u + 3, 0, 0, b, b, Material.SPRUCE_PLANKS);
            fr.stair(u + 4, 0, b, Material.SPRUCE_STAIRS, RichFrame.RIGHT);
        }
        if (rand.nextBoolean()) {
            for (int b = v; b <= v + 1; b++) {
                fr.fence(u + 1, 1, b, Material.BAMBOO_FENCE);
                fr.fence(u + 3, 1, b, Material.BAMBOO_FENCE);
                for (int a = u + 1; a <= u + 3; a++) {
                    fr.slab(a, 2, b, Material.BAMBOO_MOSAIC_SLAB, false);
                }
            }
        }
        else {
            fr.set(u + 2, 1, v, Material.BARREL);
            fr.set(u + 3, 1, v + 1, rand.nextBoolean() ? Material.MELON : Material.HAY_BLOCK);
        }
        fr.fence(u + 4, 1, v, Material.SPRUCE_FENCE);
        fr.lantern(u + 4, 2, v, false);
    }

    private static void floatingStall(RichFrame fr, Random rand, int u, int v) {
        fr.fill(u, u + 3, 0, 0, v, v + 2, Material.BAMBOO_PLANKS);
        for (int a : new int[] {u, u + 3}) {
            for (int b : new int[] {v, v + 2}) {
                fr.fence(a, 1, b, Material.BAMBOO_FENCE);
                fr.fence(a, 2, b, Material.BAMBOO_FENCE);
            }
        }
        Material[] cloth = {Material.RED_WOOL, Material.ORANGE_WOOL, Material.LIGHT_BLUE_WOOL, Material.GREEN_WOOL};
        Material awning = cloth[rand.nextInt(cloth.length)];
        for (int a = u; a <= u + 3; a++) {
            for (int b = v; b <= v + 2; b++) {
                fr.set(a, 3, b, (a - u) % 2 == 0 ? awning : Material.WHITE_WOOL);
            }
        }
        Material[] wares = {Material.BARREL, Material.PUMPKIN, Material.MELON, Material.COMPOSTER,
                Material.DRIED_KELP_BLOCK};
        fr.set(u + 1, 1, v + 1, wares[rand.nextInt(wares.length)]);
        fr.set(u + 2, 1, v + 1, wares[rand.nextInt(wares.length)]);
    }

    // Seven by six, open through its door to the quay
    private static void shop(RichFrame fr, Random rand, int u, int v0, int v1, boolean facesBack) {
        RichWorks.walls(fr, u, u + 6, v0, v1, 1, 4);
        int door = facesBack ? v1 : v0;
        int out = facesBack ? v1 + 1 : v0 - 1;
        fr.fill(u + 2, u + 4, 1, 2, door, door, Material.AIR);
        RichWorks.Tiles[] tiles = RichWorks.Tiles.values();
        RichWorks.Tiles tile = tiles[rand.nextInt(tiles.length)];
        RichWorks.roof(fr, u - 1, u + 7, v0 - 1, v1 + 1, 5, 99, tile);
        RichWorks.eaves(fr, u, u + 6, v0, v1, 5, 5);
        fr.lantern(u + 1, 4, out, true);
        fr.lantern(u + 5, 4, out, true);
        int back = facesBack ? v0 + 1 : v1 - 1;
        fr.set(u + 1, 1, back, Material.BARREL);
        fr.set(u + 2, 1, back, Material.LOOM);
        fr.set(u + 5, 1, back, rand.nextBoolean() ? Material.SMOKER : Material.CARTOGRAPHY_TABLE);
        fr.set(u + 5, 2, back, Material.FLOWER_POT);
        // The counter, with its lamp
        fr.set(u + 3, 1, back, Material.BARREL);
        fr.lantern(u + 3, 2, back, false);
    }

    // Posts down both sides of the way, strung across with lanterns
    private static void lanternStreet(RichFrame fr, Random rand, int v0, int v1, int[] bridges) {
        if (v1 - v0 < 4) {
            return;
        }
        int mid = (v0 + v1) / 2;
        int from = mid - 3;
        int to = mid + 3;
        from = Math.max(from, v0);
        to = Math.min(to, v1);
        fr.fill(2, fr.width - 3, 0, 0, from, to, Material.POLISHED_ANDESITE);
        for (int u = 3; u < fr.width - 3; u += 5) {
            boolean clear = true;
            for (int b : bridges) {
                clear &= u < b - 1 || u > b + 3;
            }
            if (!clear) {
                continue;
            }
            for (int v : new int[] {from, to}) {
                fr.fill(u, u, 1, 4, v, v, RichWorks.POST);
                fr.set(u, 5, v, Material.DARK_PRISMARINE);
            }
            for (int v = from + 1; v < to; v++) {
                fr.fence(u, 5, v, Material.DARK_OAK_FENCE);
                if ((v - from) % 2 == 0) {
                    fr.lantern(u, 4, v, true);
                }
            }
            // A barrow of goods beside some of the posts
            if (v1 - v0 >= 9 && rand.nextInt(3) == 0 && u + 2 < fr.width - 3) {
                int v = rand.nextBoolean() ? from - 1 : to + 1;
                if (v >= v0 && v <= v1) {
                    fr.set(u + 1, 1, v, Material.BARREL);
                    fr.slab(u + 2, 1, v, Material.DARK_OAK_SLAB, true);
                }
            }
        }
    }
}

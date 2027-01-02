package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

/**
 * A garrison: a stockade with watchtowers at its corners, barracks across the
 * back, a drill yard and a beacon to raise the alarm from
 */
public final class GarrisonPlots {
    private GarrisonPlots() {
    }

    public static void build(@NotNull PopulatorDataAbstract data, @NotNull Random rand, int minX, int minZ,
                             int sizeX, int sizeZ, int groundY, @NotNull BlockFace front)
    {
        RichFrame fr = new RichFrame(data, minX, minZ, sizeX, sizeZ, groundY, front, false);
        int w = fr.width;
        int d = fr.depth;
        int mid = (w - 1) / 2;
        for (int u = 0; u < w; u++) {
            for (int v = 0; v < d; v++) {
                fr.fill(u, u, 1, 8, v, v, Material.AIR);
                fr.set(u, 0, v, rand.nextInt(3) == 0 ? Material.PACKED_MUD : Material.COARSE_DIRT);
            }
        }
        stockade(fr, rand, mid);
        watchtower(fr, rand, 1, 1);
        watchtower(fr, rand, w - 6, 1);
        watchtower(fr, rand, 1, d - 6);
        watchtower(fr, rand, w - 6, d - 6);

        barracks(fr, rand, 7, mid - 3, d - 10, d - 3);
        barracks(fr, rand, mid + 3, w - 8, d - 10, d - 3);

        beacon(fr, w - 9, d / 2 - 3);
        yard(fr, rand, 7, w - 13, 7, d - 15);
        fr.spawn(mid, 1, 3, EntityType.IRON_GOLEM);
        fr.finish();
    }

    // Sharpened logs, with a gate in the middle of every side
    private static void stockade(RichFrame fr, Random rand, int mid) {
        int w = fr.width;
        int d = fr.depth;
        for (int u = 0; u < w; u++) {
            for (int v = 0; v < d; v++) {
                boolean acrossU = v == 0 || v == d - 1;
                if (!acrossU && u != 0 && u != w - 1) {
                    continue;
                }
                int off = Math.abs(acrossU ? u - mid : v - (d - 1) / 2);
                if (off <= 2) {
                    if (off == 2) {
                        fr.fill(u, u, 1, 5, v, v, Material.STRIPPED_SPRUCE_LOG);
                        fr.lantern(u, 6, v, false);
                    }
                    else {
                        fr.set(u, 5, v, Material.SPRUCE_PLANKS);
                        fr.slab(u, 6, v, Material.DARK_OAK_SLAB, false);
                    }
                    continue;
                }
                fr.fill(u, u, 1, 3, v, v, Material.SPRUCE_LOG);
                if ((u + v) % 2 == 0 || rand.nextInt(5) == 0) {
                    fr.fence(u, 4, v, Material.SPRUCE_FENCE);
                }
            }
        }
    }

    // Four legs, a ladder up one of them and a roofed lookout
    private static void watchtower(RichFrame fr, Random rand, int u, int v) {
        for (int a : new int[] {u, u + 4}) {
            for (int b : new int[] {v, v + 4}) {
                fr.fill(a, a, 1, 11, b, b, Material.SPRUCE_LOG);
            }
        }
        fr.fill(u, u + 4, 8, 8, v, v + 4, Material.SPRUCE_PLANKS);
        for (int a = u; a <= u + 4; a++) {
            for (int b = v; b <= v + 4; b++) {
                if (a == u || a == u + 4 || b == v || b == v + 4) {
                    fr.fence(a, 9, b, Material.SPRUCE_FENCE);
                }
            }
        }
        for (int a : new int[] {u, u + 4}) {
            for (int b : new int[] {v, v + 4}) {
                fr.fill(a, a, 9, 11, b, b, Material.SPRUCE_LOG);
            }
        }
        RichWorks.roof(fr, u - 1, u + 5, v - 1, v + 5, 12, 99, RichWorks.Tiles.GREY);
        fr.lantern(u + 2, 11, v + 2, true);
        fr.set(u + 2, 12, v + 2, Material.SPRUCE_PLANKS);
        // Up a mast on the inner side, through a hatch in the floor
        int face = v < fr.depth / 2 ? v + 2 : v + 1;
        int mast = v < fr.depth / 2 ? v + 1 : v + 2;
        fr.fill(u + 2, u + 2, 1, 7, mast, mast, Material.SPRUCE_LOG);
        for (int h = 1; h <= 8; h++) {
            fr.facing(u + 2, h, face, Material.LADDER, v < fr.depth / 2 ? RichFrame.BACK : RichFrame.FRONT);
        }
        fr.set(u + 2, 8, mast, Material.SPRUCE_PLANKS);
        if (rand.nextBoolean()) {
            fr.set(u + 1, 9, v + 1, Material.BARREL);
        }
    }

    // A long low house of brick and tile, with its bunks along the back wall
    private static void barracks(RichFrame fr, Random rand, int u0, int u1, int v0, int v1) {
        if (u1 - u0 < 6) {
            return;
        }
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                fr.set(u, 0, v, Material.SPRUCE_PLANKS);
                boolean end = u == u0 || u == u1;
                boolean side = v == v0 || v == v1;
                if (!end && !side) {
                    continue;
                }
                boolean post = end && side || side && (u - u0) % 4 == 0;
                for (int h = 1; h <= 4; h++) {
                    if (post || h == 4) {
                        fr.set(u, h, v, Material.STRIPPED_DARK_OAK_LOG);
                    }
                    else if (h == 2 && side && (u - u0) % 4 == 2) {
                        fr.fence(u, h, v, Material.DARK_OAK_FENCE);
                    }
                    else {
                        fr.set(u, h, v, h == 1 ? Material.COBBLESTONE : Material.MUD_BRICKS);
                    }
                }
            }
        }
        int door = (u0 + u1) / 2;
        fr.fill(door, door, 1, 2, v0, v0, Material.AIR);
        fr.door(door, 1, v0, Material.SPRUCE_DOOR, RichFrame.BACK);
        RichWorks.roof(fr, u0 - 1, u1 + 1, v0 - 1, v1 + 1, 5, 99, RichWorks.Tiles.GREY);
        RichWorks.eaves(fr, u0, u1, v0, v1, 5, 5);
        fr.lantern(door - 2, 4, v0 - 1, true);
        fr.lantern(door + 2, 4, v0 - 1, true);
        for (int u = u0 + 1; u <= u1 - 1; u += 2) {
            fr.bed(u, 1, v1 - 1, rand.nextBoolean() ? Material.RED_BED : Material.GRAY_BED, RichFrame.FRONT);
            if (u + 1 <= u1 - 1) {
                fr.set(u + 1, 1, v1 - 1, Material.BARREL);
            }
        }
        fr.chest(u0 + 1, 1, v0 + 1, RichFrame.RIGHT, TerraLootTable.VILLAGE_WEAPONSMITH);
        fr.set(u1 - 1, 1, v0 + 1, Material.SMOKER);
        fr.lantern(door, 1, v0 + 3, false);
    }

    // A tapering tower of brick with a smoking fire on top
    private static void beacon(RichFrame fr, int u, int v) {
        for (int h = 1; h <= 11; h++) {
            int in = h <= 4 ? 0 : 1;
            fr.fill(u + in, u + 5 - in, h, h, v + in, v + 5 - in,
                    h % 4 == 0 ? Material.STONE_BRICKS : Material.MUD_BRICKS);
        }
        fr.fill(u, u + 5, 12, 12, v, v + 5, Material.STONE_BRICKS);
        for (int a = u; a <= u + 5; a++) {
            for (int b = v; b <= v + 5; b++) {
                if ((a == u || a == u + 5 || b == v || b == v + 5) && (a + b) % 2 == 0) {
                    fr.set(a, 13, b, Material.STONE_BRICKS);
                }
            }
        }
        // Hay beneath makes the smoke stand up high
        for (int a = u + 2; a <= u + 3; a++) {
            for (int b = v + 2; b <= v + 3; b++) {
                fr.set(a, 12, b, Material.HAY_BLOCK);
                fr.data(a, 13, b, "minecraft:campfire[signal_fire=true]");
            }
        }
        // Rungs up the yard side
        for (int h = 1; h <= 12; h++) {
            if (h > 4 && h < 12) {
                fr.set(u, h, v + 2, Material.MUD_BRICKS);
            }
            fr.facing(u - 1, h, v + 2, Material.LADDER, RichFrame.LEFT);
        }
    }

    // Rows of straw men, and racks of staves along the side
    private static void yard(RichFrame fr, Random rand, int u0, int u1, int v0, int v1) {
        for (int u = u0 + 2; u <= u1 - 1; u += 5) {
            for (int v = v0 + 2; v <= v1 - 1; v += 5) {
                fr.fence(u, 1, v, Material.OAK_FENCE);
                fr.set(u, 2, v, Material.HAY_BLOCK);
                fr.fence(u - 1, 2, v, Material.OAK_FENCE);
                fr.fence(u + 1, 2, v, Material.OAK_FENCE);
                fr.set(u, 3, v, rand.nextInt(3) == 0 ? Material.TARGET : Material.CARVED_PUMPKIN);
            }
        }
        for (int v = v0; v <= v1; v += 4) {
            fr.fence(2, 1, v, Material.DARK_OAK_FENCE);
            fr.fence(2, 1, v + 1, Material.DARK_OAK_FENCE);
            fr.fence(2, 2, v, Material.DARK_OAK_FENCE);
            if (rand.nextBoolean()) {
                fr.set(2, 1, v + 2, Material.GRINDSTONE);
            }
        }
    }
}

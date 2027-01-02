package org.terraform.structure.japancity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.japancity.buildings.JapanFrame.*;

/**
 * Cramped shanties, weathered ura-nagaya rowhouses, and stacked wooden tenements
 * for the japan_slum district, with patched roofs, clotheslines, crates and alleys.
 */
public final class SlumShack {
    private static final Tiles[] SHACK_ROOFS = {
            THATCH, CEDAR, BARK, SLUM_SLATE
    };

    private static final Material[] WALL_PATCHES = {
            Material.SPRUCE_PLANKS, Material.OAK_PLANKS, Material.DARK_OAK_PLANKS,
            Material.PACKED_MUD, Material.STRIPPED_SPRUCE_WOOD
    };

    private static final Material[] LAUNDRY = {
            Material.WHITE_CARPET, Material.LIGHT_GRAY_CARPET, Material.BROWN_CARPET,
            Material.CYAN_CARPET, Material.RED_CARPET
    };

    private SlumShack() {
    }

    public static void build(@NotNull PopulatorDataAbstract data,
                             @NotNull Random rand,
                             int minX,
                             int minZ,
                             int sizeX,
                             int sizeZ,
                             int groundY,
                             @NotNull BlockFace front)
    {
        JapanFrame fr = new JapanFrame(data, minX, minZ, sizeX, sizeZ, groundY, front);
        // Muddy, worn plot surface
        for (int r = 0; r < fr.width; r++) {
            for (int d = 0; d < fr.depth; d++) {
                int roll = rand.nextInt(5);
                Material soil = roll < 2 ? Material.PACKED_MUD
                        : roll < 4 ? Material.COARSE_DIRT : Material.MUD;
                fr.set(r, 0, d, soil);
                fr.fill(r, r, 1, 14, d, d, Material.AIR);
            }
        }

        if (fr.width < 5 || fr.depth < 5) {
            clutterPile(fr, rand, fr.width / 2, fr.depth / 2);
            fr.finish();
            return;
        }

        int style = rand.nextInt(3);
        if (style == 0 && fr.width >= 9 && fr.depth >= 8) {
            alleyShacks(fr, rand);
        }
        else if (style == 1 && fr.width >= 6 && fr.depth >= 6) {
            stackedTenement(fr, rand);
        }
        else {
            crampedNagaya(fr, rand);
        }

        fr.finish();
    }

    // Cramped wall-to-wall weathered nagaya rowhouse with uneven lean-to or low gable roof
    private static void crampedNagaya(JapanFrame fr, Random rand) {
        int r0 = 0;
        int r1 = fr.width - 1;
        int d0 = 1;
        int d1 = fr.depth - 1;
        boolean upper = fr.depth >= 7 && rand.nextInt(3) == 0;
        int wallTop = upper ? 6 : 3;

        patchedBox(fr, rand, r0, r1, d0, d1, 1, wallTop);
        if (upper) {
            fr.fill(r0 + 1, r1 - 1, 4, 4, d0 + 1, d1 - 1, Material.SPRUCE_PLANKS);
        }

        Tiles tiles = SHACK_ROOFS[rand.nextInt(SHACK_ROOFS.length)];
        if (rand.nextBoolean()) {
            leanToRoof(fr, rand, r0, r1, d0 - 1, d1, wallTop + 1, tiles);
        }
        else {
            fr.gableRoof(r0, r1, d0 - 1, d1, wallTop + 1, tiles, RUSTIC_MUD);
        }

        int units = Math.max(1, fr.width / 4);
        for (int i = 0; i < units; i++) {
            int u0 = r0 + i * (r1 - r0) / units;
            int u1 = r0 + (i + 1) * (r1 - r0) / units;
            int mid = (u0 + u1) / 2;
            if (i > 0) {
                fr.fill(u0, u0, 1, wallTop, d0 + 1, d1 - 1, Material.PACKED_MUD);
            }
            fr.door(mid, 1, d0, rand.nextBoolean() ? Material.SPRUCE_DOOR : Material.OAK_DOOR, BACK);
            if (mid + 1 < u1) {
                fr.joined(mid + 1, 2, d0, Material.SPRUCE_FENCE);
                if (rand.nextBoolean()) {
                    fr.trapdoor(mid + 1, 2, d0 - 1, Material.SPRUCE_TRAPDOOR, RIGHT, true, false);
                }
            }
            if (rand.nextInt(3) == 0) {
                int lr = mid - 1 >= u0 ? mid - 1 : (mid + 1 <= u1 ? mid + 1 : mid);
                if (lr != mid) {
                    fr.lanternBracket(lr, 3, d0 - 1, Material.SPRUCE_FENCE);
                }
            }
            // Cramped interior
            fr.bed(u0 + 1, 1, d1 - 1);
            fr.facing(u1 - 1, 1, d1 - 1, Material.BARREL, BlockFace.UP);
            if (upper) {
                for (int h = 1; h <= 4; h++) {
                    fr.facing(u1 - 1, h, d0 + 1, Material.LADDER, BACK);
                }
                fr.bed(u0 + 1, 5, d1 - 1);
            }
            if (rand.nextInt(4) == 0) {
                fr.villager(mid, 1, d0 + 1);
            }
        }

        // Street-edge crates and barrels
        if (rand.nextBoolean()) {
            fr.facing(0, 1, 0, Material.BARREL, BlockFace.UP);
        }
        if (rand.nextBoolean()) {
            fr.set(fr.width - 1, 1, 0, rand.nextBoolean() ? Material.COMPOSTER : Material.HAY_BLOCK);
        }
    }

    // Two-storey patched tenement with overhanging timber upper floor and drying roof
    private static void stackedTenement(JapanFrame fr, Random rand) {
        int r0 = 0;
        int r1 = fr.width - 1;
        int d0 = 1;
        int d1 = fr.depth - 1;
        int mid = fr.width / 2;

        // Ground floor set 1 block back from the street so the upper storey overhangs
        patchedBox(fr, rand, r0, r1, d0 + 1, d1, 1, 3);
        fr.door(mid, 1, d0 + 1, Material.SPRUCE_DOOR, BACK);
        // Supporting timber struts under the overhang
        fr.fill(r0, r0, 1, 3, d0, d0, Material.SPRUCE_LOG);
        fr.fill(r1, r1, 1, 3, d0, d0, Material.SPRUCE_LOG);

        // Overhanging upper storey
        fr.fill(r0, r1, 4, 4, d0, d1, Material.SPRUCE_PLANKS);
        patchedBox(fr, rand, r0, r1, d0, d1, 5, 7);
        for (int r = r0 + 1; r < r1; r += 2) {
            fr.joined(r, 6, d0, Material.SPRUCE_FENCE);
        }

        // Patchy flat drying roof with crates and a clothesline
        fr.fill(r0, r1, 8, 8, d0, d1, rand.nextBoolean() ? Material.SPRUCE_PLANKS : Material.MUD_BRICKS);
        for (int r = r0; r <= r1; r++) {
            fr.slab(r, 9, d0, Material.SPRUCE_SLAB, false);
            fr.slab(r, 9, d1, Material.SPRUCE_SLAB, false);
        }
        if (r1 - r0 >= 4) {
            clothesline(fr, rand, r0 + 1, r1 - 1, 9, (d0 + d1) / 2);
        }
        fr.facing(r0 + 1, 9, d1 - 1, Material.BARREL, BlockFace.UP);

        // Interior ladder, beds and single lantern
        for (int h = 1; h <= 4; h++) {
            fr.facing(r1 - 1, h, d1 - 1, Material.LADDER, FRONT);
        }
        fr.bed(r0 + 1, 1, d1 - 1);
        fr.bed(r0 + 1, 5, d1 - 1);
        fr.lantern(mid, 3, d0, true);
        fr.facing(r0 + 1, 1, d0, Material.BARREL, BlockFace.UP);
        if (rand.nextInt(3) == 0) {
            fr.villager(mid, 1, d0 + 2);
        }
    }

    // Two mismatched tiny shacks split by a narrow muddy alley with an overhead clothesline
    private static void alleyShacks(JapanFrame fr, Random rand) {
        int split = fr.width / 2;
        int alleyL = split - 1;
        int alleyR = split + 1;

        // Left shack
        if (alleyL >= 3) {
            patchedBox(fr, rand, 0, alleyL - 1, 1, fr.depth - 1, 1, 3);
            leanToRoof(fr, rand, 0, alleyL - 1, 0, fr.depth - 1, 4,
                    SHACK_ROOFS[rand.nextInt(SHACK_ROOFS.length)]);
            fr.door(alleyL - 1, 1, fr.depth / 2, Material.SPRUCE_DOOR, LEFT);
            fr.bed(1, 1, fr.depth - 2);
        }
        // Right shack
        if (fr.width - 1 - alleyR >= 3) {
            patchedBox(fr, rand, alleyR + 1, fr.width - 1, 1, fr.depth - 1, 1, 4);
            leanToRoof(fr, rand, alleyR + 1, fr.width - 1, 0, fr.depth - 1, 5,
                    SHACK_ROOFS[rand.nextInt(SHACK_ROOFS.length)]);
            fr.door(alleyR + 1, 1, fr.depth / 2, Material.OAK_DOOR, RIGHT);
            fr.bed(fr.width - 2, 1, fr.depth - 2);
        }

        // Muddy alley clutter and overhead clothesline strung between the two shacks
        for (int d = 0; d < fr.depth; d++) {
            if (rand.nextInt(3) == 0) {
                fr.set(split, 0, d, Material.MUD);
            }
        }
        clothesline(fr, rand, alleyL, alleyR, 3, 2);
        if (fr.depth >= 8) {
            clothesline(fr, rand, alleyL, alleyR, 3, fr.depth - 3);
        }
        clutterPile(fr, rand, split, fr.depth - 2);
        if (rand.nextBoolean()) {
            fr.lantern(split, 3, 1, true);
            fr.set(split, 4, 1, Material.SPRUCE_FENCE);
        }
        if (rand.nextInt(3) == 0) {
            fr.villager(split, 1, fr.depth / 2);
        }
    }

    // Weathered timber-and-mud shanty walls with mossy stone footing
    private static void patchedBox(JapanFrame fr, Random rand, int r0, int r1, int d0, int d1, int h0, int h1) {
        Material main = WALL_PATCHES[rand.nextInt(WALL_PATCHES.length)];
        Material patch = WALL_PATCHES[rand.nextInt(WALL_PATCHES.length)];
        for (int r = r0; r <= r1; r++) {
            for (int d = d0; d <= d1; d++) {
                boolean rEdge = r == r0 || r == r1;
                boolean dEdge = d == d0 || d == d1;
                if (!rEdge && !dEdge) {
                    continue;
                }
                boolean corner = rEdge && dEdge;
                for (int h = h0; h <= h1; h++) {
                    if (corner) {
                        fr.set(r, h, d, Material.SPRUCE_LOG);
                    }
                    else if (h == h0 && rand.nextInt(3) != 0) {
                        fr.set(r, h, d, rand.nextBoolean() ? Material.MOSSY_COBBLESTONE : Material.COBBLESTONE);
                    }
                    else {
                        fr.set(r, h, d, rand.nextInt(4) == 0 ? patch : main);
                    }
                }
            }
        }
    }

    // Simple pitched lean-to roof sloping down towards the street, with occasional mossy patches
    private static void leanToRoof(JapanFrame fr, Random rand, int r0, int r1, int d0, int d1, int y, Tiles tiles) {
        int span = Math.max(1, d1 - d0);
        for (int r = r0; r <= r1; r++) {
            for (int d = d0; d <= d1; d++) {
                int step = (d - d0) * 2 / span;
                int h = y + step;
                // Fill side gap under the raised back of the lean-to
                if ((r == r0 || r == r1 || d == d1) && step > 0) {
                    for (int fillH = y; fillH < h; fillH++) {
                        fr.set(r, fillH, d, Material.SPRUCE_PLANKS);
                    }
                }
                boolean topHalf = ((d - d0) * 2) % span >= span / 2;
                if (rand.nextInt(14) == 0) {
                    fr.set(r, h, d, Material.MOSS_CARPET);
                    fr.set(r, h - 1, d, tiles.block());
                }
                else {
                    fr.slab(r, h, d, tiles.slab(), topHalf);
                }
            }
        }
    }

    // Overhead wooden rail with hanging laundry carpets
    private static void clothesline(JapanFrame fr, Random rand, int r0, int r1, int h, int d) {
        fr.joined(r0, h, d, Material.SPRUCE_FENCE);
        fr.joined(r1, h, d, Material.SPRUCE_FENCE);
        for (int r = r0 + 1; r < r1; r++) {
            fr.joined(r, h, d, Material.SPRUCE_FENCE);
            if (rand.nextInt(3) != 0) {
                fr.set(r, h + 1, d, LAUNDRY[rand.nextInt(LAUNDRY.length)]);
            }
        }
    }

    private static void clutterPile(JapanFrame fr, Random rand, int r, int d) {
        fr.facing(r, 1, d, Material.BARREL, BlockFace.UP);
        if (rand.nextBoolean()) {
            fr.set(r, 2, d, Material.HAY_BLOCK);
        }
        fr.set(r + 1, 1, d, rand.nextBoolean() ? Material.COMPOSTER : Material.CAULDRON);
    }
}

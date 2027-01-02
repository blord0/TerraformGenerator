package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;

import java.util.Random;

/**
 * The pieces shared by the mansions and the palace: curved roofs, halls, outer
 * walls and garden features.
 */
final class RichWorks {
    static final Material PLASTER = Material.CALCITE;
    static final Material POST = Material.STRIPPED_MANGROVE_LOG;
    static final Material LATTICE = Material.MANGROVE_FENCE;

    private RichWorks() {
    }

    enum Tiles {
        GREY(Material.DEEPSLATE_TILES, Material.DEEPSLATE_TILE_STAIRS, Material.DEEPSLATE_TILE_SLAB,
                Material.POLISHED_DEEPSLATE),
        GREEN(Material.DARK_PRISMARINE, Material.DARK_PRISMARINE_STAIRS, Material.DARK_PRISMARINE_SLAB,
                Material.DARK_PRISMARINE),
        GOLDEN(Material.BAMBOO_MOSAIC, Material.BAMBOO_MOSAIC_STAIRS, Material.BAMBOO_MOSAIC_SLAB,
                Material.GOLD_BLOCK);

        final Material block;
        final Material stairs;
        final Material slab;
        final Material ridge;

        Tiles(Material block, Material stairs, Material slab, Material ridge) {
            this.block = block;
            this.stairs = stairs;
            this.slab = slab;
            this.ridge = ridge;
        }
    }

    /**
     * A hipped roof which starts shallow at the eaves, steepens further up and
     * turns up at the corners. The bounds include the overhang.
     *
     * @param y height of the eaves, level with the top of the walls plus one
     * @param rings how far in from the eaves to build; large values close the roof
     */
    static void roof(@NotNull RichFrame fr, int u0, int u1, int v0, int v1, int y, int rings, @NotNull Tiles tiles) {
        int max = Math.min(u1 - u0, v1 - v0) / 2;
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                int du = Math.min(u - u0, u1 - u);
                int dv = Math.min(v - v0, v1 - v);
                int d = Math.min(du, dv);
                if (d >= rings) {
                    continue;
                }
                if (d == 0) {
                    int corner = Math.max(du, dv);
                    if (corner == 0) {
                        fr.set(u, y, v, tiles.block);
                        fr.set(u, y + 1, v, tiles.block);
                        fr.slab(u, y + 2, v, tiles.slab, false);
                    }
                    else if (corner == 1) {
                        fr.set(u, y, v, tiles.block);
                        fr.slab(u, y + 1, v, tiles.slab, false);
                    }
                    else {
                        fr.slab(u, y, v, tiles.slab, corner == 2);
                    }
                    continue;
                }
                if (d == 1) {
                    fr.slab(u, y, v, tiles.slab, true);
                    // Hip line
                    if (du == dv) {
                        fr.set(u, y, v, tiles.block);
                    }
                    continue;
                }
                int h = y + d - 1;
                if (d == max) {
                    fr.set(u, h, v, tiles.block);
                    // Ridge, with the ends curling up
                    boolean alongU = u1 - u0 >= v1 - v0;
                    int end = alongU ? du - max : dv - max;
                    fr.slab(u, h + 1, v, tiles.slab, false);
                    if (end == 0) {
                        fr.set(u, h + 1, v, tiles.ridge);
                        fr.set(u, h + 2, v, tiles.ridge);
                        fr.slab(u, h + 3, v, tiles.slab, false);
                    }
                    else if (tiles == Tiles.GOLDEN) {
                        fr.slab(u, h + 1, v, Material.CUT_COPPER_SLAB, false);
                    }
                }
                else if (du == dv) {
                    fr.set(u, h, v, tiles.block);
                    fr.slab(u, h + 1, v, tiles.slab, false);
                }
                else {
                    // Each stair climbs away from the nearest eave
                    BlockFace uphill = du < dv
                                       ? (u - u0 < u1 - u ? RichFrame.RIGHT : RichFrame.LEFT)
                                       : (v - v0 < v1 - v ? RichFrame.BACK : RichFrame.FRONT);
                    fr.stair(u, h, v, tiles.stairs, uphill);
                    // Close the gap to the next ring
                    if (d == rings - 1) {
                        fr.set(u, h, v, tiles.block);
                    }
                }
            }
        }
    }

    // Plaster walls with red posts and beam, lattice windows, hollow inside
    static void walls(@NotNull RichFrame fr, int u0, int u1, int v0, int v1, int h0, int h1) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                boolean uEdge = u == u0 || u == u1;
                boolean vEdge = v == v0 || v == v1;
                for (int h = h0; h <= h1; h++) {
                    if (!uEdge && !vEdge) {
                        fr.set(u, h, v, Material.AIR);
                        continue;
                    }
                    int along = vEdge ? u - u0 : v - v0;
                    boolean post = (uEdge && vEdge) || along % 4 == 0;
                    if (post || h == h1) {
                        fr.set(u, h, v, POST);
                    }
                    else if (h > h0 && h < h1 - 1 && along % 4 == 2) {
                        fr.fence(u, h, v, LATTICE);
                    }
                    else {
                        fr.set(u, h, v, PLASTER);
                    }
                }
            }
        }
    }

    // Carries walls up to meet a roof, which rises as it comes in from the eaves
    static void eaves(@NotNull RichFrame fr, int u0, int u1, int v0, int v1, int h0, int h1) {
        for (int h = h0; h <= h1; h++) {
            fr.fill(u0, u1, h, h, v0, v0, PLASTER);
            fr.fill(u0, u1, h, h, v1, v1, PLASTER);
            fr.fill(u0, u0, h, h, v0, v1, PLASTER);
            fr.fill(u1, u1, h, h, v0, v1, PLASTER);
        }
    }

    /**
     * A hall on a stone platform with its door towards the street. u0..v1 are
     * the walls; the roof and platform reach overhang blocks further. The
     * floor is at height base.
     *
     * @param twoTiers adds a second, higher roof above a band of upper windows
     */
    static void hall(@NotNull RichFrame fr, int u0, int u1, int v0, int v1, int base, int wallHeight,
                     int overhang, @NotNull Tiles tiles, @NotNull Material floor, boolean twoTiers)
    {
        int apron = Math.max(1, overhang - 1);
        for (int u = u0 - apron; u <= u1 + apron; u++) {
            for (int v = v0 - apron; v <= v1 + apron; v++) {
                boolean edge = u == u0 - apron || u == u1 + apron || v == v0 - apron || v == v1 + apron;
                if (base > 0) {
                    fr.fill(u, u, 1, base, v, v, edge ? Material.SMOOTH_QUARTZ : Material.STONE_BRICKS);
                }
                fr.set(u, base, v, edge ? Material.SMOOTH_QUARTZ : floor);
            }
        }
        int top = base + wallHeight;
        walls(fr, u0, u1, v0, v1, base + 1, top);

        // Steps up to a wide door
        int mid = (u0 + u1) / 2;
        for (int u = mid - 2; u <= mid + 2; u++) {
            for (int s = 0; s < base; s++) {
                int v = v0 - apron - s - 1;
                fr.fill(u, u, 1, base - s - 1, v, v, Material.STONE_BRICKS);
                fr.stair(u, base - s, v, Material.SMOOTH_QUARTZ_STAIRS, RichFrame.BACK);
            }
        }
        fr.fill(mid - 1, mid + 1, base + 1, base + 3, v0, v0, Material.AIR);
        fr.door(mid - 1, base + 1, v0, Material.MANGROVE_DOOR, RichFrame.BACK, mid - 2);
        fr.door(mid + 1, base + 1, v0, Material.MANGROVE_DOOR, RichFrame.BACK, mid + 2);
        fr.fill(mid - 2, mid - 2, base + 1, top, v0, v0, POST);
        fr.fill(mid + 2, mid + 2, base + 1, top, v0, v0, POST);

        // Veranda columns, with lanterns under the eaves beside the door
        for (int u = u0; u <= u1; u++) {
            int off = Math.abs(u - mid);
            if (u == u0 || u == u1 || (off > 0 && off % 4 == 0)) {
                fr.fill(u, u, base + 1, top, v0 - apron, v0 - apron, POST);
            }
        }
        fr.lantern(mid - 3, top, v0 - apron, true);
        fr.lantern(mid + 3, top, v0 - apron, true);

        // Beams carrying the hanging lanterns
        int beamV = (v0 + v1) / 2;
        fr.fill(u0 + 1, u1 - 1, top, top, beamV, beamV, POST);
        for (int u = u0 + 2; u <= u1 - 2; u += 4) {
            fr.lantern(u, top - 1, beamV, true);
        }

        if (!twoTiers) {
            roof(fr, u0 - overhang, u1 + overhang, v0 - overhang, v1 + overhang, top + 1, 99, tiles);
            eaves(fr, u0, u1, v0, v1, top + 1, top + Math.max(1, overhang - 1));
            return;
        }
        // Lower skirt, then a band of upper windows and the main roof
        roof(fr, u0 - overhang, u1 + overhang, v0 - overhang, v1 + overhang, top + 1, overhang + 2, tiles);
        eaves(fr, u0, u1, v0, v1, top + 1, top + Math.max(1, overhang - 1));
        int upper = top + overhang + 4;
        walls(fr, u0 + 1, u1 - 1, v0 + 1, v1 - 1, top + 2, upper);
        roof(fr, u0 - overhang + 2, u1 + overhang - 2, v0 - overhang + 2, v1 + overhang - 2, upper + 1, 99, tiles);
        eaves(fr, u0 + 1, u1 - 1, v0 + 1, v1 - 1, upper + 1, upper + Math.max(1, overhang - 2));
    }

    // A stretch of outer wall: stone plinth, plaster and a tiled cap
    static void wall(@NotNull RichFrame fr, int u0, int u1, int v0, int v1, int height, Material body, Tiles tiles) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                fr.fill(u, u, 1, 1, v, v, Material.STONE_BRICKS);
                fr.fill(u, u, 2, height - 1, v, v, body);
                fr.set(u, height, v, tiles.block);
                fr.slab(u, height + 1, v, tiles.slab, false);
            }
        }
    }

    static void lamp(@NotNull RichFrame fr, int u, int h, int v) {
        fr.set(u, h, v, Material.POLISHED_ANDESITE);
        fr.fence(u, h + 1, v, LATTICE);
        fr.fence(u, h + 2, v, LATTICE);
        fr.lantern(u, h + 3, v, false);
    }

    // A small open pavilion, 5x5 with its roof reaching one further
    static void pavilion(@NotNull RichFrame fr, int u, int v, int h, Tiles tiles) {
        fr.fill(u - 2, u + 2, h, h, v - 2, v + 2, Material.SMOOTH_QUARTZ);
        for (int du = -2; du <= 2; du += 4) {
            for (int dv = -2; dv <= 2; dv += 4) {
                fr.fill(u + du, u + du, h + 1, h + 3, v + dv, v + dv, POST);
            }
        }
        roof(fr, u - 3, u + 3, v - 3, v + 3, h + 4, 99, tiles);
        fr.set(u, h + 4, v, POST);
        fr.set(u, h + 5, v, tiles.block);
        fr.lantern(u, h + 3, v, true);
        fr.fence(u, h + 1, v, Material.DARK_OAK_FENCE);
        fr.set(u, h + 2, v, Material.FLOWER_POT);
        fr.stair(u - 1, h + 1, v, Material.DARK_OAK_STAIRS, RichFrame.LEFT);
        fr.stair(u + 1, h + 1, v, Material.DARK_OAK_STAIRS, RichFrame.RIGHT);
    }

    // Water two deep with a stone edge, ground level with the floor
    static void pond(@NotNull RichFrame fr, int u0, int u1, int v0, int v1, Random rand) {
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                int du = Math.min(u - u0, u1 - u);
                int dv = Math.min(v - v0, v1 - v);
                fr.set(u, -2, v, Material.CLAY);
                // Rounded corners
                if (du == 0 || dv == 0 || du + dv <= 2) {
                    fr.set(u, -1, v, Material.STONE);
                    fr.set(u, 0, v, rand.nextInt(4) == 0 ? Material.MOSSY_COBBLESTONE : Material.STONE_BRICKS);
                    continue;
                }
                fr.set(u, -1, v, Material.WATER);
                fr.set(u, 0, v, Material.WATER);
                int roll = rand.nextInt(24);
                if (roll < 2) {
                    fr.set(u, 1, v, Material.LILY_PAD);
                }
                else if (roll == 2) {
                    fr.set(u, -2, v, Material.SEA_LANTERN);
                }
            }
        }
    }

    /**
     * An arched bridge running front to back over water between v0 and v1
     */
    static void bridge(@NotNull RichFrame fr, int u0, int u1, int v0, int v1) {
        for (int v = v0 - 1; v <= v1 + 1; v++) {
            int step = Math.min(v - (v0 - 1), v1 + 1 - v);
            for (int u = u0; u <= u1; u++) {
                // Half block steps, so it can be walked over without jumping
                int h = step >= 2 ? 2 : 1;
                fr.slab(u, h, v, Material.SMOOTH_QUARTZ_SLAB, step == 1);
                if (u == u0 || u == u1) {
                    if (step >= 1) {
                        fr.set(u, h, v, Material.SMOOTH_QUARTZ);
                        fr.fence(u, h + 1, v, Material.DIORITE_WALL);
                    }
                }
            }
        }
    }

    // A patch of planting: blossom trees, bamboo, scholar's rocks and flowers
    static void garden(@NotNull RichFrame fr, int u0, int u1, int v0, int v1, Random rand) {
        if (u1 < u0 || v1 < v0) {
            return;
        }
        for (int u = u0; u <= u1; u++) {
            for (int v = v0; v <= v1; v++) {
                fr.set(u, 0, v, Material.GRASS_BLOCK);
                int roll = rand.nextInt(20);
                switch (roll) {
                    case 0 -> fr.set(u, 1, v, Material.FLOWERING_AZALEA);
                    case 1 -> fr.set(u, 1, v, Material.AZALEA);
                    case 2 -> {
                        fr.data(u, 1, v, "minecraft:peony[half=lower]");
                        fr.data(u, 2, v, "minecraft:peony[half=upper]");
                    }
                    case 3 -> fr.set(u, 1, v, Material.ALLIUM);
                    case 4 -> fr.set(u, 1, v, Material.PINK_TULIP);
                    case 5 -> fr.data(u, 1, v, "minecraft:pink_petals[flower_amount=4]");
                    default -> {
                    }
                }
            }
        }
        int w = u1 - u0;
        int d = v1 - v0;
        if (w >= 4 && d >= 4) {
            int trees = 1 + (w * d) / 90;
            for (int i = 0; i < trees; i++) {
                tree(fr, u0 + 2 + rand.nextInt(w - 3), v0 + 2 + rand.nextInt(d - 3), rand);
            }
        }
        // Rockery
        if (w >= 2 && d >= 2) {
            int u = u0 + rand.nextInt(w);
            int v = v0 + rand.nextInt(d);
            fr.fill(u, u, 1, 3, v, v, Material.ANDESITE);
            fr.set(u + 1, 1, v, Material.TUFF);
            fr.set(u, 1, v + 1, Material.MOSSY_COBBLESTONE);
            fr.set(u, 4, v, Material.COBBLESTONE_WALL);
        }
        // Bamboo along the far side
        for (int u = u0; u <= u1; u += 2) {
            if (rand.nextBoolean()) {
                int height = 3 + rand.nextInt(3);
                for (int h = 1; h <= height; h++) {
                    String leaves = h == height ? "large" : h == height - 1 ? "small" : "none";
                    fr.data(u, h, v1, "minecraft:bamboo[age=0,leaves=" + leaves + "]");
                }
            }
        }
    }

    private static void tree(RichFrame fr, int u, int v, Random rand) {
        int height = 3 + rand.nextInt(2);
        for (int du = -2; du <= 2; du++) {
            for (int dv = -2; dv <= 2; dv++) {
                for (int h = 0; h <= 2; h++) {
                    int dist = Math.abs(du) + Math.abs(dv) + h;
                    if (dist <= 3 || (dist == 4 && rand.nextBoolean())) {
                        fr.data(u + du, height + h, v + dv, "minecraft:cherry_leaves[persistent=true]");
                    }
                }
            }
        }
        fr.fill(u, u, 1, height, v, v, Material.CHERRY_LOG);
    }

    // Two chairs and a tea table
    static void table(@NotNull RichFrame fr, int u, int h, int v) {
        fr.fence(u, h, v, Material.DARK_OAK_FENCE);
        fr.set(u, h + 1, v, Material.DARK_OAK_PRESSURE_PLATE);
        fr.stair(u - 1, h, v, Material.DARK_OAK_STAIRS, RichFrame.LEFT);
        fr.stair(u + 1, h, v, Material.DARK_OAK_STAIRS, RichFrame.RIGHT);
    }
}

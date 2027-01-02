package org.terraform.structure.japancity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.japancity.buildings.JapanFrame.*;

/**
 * Walled samurai estates with gardens. Plots vary between retainer residences,
 * L-shaped villas with tea pavilions, and grand two-storey daimyo compounds
 * with nagayamon gatehouses and kura storehouses.
 */
public final class Residence {
    private static final WallPalette[] PALETTES = {
            CLASSIC_WHITE, CLASSIC_WHITE, WARM_PLASTER, BAMBOO_CREAM
    };

    private static final Tiles[] ROOF_TILES = {
            DARK, GREY, BLACK, VERDIGRIS
    };

    private Residence() {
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
        fr.ground(Material.GRASS_BLOCK, 22);
        if (fr.width < 15 || fr.depth < 17) {
            fr.stoneLantern(fr.width / 2, fr.depth / 2);
            fr.tree(fr.width / 2, fr.depth - 3, rand.nextInt(3));
            fr.finish();
            return;
        }

        boolean daimyo = fr.width >= 26 && fr.depth >= 26;
        boolean lWing = !daimyo && fr.width >= 20 && fr.depth >= 20 && rand.nextBoolean();
        Tiles tiles = ROOF_TILES[rand.nextInt(ROOF_TILES.length)];
        WallPalette p = PALETTES[rand.nextInt(PALETTES.length)];

        compoundWall(fr, tiles, p, daimyo);
        if (daimyo) {
            nagayamonGate(fr, tiles, p);
        }
        else {
            kabukiGate(fr, tiles, p);
        }

        int houseWidth = Math.min(fr.width - 6, daimyo ? 21 : lWing ? 15 : 17);
        int houseDepth = Math.min(fr.depth - 12, daimyo ? 11 : 9);
        int r0 = lWing ? 3 : (fr.width - houseWidth) / 2;
        int r1 = r0 + houseWidth - 1;
        int d1 = fr.depth - 4;
        int d0 = d1 - houseDepth + 1;

        garden(fr, rand, d0 - 3, daimyo);
        mainHouse(fr, rand, tiles, p, r0, r1, d0, d1, daimyo);

        if (daimyo) {
            kuraStorehouse(fr, tiles, 2, 4);
            if (fr.width >= 28) {
                teaPavilion(fr, rand, tiles, p, fr.width - 8, 5);
            }
        }
        else if (lWing && fr.width - r1 >= 7) {
            teaPavilion(fr, rand, tiles, p, r1 + 1, d0 - 3);
        }

        fr.finish();
    }

    // Namako-style stone & plaster perimeter wall with timber posts and tiled coping
    private static void compoundWall(JapanFrame fr, Tiles tiles, WallPalette p, boolean tall) {
        int wallH = tall ? 3 : 2;
        for (int r = 0; r < fr.width; r++) {
            for (int d = 0; d < fr.depth; d++) {
                boolean rEdge = r == 0 || r == fr.width - 1;
                if (!rEdge && d != 0 && d != fr.depth - 1) {
                    continue;
                }
                boolean corner = rEdge && (d == 0 || d == fr.depth - 1);
                boolean post = corner || (r % 5 == 0 && !rEdge) || (rEdge && d % 5 == 0);
                fr.set(r, 1, d, (r + d) % 2 == 0 ? Material.STONE_BRICKS : Material.DEEPSLATE_BRICKS);
                fr.fill(r, r, 2, wallH, d, d, post ? p.timber() : p.plaster());
                fr.set(r, wallH + 1, d, tiles.block());
                fr.slab(r, wallH + 2, d, tiles.slab(), false);
            }
        }
    }

    // Grand nagayamon gatehouse with flanking guard rooms for daimyo compounds
    private static void nagayamonGate(JapanFrame fr, Tiles tiles, WallPalette p) {
        int mid = fr.width / 2;
        int g0 = Math.max(2, mid - 5);
        int g1 = Math.min(fr.width - 3, mid + 5);
        fr.fill(g0, g1, 0, 0, 0, 3, Material.POLISHED_ANDESITE);
        fr.fill(g0, g1, 1, 4, 0, 3, Material.AIR);

        // Flanking guard chambers
        for (int side : new int[] {g0, g1 - 2}) {
            fr.walls(side, side + 2, 0, 3, 1, 4, p, true);
            fr.joined(side + 1, 2, 0, p.lattice());
            fr.joined(side + 1, 3, 0, p.lattice());
        }
        // Central portal with heavy dark oak gate doors
        fr.fill(mid - 2, mid - 2, 1, 4, 0, 0, p.timber());
        fr.fill(mid + 2, mid + 2, 1, 4, 0, 0, p.timber());
        fr.fill(mid - 1, mid + 1, 4, 4, 0, 0, p.timber());
        fr.fill(mid - 1, mid + 1, 3, 3, 0, 0, p.base());
        fr.door(mid, 1, 0, Material.DARK_OAK_DOOR, BACK);
        fr.set(mid - 1, 1, 0, Material.DARK_OAK_PLANKS);
        fr.set(mid - 1, 2, 0, Material.DARK_OAK_PLANKS);
        fr.set(mid + 1, 1, 0, Material.DARK_OAK_PLANKS);
        fr.set(mid + 1, 2, 0, Material.DARK_OAK_PLANKS);

        fr.irimoyaRoof(g0 - 1, g1 + 1, 0, 4, 5, tiles, p);
        fr.lanternBracket(mid - 1, 4, 1, p.timber());
        fr.lanternBracket(mid + 1, 4, 1, p.timber());
        fr.stoneLantern(g0 - 1, 4);
        fr.stoneLantern(g1 + 1, 4);
    }

    // Ornate roofed samurai gate with bracketed eaves and hanging lanterns
    private static void kabukiGate(JapanFrame fr, Tiles tiles, WallPalette p) {
        int mid = fr.width / 2;
        fr.fill(mid - 2, mid + 2, 0, 0, 0, 2, Material.POLISHED_ANDESITE);
        fr.fill(mid - 2, mid + 2, 1, 3, 0, 0, p.timber());
        fr.fill(mid - 1, mid + 1, 1, 2, 0, 0, p.base());
        fr.fill(mid, mid, 1, 2, 0, 0, Material.AIR);
        fr.door(mid, 1, 0, Material.DARK_OAK_DOOR, BACK);
        fr.fill(mid - 2, mid - 2, 1, 3, 1, 1, p.timber());
        fr.fill(mid + 2, mid + 2, 1, 3, 1, 1, p.timber());
        fr.gableRoof(mid - 3, mid + 3, 0, 2, 4, tiles, p);
        fr.lanternBracket(mid - 1, 4, 1, p.timber());
        fr.lanternBracket(mid + 1, 4, 1, p.timber());
    }

    private static void garden(JapanFrame fr, Random rand, int back, boolean daimyo) {
        int mid = fr.width / 2;
        // Stone approach path from gate to genkan entry
        for (int d = daimyo ? 4 : 1; d <= back + 2; d++) {
            fr.set(mid, 0, d, d % 2 == 0 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS);
            if (daimyo && d % 3 == 0) {
                fr.set(mid - 1, 0, d, Material.GRAVEL);
                fr.set(mid + 1, 0, d, Material.GRAVEL);
            }
        }
        int kind = rand.nextInt(3);
        int startD = daimyo ? 5 : 2;
        gardenSide(fr, rand, daimyo ? 8 : 2, mid - 2, startD, back, kind);
        gardenSide(fr, rand, mid + 2, daimyo ? fr.width - 9 : fr.width - 3, startD, back, kind + 1);
    }

    private static void gardenSide(JapanFrame fr, Random rand, int r0, int r1, int d0, int d1, int kind) {
        if (r1 - r0 < 2 || d1 - d0 < 2) {
            return;
        }
        int midR = (r0 + r1) / 2;
        int midD = (d0 + d1) / 2;
        switch (Math.floorMod(kind, 3)) {
            // Karesansui raked zen gravel garden with moss islands and upright rocks
            case 0 -> {
                for (int r = r0; r <= r1; r++) {
                    for (int d = d0; d <= d1; d++) {
                        boolean border = r == r0 || r == r1 || d == d0 || d == d1;
                        fr.set(r, -1, d, Material.STONE);
                        if (border) {
                            fr.set(r, 0, d, Material.MOSSY_COBBLESTONE);
                        }
                        else {
                            fr.set(r, 0, d, d % 2 == 0 ? Material.CALCITE : Material.SMOOTH_QUARTZ);
                        }
                    }
                }
                fr.set(midR, 0, midD, Material.MOSS_BLOCK);
                fr.set(midR, 1, midD, Material.ANDESITE);
                fr.set(midR, 2, midD, Material.ANDESITE_WALL);
                fr.set(midR + 1, 1, midD, Material.MOSSY_COBBLESTONE_SLAB);
                fr.stoneLantern(r0 + 1, d1 - 1);
            }
            // Koi pond with mossy stone rim, lily pads, bamboo and lantern
            case 1 -> {
                for (int r = r0; r <= r1; r++) {
                    for (int d = d0; d <= d1; d++) {
                        fr.set(r, -2, d, Material.STONE);
                        boolean rim = r == r0 || r == r1 || d == d0 || d == d1;
                        fr.set(r, -1, d, rim ? Material.MOSSY_COBBLESTONE : Material.WATER);
                        fr.set(r, 0, d, rim ? Material.MOSSY_COBBLESTONE : Material.WATER);
                        if (!rim && rand.nextInt(5) == 0) {
                            fr.set(r, 1, d, Material.LILY_PAD);
                        }
                    }
                }
                fr.stoneLantern(r0, d1);
                fr.bamboo(r1, d0, 3 + rand.nextInt(3));
            }
            // Mossy stroll grove with cherry/maple/pine tree, azaleas and bamboo
            default -> {
                for (int r = r0; r <= r1; r++) {
                    for (int d = d0; d <= d1; d++) {
                        if (rand.nextInt(4) == 0) {
                            fr.set(r, 0, d, Material.MOSS_BLOCK);
                        }
                    }
                }
                fr.tree(midR, midD, rand.nextInt(3));
                fr.set(r0, 1, d0, rand.nextBoolean() ? Material.AZALEA : Material.FLOWERING_AZALEA);
                fr.bamboo(r0, d1, 4);
                fr.stoneLantern(r1, d0);
            }
        }
    }

    private static void mainHouse(JapanFrame fr,
                                  Random rand,
                                  Tiles tiles,
                                  WallPalette p,
                                  int r0,
                                  int r1,
                                  int d0,
                                  int d1,
                                  boolean twoStoreys)
    {
        int mid = (r0 + r1) / 2;
        // Raised stone footing under the residence
        fr.fill(r0, r1, 0, 0, d0, d1, p.floor());
        fr.walls(r0, r1, d0, d1, 1, 4, p, true);

        // Wrap-around engawa veranda with timber posts and low railing on sides
        for (int r = r0 - 1; r <= r1 + 1; r++) {
            for (int d = d0 - 2; d <= d1 + 1; d++) {
                boolean outside = r < r0 || r > r1 || d < d0 || d > d1;
                if (outside && (Math.abs(r - mid) > 1 || d > d0)) {
                    fr.slab(r, 1, d, Material.SPRUCE_SLAB, false);
                }
            }
        }
        // Stone entry steps at the genkan
        for (int r = mid - 1; r <= mid + 1; r++) {
            fr.set(r, 0, d0 - 2, Material.POLISHED_ANDESITE);
            fr.slab(r, 1, d0 - 1, Material.STONE_BRICK_SLAB, false);
        }
        // Veranda posts supporting the sweeping eaves
        for (int r = r0 - 1; r <= r1 + 1; r += 4) {
            if (Math.abs(r - mid) > 1) {
                fr.fill(r, r, 1, 4, d0 - 2, d0 - 2, p.timber());
                fr.topStair(r, 4, d0 - 1, tiles.stairs(), BACK);
            }
        }
        // Entry doorway framed with shoji and hanging lanterns
        fr.door(mid, 1, d0, p.door(), BACK);
        fr.joined(mid - 1, 2, d0, p.shoji());
        fr.joined(mid + 1, 2, d0, p.shoji());
        fr.lanternBracket(mid - 1, 4, d0 - 2, p.timber());
        fr.lanternBracket(mid + 1, 4, d0 - 2, p.timber());

        if (twoStoreys) {
            // Sweeping lower hipped skirt roof + upper storey with irimoya crown
            fr.hipRoof(r0 - 2, r1 + 2, d0 - 2, d1 + 2, 5, tiles, 2);
            fr.fill(r0 + 1, r1 - 1, 5, 5, d0 + 1, d1 - 1, p.floor());
            fr.walls(r0 + 2, r1 - 2, d0 + 2, d1 - 2, 6, 9, p, false);
            // Upper veranda rail along the front
            for (int r = r0 + 2; r <= r1 - 2; r++) {
                fr.joined(r, 6, d0 + 1, p.lattice());
            }
            fr.irimoyaRoof(r0, r1, d0, d1, 10, tiles, p);
            if (r1 - r0 >= 14) {
                fr.frontDormer(mid, d0 - 2, 6, tiles, p);
            }

            // Interior ladder and upper chamber
            for (int h = 1; h <= 5; h++) {
                fr.set(r1 - 3, h, d1 - 2, p.timber());
                fr.facing(r1 - 3, h, d1 - 3, Material.LADDER, FRONT);
            }
            fr.fill(r0 + 3, r1 - 3, 6, 6, d0 + 3, d1 - 3, Material.LIME_CARPET);
            fr.set(r1 - 3, 6, d1 - 3, Material.AIR);
            fr.bed(r0 + 3, 6, d1 - 3);
            fr.chest(r0 + 3, 6, d0 + 3, BACK, TerraLootTable.VILLAGE_PLAINS_HOUSE);
            fr.lantern(mid, 6, d1 - 3, false);
        }
        else {
            fr.irimoyaRoof(r0 - 2, r1 + 2, d0 - 3, d1 + 2, 5, tiles, p);
            // Projecting gabled genkan entry dormer over the front steps
            fr.frontDormer(mid, d0 - 3, 5, tiles, p);
        }

        // Tatami mat interior, low table, tokonoma display alcove
        fr.fill(r0 + 2, r1 - 2, 1, 1, d0 + 2, d1 - 2, Material.LIME_CARPET);
        fr.slab(mid, 1, d0 + 3, Material.DARK_OAK_SLAB, false);
        fr.set(mid, 2, d0 + 3, POTTED_PLANTS[rand.nextInt(POTTED_PLANTS.length)]);
        fr.set(mid, 1, d1 - 1, Material.CHISELED_BOOKSHELF);
        fr.set(mid, 2, d1 - 1, Material.FLOWER_POT);
        fr.bed(r0 + 1, 1, d1 - 1);
        fr.chest(r1 - 1, 1, d1 - 1, FRONT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
        fr.set(r1 - 1, 1, d0 + 1, rand.nextBoolean() ? Material.BOOKSHELF : Material.LOOM);
        fr.lantern(r0 + 1, 1, d0 + 1, false);
        fr.lantern(r1 - 2, 1, d0 + 1, false);
        fr.villager(mid - 1, 1, d0 + 1);
    }

    // Fireproof white-plastered kura storehouse with dark footing and thick gable roof
    private static void kuraStorehouse(JapanFrame fr, Tiles tiles, int r0, int d0) {
        int r1 = r0 + 4;
        int d1 = d0 + 5;
        fr.fill(r0, r1, -2, 0, d0, d1, Material.STONE_BRICKS);
        fr.fill(r0, r1, 1, 4, d0, d1, PLASTER);
        fr.fill(r0, r1, 1, 1, d0, d1, Material.DEEPSLATE_BRICKS);
        fr.fill(r0 + 1, r1 - 1, 1, 4, d0 + 1, d1 - 1, Material.AIR);
        fr.door(r1, 1, d0 + 2, Material.DARK_OAK_DOOR, LEFT);
        fr.trapdoor(r1, 3, d0 + 2, Material.DARK_OAK_TRAPDOOR, RIGHT, true, false);
        fr.gableRoof(r0 - 1, r1 + 1, d0 - 1, d1 + 1, 5, tiles, CLASSIC_WHITE);
        fr.chest(r0 + 1, 1, d0 + 1, RIGHT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
        fr.facing(r0 + 1, 1, d1 - 1, Material.BARREL, BlockFace.UP);
        fr.set(r0 + 2, 1, d1 - 1, Material.HAY_BLOCK);
        fr.lantern(r0 + 1, 1, d0 + 2, false);
    }

    // Open-sided garden tea pavilion (chashitsu) with hipped roof and tatami
    private static void teaPavilion(JapanFrame fr, Random rand, Tiles tiles, WallPalette p, int r0, int d0) {
        int r1 = r0 + 5;
        int d1 = d0 + 5;
        if (r1 >= fr.width - 1 || d1 >= fr.depth - 1 || d0 < 2) {
            return;
        }
        fr.fill(r0, r1, 0, 0, d0, d1, p.floor());
        fr.fill(r0 + 1, r1 - 1, 1, 1, d0 + 1, d1 - 1, Material.LIME_CARPET);
        // Corner pillars and open lattice railings
        for (int r : new int[] {r0, r1}) {
            for (int d : new int[] {d0, d1}) {
                fr.fill(r, r, 1, 4, d, d, p.timber());
            }
        }
        for (int r = r0 + 1; r < r1; r++) {
            fr.joined(r, 1, d1, p.lattice());
            fr.set(r, 4, d0, p.timber());
            fr.set(r, 4, d1, p.timber());
        }
        for (int d = d0 + 1; d < d1; d++) {
            fr.joined(r1, 1, d, p.lattice());
            fr.set(r0, 4, d, p.timber());
            fr.set(r1, 4, d, p.timber());
        }
        fr.hipRoof(r0 - 1, r1 + 1, d0 - 1, d1 + 1, 5, tiles, 99);
        fr.slab((r0 + r1) / 2, 1, (d0 + d1) / 2, Material.DARK_OAK_SLAB, false);
        fr.set((r0 + r1) / 2, 2, (d0 + d1) / 2, POTTED_PLANTS[rand.nextInt(POTTED_PLANTS.length)]);
        fr.set((r0 + r1) / 2, 5, (d0 + d1) / 2, p.timber());
        fr.lantern((r0 + r1) / 2, 4, (d0 + d1) / 2, true);
    }
}

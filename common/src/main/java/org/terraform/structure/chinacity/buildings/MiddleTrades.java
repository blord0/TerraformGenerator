package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.terraform.coregen.TerraLootTable;

import java.util.Random;

import static org.terraform.structure.chinacity.buildings.MiddleFrame.*;
import static org.terraform.structure.chinacity.buildings.MiddlePlots.*;

/**
 * Larger businesses. All need a plot at least 12 wide and 12 deep.
 */
final class MiddleTrades {
    private static final int FACE = 2;
    private static final int BACK_WALL = 9;

    private MiddleTrades() {
    }

    // One storey hall with a wide doorway and lattice windows
    private static void hall(MiddleFrame fr, boolean roofed) {
        int w = fr.width;
        walls(fr, 1, w - 2, FACE, BACK_WALL);
        int mid = w / 2;
        fr.fill(mid - 1, mid + 1, 1, 3, FACE, FACE, Material.AIR);
        for (int r : new int[] {mid - 2, mid + 2}) {
            fr.fill(r, r, 1, 3, FACE, FACE, POST);
        }
        for (int r = 2; r <= w - 3; r++) {
            if (Math.abs(r - mid) > 2) {
                fr.fence(r, 2, FACE, LATTICE);
            }
        }
        if (roofed) {
            fr.roof(true, 0, w - 1, FACE - 1, BACK_WALL + 1, 5, () -> TILES, PLASTER);
        }
        fr.fill(2, w - 3, 4, 4, 6, 6, POST);
        fr.lantern(4, 3, 6, true);
        fr.lantern(w - 5, 3, 6, true);
        fr.lantern(4, 3, FACE - 1, true);
        fr.lantern(w - 5, 3, FACE - 1, true);
        fr.slab(4, 4, FACE - 1, Material.MANGROVE_SLAB, true);
        fr.slab(w - 5, 4, FACE - 1, Material.MANGROVE_SLAB, true);
    }

    static void marketHall(MiddleFrame fr, Random rand) {
        int w = fr.width;
        for (int r : new int[] {1, w / 2, w - 2}) {
            for (int d : new int[] {2, 5, 9}) {
                fr.fill(r, r, 1, 4, d, d, POST);
            }
        }
        for (int d : new int[] {2, 9}) {
            fr.fill(1, w - 2, 4, 4, d, d, POST);
        }
        fr.roof(true, 0, w - 1, 1, 10, 5, () -> TILES, Material.DARK_OAK_PLANKS);
        Material[] goods = {Material.MELON, Material.PUMPKIN, Material.HAY_BLOCK, Material.BARREL};
        for (int r = 2; r <= w - 3; r++) {
            if (Math.abs(r - w / 2) < 2) {
                continue;
            }
            for (int d : new int[] {4, 7}) {
                fr.slab(r, 1, d, Material.SPRUCE_SLAB, true);
                if (rand.nextInt(3) == 0) {
                    fr.set(r, 2, d, Material.FLOWER_POT);
                }
            }
            if (r % 2 == 0) {
                fr.set(r, 1, 8, goods[rand.nextInt(goods.length)]);
            }
        }
        fr.set(2, 1, 4, Material.COMPOSTER);
        fr.set(w - 3, 1, 4, Material.SMOKER);
        fr.set(2, 1, 7, Material.FLETCHING_TABLE);
        fr.chest(w - 3, 1, 8, FRONT, TerraLootTable.VILLAGE_BUTCHER);
        fr.villager(3, 1, 5);
        fr.villager(w - 4, 1, 5);
        fr.villager(3, 1, 8);
        for (int d : new int[] {3, 8}) {
            fr.lantern(w / 2 - 2, 3, d, true);
            fr.slab(w / 2 - 2, 4, d, Material.SPRUCE_SLAB, true);
        }
        lamp(fr, w / 2, 0);
    }

    static void apothecary(MiddleFrame fr, Random rand) {
        hall(fr, true);
        int w = fr.width;
        // Medicine cabinets along the back
        for (int r = 2; r <= w - 6; r++) {
            fr.facing(r, 1, 8, Material.BARREL, FRONT);
            fr.set(r, 2, 8, Material.BOOKSHELF);
            fr.facing(r, 3, 8, Material.BARREL, FRONT);
        }
        for (int r = 3; r <= w - 6; r++) {
            fr.slab(r, 1, 5, Material.SPRUCE_SLAB, true);
        }
        fr.data(3, 2, 5, "minecraft:potted_fern");
        fr.data(5, 2, 5, "minecraft:potted_red_mushroom");
        fr.set(w - 3, 1, 4, Material.BREWING_STAND);
        fr.data(w - 3, 1, 5, "minecraft:water_cauldron[level=3]");
        fr.bed(w - 3, 1, 7, Material.RED_BED, BACK);
        fr.chest(w - 5, 1, 8, FRONT, TerraLootTable.VILLAGE_TEMPLE);
        fr.villager(4, 1, 7);
        if (fr.depth >= 14) {
            for (int r = 2; r <= w - 3; r += 2) {
                fr.set(r, 0, 12, Material.MOSS_BLOCK);
                fr.set(r, 1, 12, rand.nextBoolean() ? Material.FERN : Material.AZALEA);
            }
        }
    }

    static void noodleHouse(MiddleFrame fr, Random rand) {
        hall(fr, true);
        int w = fr.width;
        for (int r = 2; r <= w - 5; r++) {
            fr.slab(r, 1, 7, Material.SPRUCE_SLAB, true);
        }
        fr.facing(2, 1, 8, Material.SMOKER, FRONT);
        fr.facing(3, 1, 8, Material.SMOKER, FRONT);
        fr.data(4, 1, 8, "minecraft:water_cauldron[level=3]");
        fr.facing(5, 1, 8, Material.BARREL, FRONT);
        fr.chest(6, 1, 8, FRONT, TerraLootTable.VILLAGE_BUTCHER);
        table(fr, 4, 4);
        table(fr, w - 5, 4);
        fr.bed(w - 3, 1, 7, Material.RED_BED, BACK);
        fr.villager(4 + rand.nextInt(2), 1, 6);
        fr.villager(w / 2, 1, 5);
    }

    static void inn(MiddleFrame fr, Random rand) {
        hall(fr, false);
        int w = fr.width;
        // Eaves between the two floors
        for (int r = 0; r < w; r++) {
            fr.slab(r, 5, FACE - 1, TILES.slab(), false);
            fr.slab(r, 5, BACK_WALL + 1, TILES.slab(), false);
        }
        // Guest floor above the common room
        for (int r = 1; r <= w - 2; r++) {
            for (int d = FACE; d <= BACK_WALL; d++) {
                boolean rEdge = r == 1 || r == w - 2;
                boolean dEdge = d == FACE || d == BACK_WALL;
                fr.set(r, 5, d, rEdge || dEdge ? POST : Material.SPRUCE_PLANKS);
                if (rEdge || dEdge) {
                    fr.fill(r, r, 6, 7, d, d, rEdge && dEdge ? POST : PLASTER);
                    fr.set(r, 8, d, POST);
                }
            }
        }
        for (int r = 3; r <= w - 4; r += 3) {
            fr.fence(r, 7, FACE, LATTICE);
            fr.fence(r, 7, BACK_WALL, LATTICE);
        }
        fr.roof(true, 0, w - 1, FACE - 1, BACK_WALL + 1, 9, () -> TILES, PLASTER);
        // Ladder up the right hand wall
        for (int h = 1; h <= 5; h++) {
            fr.facing(w - 3, h, 8, Material.LADDER, LEFT);
        }
        for (int r = 2; r <= 6; r += 2) {
            fr.bed(r, 6, 7, Material.RED_BED, BACK);
        }
        fr.fill(2, w - 3, 8, 8, 5, 5, POST);
        fr.lantern(3, 7, 5, true);
        fr.lantern(w - 4, 7, 5, true);

        for (int r = 2; r <= 5; r++) {
            fr.facing(r, 1, 7, Material.BARREL, FRONT);
        }
        table(fr, 4, 4);
        table(fr, w - 5, 4);
        fr.chest(2, 1, 8, FRONT,
                rand.nextBoolean() ? TerraLootTable.VILLAGE_TAIGA_HOUSE : TerraLootTable.VILLAGE_PLAINS_HOUSE);
        fr.villager(3, 1, 8);
        fr.villager(w - 4, 6, 4);
    }

    static void workshop(MiddleFrame fr, Random rand) {
        hall(fr, true);
        int w = fr.width;
        boolean silk = rand.nextBoolean();
        fr.facing(2, 1, 4, silk ? Material.LOOM : Material.CARTOGRAPHY_TABLE, RIGHT);
        fr.facing(2, 1, 6, silk ? Material.LOOM : Material.CARTOGRAPHY_TABLE, RIGHT);
        if (!silk) {
            fr.data(w - 3, 1, 4, "minecraft:water_cauldron[level=3]");
        }
        // Finished sheets or bolts hung to dry
        for (int r = 4; r <= w - 5; r += 2) {
            fr.fence(r, 3, 7, LATTICE);
            fr.set(r, 2, 7, silk && r % 4 == 0 ? Material.PINK_WOOL : Material.WHITE_WOOL);
        }
        fr.fill(2, w - 3, 4, 4, 7, 7, POST);
        for (int r = 2; r <= 4; r++) {
            fr.facing(r, 1, 8, Material.BARREL, FRONT);
        }
        fr.chest(5, 1, 8, FRONT, silk ? TerraLootTable.VILLAGE_SHEPHERD : TerraLootTable.VILLAGE_CARTOGRAPHER);
        fr.bed(w - 3, 1, 7, Material.RED_BED, BACK);
        fr.villager(3, 1, 4);
        fr.villager(3, 1, 6);
    }

    static void dyeWorks(MiddleFrame fr, Random rand) {
        int w = fr.width;
        Material[] dyes = {Material.RED_WOOL, Material.BLUE_WOOL, Material.YELLOW_WOOL, Material.GREEN_WOOL};
        // Vats in the front yard
        for (int r = 2; r <= w - 4; r += 3) {
            Material rim = rand.nextBoolean() ? Material.TERRACOTTA : Material.BRICKS;
            fr.fill(r - 1, r + 1, 1, 1, 2, 4, rim);
            fr.fill(r, r, 0, 1, 3, 3, Material.WATER);
            fr.set(r, -1, 3, rim);
        }
        // Tall racks of hanging cloth behind them
        int last = Math.min(fr.depth - 2, 10);
        for (int d = 7; d <= last; d += 3) {
            for (int r : new int[] {1, w - 2}) {
                fr.fill(r, r, 1, 4, d, d, POST);
            }
            fr.fill(2, w - 3, 4, 4, d, d, POST);
            for (int r = 2; r <= w - 3; r += 2) {
                fr.fill(r, r, 2, 3, d, d, dyes[rand.nextInt(dyes.length)]);
            }
        }
        fr.set(1, 1, 5, Material.LOOM);
        fr.set(w - 2, 1, 5, Material.CAULDRON);
        fr.facing(w - 2, 1, 6, Material.BARREL, BlockFace.UP);
        fr.chest(1, 1, 6, RIGHT, TerraLootTable.VILLAGE_SHEPHERD);
        lamp(fr, 0, 0);
        lamp(fr, w - 1, 0);
        fr.villager(3, 1, 5);
        fr.villager(w - 4, 1, 5);
    }

    static void granary(MiddleFrame fr, Random rand) {
        hall(fr, true);
        int w = fr.width;
        for (int r = 2; r <= w - 3; r++) {
            if (Math.abs(r - w / 2) < 2) {
                continue;
            }
            for (int d = 6; d <= 8; d++) {
                int high = 1 + rand.nextInt(3);
                Material store = rand.nextBoolean() ? Material.HAY_BLOCK : Material.BARREL;
                fr.fill(r, r, 1, high, d, d, store);
            }
        }
        fr.set(2, 1, 3, Material.COMPOSTER);
        fr.set(w - 3, 1, 3, Material.COMPOSTER);
        fr.chest(w / 2, 1, 8, FRONT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
        fr.villager(3, 1, 4);
        fr.villager(w - 4, 1, 4);
    }

    static void school(MiddleFrame fr, Random rand) {
        hall(fr, true);
        int w = fr.width;
        for (int r = 2; r <= w - 3; r++) {
            fr.fill(r, r, 1, 2 + rand.nextInt(2), 8, 8, Material.BOOKSHELF);
        }
        // Rows of writing desks facing the teacher
        for (int r = 3; r <= w - 4; r += 2) {
            for (int d = 3; d <= 5; d += 2) {
                if (Math.abs(r - w / 2) > 1) {
                    fr.slab(r, 1, d, Material.SPRUCE_SLAB, true);
                }
            }
        }
        fr.facing(w / 2, 1, 7, Material.LECTERN, FRONT);
        fr.set(2, 1, 7, Material.CARTOGRAPHY_TABLE);
        fr.chest(w - 3, 1, 7, FRONT, TerraLootTable.VILLAGE_CARTOGRAPHER);
        fr.villager(w / 2 - 2, 1, 7);
        fr.villager(w / 2 + 2, 1, 4);
    }

    static void pottery(MiddleFrame fr, Random rand) {
        hall(fr, true);
        int w = fr.width;
        // Brick kiln in the back corner
        fr.fill(2, 4, 1, 3, 7, 8, Material.BRICKS);
        fr.facing(3, 1, 7, Material.BLAST_FURNACE, FRONT);
        fr.set(2, 1, 5, Material.STONECUTTER);
        fr.set(2, 1, 4, Material.CLAY);
        for (int r = 6; r <= w - 3; r++) {
            fr.slab(r, 1, 8, Material.SPRUCE_SLAB, true);
            if (rand.nextBoolean()) {
                fr.set(r, 2, 8, rand.nextBoolean() ? Material.DECORATED_POT : Material.FLOWER_POT);
            }
        }
        fr.chest(w - 3, 1, 6, LEFT, TerraLootTable.VILLAGE_MASON);
        fr.bed(w - 3, 1, 3, Material.RED_BED, BACK);
        fr.villager(4, 1, 5);
        fr.villager(w - 5, 1, 6);
    }

    static void bathhouse(MiddleFrame fr, Random rand) {
        hall(fr, true);
        int w = fr.width;
        // Sunken pool in a stone rim
        fr.fill(3, w - 4, -1, 0, 4, 8, Material.SMOOTH_STONE);
        fr.fill(4, w - 5, 0, 0, 5, 7, Material.WATER);
        for (int d = 4; d <= 7; d += 3) {
            fr.facing(2, 1, d, Material.BARREL, BlockFace.UP);
            fr.set(w - 3, 1, d, rand.nextBoolean() ? Material.WHITE_CARPET : Material.LIGHT_BLUE_CARPET);
        }
        fr.facing(2, 1, 8, Material.SMOKER, RIGHT);
        fr.chest(w - 3, 1, 8, LEFT, TerraLootTable.VILLAGE_FISHER);
        fr.villager(2, 1, 3);
        fr.villager(w - 3, 1, 5);
    }
}

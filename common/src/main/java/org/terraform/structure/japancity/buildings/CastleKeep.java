package org.terraform.structure.japancity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.japancity.buildings.JapanFrame.*;

/**
 * The tenshu on its stone base, ringed by a moat with a bridge at the front
 */
public final class CastleKeep {
    // Where the stone base and the first storey stand, counted from the plot edge
    private static final int BASE = 6;
    private static final int STOREY = 9;
    private static final int BASE_HEIGHT = 4;

    private CastleKeep() {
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
        fr.ground(Material.GRAVEL, 40);
        if (fr.width < 31 || fr.depth < 31) {
            fr.pine(fr.width / 2, fr.depth / 2);
            return;
        }
        Tiles tiles = rand.nextBoolean() ? DARK : GREY;
        moat(fr);
        bridge(fr);
        stoneBase(fr, rand);
        stairway(fr);
        storeys(fr, rand, tiles);
        court(fr, rand);
        fr.finish();
    }

    // Still water in a stone lined trench, three wide and two deep
    private static void moat(JapanFrame fr) {
        for (int r = 0; r < fr.width; r++) {
            for (int d = 0; d < fr.depth; d++) {
                int ring = Math.min(Math.min(r, fr.width - 1 - r), Math.min(d, fr.depth - 1 - d));
                if (ring > 4) {
                    continue;
                }
                if (ring == 0 || ring == 4) {
                    fr.fill(r, r, -3, 0, d, d, Material.STONE_BRICKS);
                }
                else {
                    fr.set(r, -3, d, Material.STONE);
                    fr.fill(r, r, -2, -1, d, d, Material.WATER);
                    fr.set(r, 0, d, Material.AIR);
                }
            }
        }
    }

    private static void bridge(JapanFrame fr) {
        int mid = fr.width / 2;
        fr.fill(mid - 2, mid + 2, 0, 0, 0, 4, FLOOR);
        for (int d = 0; d <= 4; d++) {
            fr.joined(mid - 2, 1, d, LATTICE);
            fr.joined(mid + 2, 1, d, LATTICE);
        }
        for (int side : new int[] {mid - 2, mid + 2}) {
            fr.joined(side, 2, 0, LATTICE);
            fr.lantern(side, 3, 0, false);
            fr.joined(side, 2, 4, LATTICE);
            fr.lantern(side, 3, 4, false);
        }
    }

    // Sloping ishigaki of mixed stone, stepping in half way up
    private static void stoneBase(JapanFrame fr, Random rand) {
        Material[] stone = {Material.COBBLESTONE, Material.STONE, Material.ANDESITE, Material.MOSSY_COBBLESTONE};
        for (int h = 1; h <= BASE_HEIGHT; h++) {
            int inset = BASE + (h - 1) / 2;
            for (int r = inset; r < fr.width - inset; r++) {
                for (int d = inset; d < fr.depth - inset; d++) {
                    fr.set(r, h, d, stone[rand.nextInt(stone.length)]);
                }
            }
        }
    }

    private static void stairway(JapanFrame fr) {
        int mid = fr.width / 2;
        for (int step = 0; step < BASE_HEIGHT; step++) {
            int d = BASE - 1 + step;
            for (int r = mid - 1; r <= mid + 1; r++) {
                fr.fill(r, r, 1, step, d, d, Material.COBBLESTONE);
                fr.stair(r, step + 1, d, Material.STONE_BRICK_STAIRS, BACK);
                fr.fill(r, r, step + 2, step + 4, d, d, Material.AIR);
            }
        }
    }

    private static void storeys(JapanFrame fr, Random rand, Tiles tiles) {
        int mid = fr.width / 2;
        int pillar = fr.depth / 2;
        int span = Math.min(fr.width, fr.depth) - STOREY * 2;
        int count = Math.min(5, (span - 1) / 4);
        int floor = BASE_HEIGHT;

        for (int i = 0; i < count; i++) {
            int r0 = STOREY + i * 2;
            int r1 = fr.width - 1 - r0;
            int d0 = STOREY + i * 2;
            int d1 = fr.depth - 1 - d0;
            fr.fill(r0, r1, floor, floor, d0, d1, FLOOR);
            fr.walls(r0, r1, d0, d1, floor + 1, floor + 4);
            if (i > 0) {
                // Top rung of the ladder from the floor below
                fr.set(mid, floor, pillar, TIMBER);
                fr.facing(mid, floor, pillar - 1, Material.LADDER, FRONT);
            }
            boolean top = i == count - 1;
            fr.hipRoof(r0 - 1, r1 + 1, d0 - 1, d1 + 1, floor + 5, tiles, top ? 99 : 2);

            // Pillar carrying the ladder up through every floor
            fr.fill(mid, mid, floor + 1, floor + 4, pillar, pillar, TIMBER);
            if (!top) {
                fr.fill(mid, mid, floor + 5, floor + 5, pillar, pillar, TIMBER);
                for (int h = floor + 1; h <= floor + 5; h++) {
                    fr.facing(mid, h, pillar - 1, Material.LADDER, FRONT);
                }
                // A small gable over the middle of the front eave
                for (int r = mid - 1; r <= mid + 1; r++) {
                    fr.set(r, floor + 6, d0, PLASTER);
                }
                fr.stair(mid - 1, floor + 7, d0, tiles.stairs(), RIGHT);
                fr.set(mid, floor + 7, d0, tiles.block());
                fr.slab(mid, floor + 8, d0, tiles.slab(), false);
                fr.stair(mid + 1, floor + 7, d0, tiles.stairs(), LEFT);
            }

            fr.lantern(r0 + 1, floor + 1, d0 + 1, false);
            fr.lantern(r1 - 1, floor + 1, d1 - 1, false);
            if (i == 0) {
                fr.door(mid, floor + 1, d0, Material.DARK_OAK_DOOR, BACK);
                fr.lantern(mid - 1, floor + 3, d0 - 1, true);
                fr.lantern(mid + 1, floor + 3, d0 - 1, true);
                fr.set(mid - 1, floor + 4, d0 - 1, TIMBER);
                fr.set(mid + 1, floor + 4, d0 - 1, TIMBER);
                fr.chest(r0 + 1, floor + 1, d1 - 1, FRONT, TerraLootTable.VILLAGE_ARMORER);
                fr.set(r1 - 1, floor + 1, d0 + 1, Material.SMITHING_TABLE);
            }
            else if (rand.nextBoolean()) {
                fr.chest(r0 + 1, floor + 1, d1 - 1, FRONT, TerraLootTable.VILLAGE_WEAPONSMITH);
            }
            else {
                fr.set(r0 + 1, floor + 1, d1 - 1, Material.BOOKSHELF);
            }
            floor += 5;
        }

        // Finials at both ends of the top ridge
        int r0 = STOREY + (count - 1) * 2 - 1;
        int r1 = fr.width - 1 - r0;
        int d1 = fr.depth - 1 - r0;
        int half = Math.min(r1 - r0, d1 - r0) / 2;
        int y = floor + half;
        if (r1 - r0 >= d1 - r0) {
            fr.set(r0 + half, y, fr.depth / 2, Material.GOLD_BLOCK);
            fr.set(r1 - half, y, fr.depth / 2, Material.GOLD_BLOCK);
        }
        else {
            fr.set(mid, y, r0 + half, Material.GOLD_BLOCK);
            fr.set(mid, y, d1 - half, Material.GOLD_BLOCK);
        }
    }

    // Pines and lanterns on the strip between moat and base
    private static void court(JapanFrame fr, Random rand) {
        int far = fr.depth - 6;
        fr.pine(5, far);
        fr.pine(fr.width - 6, far);
        fr.tree(5, 5, 1 + rand.nextInt(2));
        fr.tree(fr.width - 6, 5, 1 + rand.nextInt(2));
        fr.stoneLantern(fr.width / 2 - 3, 5);
        fr.stoneLantern(fr.width / 2 + 3, 5);
    }
}

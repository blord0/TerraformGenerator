package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;

import java.util.Random;

import static org.terraform.structure.chinacity.buildings.RichFrame.BACK;
import static org.terraform.structure.chinacity.buildings.RichFrame.FRONT;
import static org.terraform.structure.chinacity.buildings.RichFrame.LEFT;
import static org.terraform.structure.chinacity.buildings.RichFrame.RIGHT;
import static org.terraform.structure.chinacity.buildings.RichWorks.LATTICE;
import static org.terraform.structure.chinacity.buildings.RichWorks.POST;

/**
 * Places of leisure in the richer streets. Each fills a plot whose ground, outer
 * wall and gate are already standing, and expects it to be 22 blocks or more.
 */
enum RichLeisure {
    TEAHOUSE {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int w = fr.width;
            int d = fr.depth;
            int u0 = 4;
            int u1 = w - 5;
            int v0 = d - 12;
            int v1 = d - 5;
            int mid = (w - 1) / 2;
            RichWorks.hall(fr, u0, u1, v0, v1, 1, 5, 2, tiles, Material.SPRUCE_PLANKS, false);
            // Counter along the back, brewing at one end of it
            for (int u = mid - 3; u <= mid + 3; u++) {
                fr.facing(u, 2, v1 - 2, Material.BARREL, FRONT);
            }
            fr.set(mid - 2, 3, v1 - 2, Material.FLOWER_POT);
            fr.set(mid + 2, 3, v1 - 2, Material.CAKE);
            fr.set(mid, 2, v1 - 1, Material.BREWING_STAND);
            fr.facing(mid + 2, 2, v1 - 1, Material.SMOKER, FRONT);
            fr.set(mid - 2, 2, v1 - 1, Material.CAULDRON);
            for (int u : new int[] {u0 + 2, u1 - 2}) {
                RichWorks.table(fr, u, 2, v0 + 2);
            }
            fr.bed(u0 + 1, 2, v1 - 1, Material.RED_BED, FRONT);
            fr.bed(u1 - 1, 2, v1 - 1, Material.RED_BED, FRONT);
            fr.chest(u0 + 2, 2, v1 - 1, FRONT, TerraLootTable.VILLAGE_BUTCHER);
            fr.chest(u1 - 2, 2, v1 - 1, FRONT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
            // Tea pavilions in the front court
            RichWorks.pavilion(fr, 5, 7, 0, tiles);
            RichWorks.pavilion(fr, w - 6, 7, 0, tiles);
            fr.spawn(mid, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid - 2, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid, 1, 6, EntityType.VILLAGER);
        }
    },
    OPERA_STAGE {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int w = fr.width;
            int d = fr.depth;
            int mid = (w - 1) / 2;
            int u0 = mid - 7;
            int u1 = mid + 7;
            int v0 = d - 11;
            int v1 = d - 4;
            fr.fill(u0, u1, 1, 2, v0, v1, Material.STONE_BRICKS);
            fr.fill(u0, u1, 2, 2, v0, v1, Material.CHERRY_PLANKS);
            fr.fill(u0, u1, 2, 2, v0, v0, Material.SMOOTH_QUARTZ);
            for (int u : new int[] {u0, u0 + 4, u1 - 4, u1}) {
                fr.fill(u, u, 3, 7, v0, v0, POST);
                fr.fill(u, u, 3, 7, v1, v1, POST);
            }
            fr.fill(u0, u1, 7, 7, v0, v0, POST);
            fr.fill(u0, u1, 7, 7, v1, v1, POST);
            fr.fill(u0, u0, 7, 7, v0, v1, POST);
            fr.fill(u1, u1, 7, 7, v0, v1, POST);
            fr.fill(u0, u1, 3, 6, v1, v1, RichWorks.PLASTER);
            // Painted screen with an entrance at either end, dressing room behind
            fr.fill(u0 + 1, u1 - 1, 3, 6, v1 - 3, v1 - 3, Material.STRIPPED_MANGROVE_WOOD);
            fr.fill(u0 + 2, u0 + 3, 3, 4, v1 - 3, v1 - 3, Material.AIR);
            fr.fill(u1 - 3, u1 - 2, 3, 4, v1 - 3, v1 - 3, Material.AIR);
            RichWorks.roof(fr, u0 - 2, u1 + 2, v0 - 2, v1 + 2, 8, 99, tiles);
            // Close in the sides of the dressing room, and the wall up to the roof
            fr.fill(u0, u0, 3, 6, v1 - 3, v1, RichWorks.PLASTER);
            fr.fill(u1, u1, 3, 6, v1 - 3, v1, RichWorks.PLASTER);
            fr.fill(u0, u0, 8, 8, v1 - 3, v1, RichWorks.PLASTER);
            fr.fill(u1, u1, 8, 8, v1 - 3, v1, RichWorks.PLASTER);
            fr.fill(u0, u1, 8, 8, v1, v1, RichWorks.PLASTER);
            for (int u = u0 + 2; u <= u1 - 2; u += 5) {
                fr.lantern(u, 6, v0, true);
            }
            fr.fill(u0 + 1, u1 - 1, 7, 7, v1 - 2, v1 - 2, POST);
            fr.lantern(mid, 6, v1 - 2, true);
            // Steps at the sides of the stage
            for (int v = v0 + 1; v <= v0 + 2; v++) {
                fr.stair(u0 - 2, 1, v, Material.SMOOTH_QUARTZ_STAIRS, RIGHT);
                fr.set(u0 - 1, 1, v, Material.STONE_BRICKS);
                fr.stair(u0 - 1, 2, v, Material.SMOOTH_QUARTZ_STAIRS, RIGHT);
            }
            fr.bed(u0 + 1, 3, v1 - 1, Material.RED_BED, RIGHT);
            fr.bed(u1 - 1, 3, v1 - 1, Material.RED_BED, LEFT);
            fr.chest(mid - 1, 3, v1 - 1, FRONT, TerraLootTable.VILLAGE_SHEPHERD);
            fr.chest(mid + 1, 3, v1 - 1, FRONT, TerraLootTable.DESERT_PYRAMID);
            fr.facing(mid - 3, 3, v1 - 1, Material.LOOM, FRONT);
            fr.set(mid + 3, 3, v1 - 1, Material.NOTE_BLOCK);

            // Rows of benches either side of the aisle, and tables for the well off
            for (int v = 5; v <= v0 - 4; v += 2) {
                for (int u = u0; u <= u1; u++) {
                    if (Math.abs(u - mid) > 1) {
                        fr.stair(u, 1, v, Material.DARK_OAK_STAIRS, FRONT);
                    }
                }
            }
            fr.fill(mid - 1, mid + 1, 0, 0, 4, v0 - 1, Material.RED_TERRACOTTA);
            for (int v = 5; v <= v0 - 2; v += 6) {
                RichWorks.lamp(fr, 2, 0, v);
                RichWorks.lamp(fr, w - 3, 0, v);
            }
            fr.spawn(mid - 3, 3, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid + 3, 3, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid - 3, 1, 7, EntityType.VILLAGER);
            fr.spawn(mid + 3, 1, 7, EntityType.VILLAGER);
        }
    },
    SCHOLAR_GARDEN {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int w = fr.width;
            int d = fr.depth;
            int mid = (w - 1) / 2;
            int back = d - 13;
            RichWorks.garden(fr, w - 5, w - 2, 2, d - 3, rand);
            RichWorks.garden(fr, 5, mid - 7, 2, 4, rand);
            RichWorks.pond(fr, 5, w - 7, 6, back, rand);
            // Zigzag walkway over the water
            int turn = (6 + back) / 2;
            fr.fill(mid, mid, 0, 0, 4, turn, Material.SMOOTH_QUARTZ);
            fr.fill(mid - 3, mid, 0, 0, turn, turn, Material.SMOOTH_QUARTZ);
            fr.fill(mid - 3, mid - 3, 0, 0, turn, back + 1, Material.SMOOTH_QUARTZ);
            if (w >= 28 && d >= 28) {
                RichWorks.pavilion(fr, mid + 5, turn, 0, tiles);
                fr.fill(mid + 1, mid + 2, 0, 0, turn, turn, Material.SMOOTH_QUARTZ);
            }
            // Covered walk down one side
            for (int v = 3; v <= back; v++) {
                if ((v - 3) % 4 == 0) {
                    fr.fill(1, 1, 1, 3, v, v, POST);
                    fr.fill(3, 3, 1, 3, v, v, POST);
                    fr.fill(2, 2, 4, 4, v, v, POST);
                    fr.lantern(2, 3, v, true);
                }
                fr.slab(1, 4, v, tiles.slab, false);
                fr.slab(3, 4, v, tiles.slab, false);
                if ((v - 3) % 4 != 0) {
                    fr.set(2, 4, v, tiles.block);
                    fr.fence(1, 1, v, LATTICE);
                }
            }
            // The study at the back
            int v0 = d - 9;
            int v1 = d - 4;
            RichWorks.hall(fr, 5, w - 6, v0, v1, 1, 5, 2, tiles, Material.DARK_OAK_PLANKS, false);
            for (int u = 7; u <= 10; u++) {
                fr.fill(u, u, 2, 4, v1 - 1, v1 - 1, Material.BOOKSHELF);
            }
            fr.facing(6, 2, v0 + 2, Material.LECTERN, RIGHT);
            fr.set(8, 2, v0 + 2, Material.CARTOGRAPHY_TABLE);
            RichWorks.table(fr, w - 9, 2, v0 + 2);
            fr.bed(w - 7, 2, v1 - 1, Material.RED_BED, FRONT);
            fr.bed(w - 9, 2, v1 - 1, Material.RED_BED, FRONT);
            fr.chest(12, 2, v1 - 1, FRONT, TerraLootTable.STRONGHOLD_LIBRARY);
            fr.chest(6, 2, v1 - 1, FRONT, TerraLootTable.VILLAGE_CARTOGRAPHER);
            fr.spawn(9, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(w - 11, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid, 1, 4, EntityType.CAT);
        }
    },
    BATHHOUSE {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int w = fr.width;
            int d = fr.depth;
            int mid = (w - 1) / 2;
            int u0 = 3;
            int u1 = w - 4;
            int v0 = 8;
            int v1 = d - 5;
            RichWorks.hall(fr, u0, u1, v0, v1, 2, 5, 2, tiles, Material.POLISHED_DIORITE, false);
            // Two pools sunk into the platform, lit from below
            int poolEnd = v1 - 5;
            for (int u = u0 + 2; u <= u1 - 2; u++) {
                if (Math.abs(u - mid) <= 1) {
                    continue;
                }
                for (int v = v0 + 3; v <= poolEnd; v++) {
                    fr.set(u, 0, v, Material.SMOOTH_QUARTZ);
                    fr.set(u, 1, v, (u + v) % 4 == 0 ? Material.SEA_LANTERN : Material.PRISMARINE_BRICKS);
                    fr.set(u, 2, v, Material.WATER);
                }
            }
            fr.fill(mid, mid, 3, 4, v0 + 3, poolEnd, Material.STRIPPED_CHERRY_WOOD);
            // Changing benches, linen and the boiler room at the back
            fr.fill(u0 + 1, u1 - 1, 3, 4, v1 - 3, v1 - 3, Material.DARK_OAK_PLANKS);
            fr.fill(mid - 1, mid + 1, 3, 4, v1 - 3, v1 - 3, Material.AIR);
            for (int u = u0 + 1; u <= u0 + 4; u++) {
                fr.stair(u, 3, v1 - 4, Material.DARK_OAK_STAIRS, BACK);
                fr.stair(u1 - (u - u0), 3, v1 - 4, Material.DARK_OAK_STAIRS, BACK);
            }
            fr.facing(mid - 1, 3, v1 - 1, Material.BLAST_FURNACE, FRONT);
            fr.set(mid, 3, v1 - 1, Material.CAULDRON);
            fr.facing(mid + 1, 3, v1 - 1, Material.SMOKER, FRONT);
            fr.bed(u0 + 1, 3, v1 - 1, Material.RED_BED, FRONT);
            fr.bed(u1 - 1, 3, v1 - 1, Material.RED_BED, FRONT);
            fr.chest(u0 + 3, 3, v1 - 1, FRONT, TerraLootTable.VILLAGE_TANNERY);
            fr.chest(u1 - 3, 3, v1 - 1, FRONT, TerraLootTable.SHIPWRECK_TREASURE);
            fr.set(u0 + 1, 3, v0 + 1, Material.DECORATED_POT);
            fr.set(u1 - 1, 3, v0 + 1, Material.DECORATED_POT);
            for (int u : new int[] {3, w - 4}) {
                RichWorks.lamp(fr, u, 0, 4);
            }
            fr.spawn(mid - 2, 3, v0 + 1, EntityType.VILLAGER);
            fr.spawn(mid + 2, 3, v0 + 1, EntityType.VILLAGER);
            fr.spawn(mid, 3, v1 - 2, EntityType.VILLAGER);
        }
    },
    GAMES_COURT {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int w = fr.width;
            int d = fr.depth;
            int mid = (w - 1) / 2;
            // Archery lanes down the left, shot from under a canopy
            int end = d - 3;
            fr.fill(2, mid - 2, 0, 0, 8, end, Material.GRASS_BLOCK);
            fr.fill(2, mid - 2, 1, 4, d - 2, d - 2, Material.HAY_BLOCK);
            for (int u = 3; u <= mid - 3; u += 3) {
                fr.fill(u, u, 1, 1, end, end, Material.HAY_BLOCK);
                fr.set(u, 2, end, Material.TARGET);
                for (int v = 8; v < end; v++) {
                    fr.fence(u + 1, 1, v, Material.OAK_FENCE);
                }
            }
            for (int u = 2; u <= mid - 2; u++) {
                fr.slab(u, 4, 5, tiles.slab, false);
                fr.set(u, 4, 6, tiles.block);
                fr.slab(u, 4, 7, tiles.slab, false);
            }
            fr.fill(2, 2, 1, 3, 6, 6, POST);
            fr.fill(mid - 2, mid - 2, 1, 3, 6, 6, POST);
            fr.lantern(mid / 2, 3, 6, true);
            fr.set(3, 1, 5, Material.FLETCHING_TABLE);
            fr.chest(4, 1, 5, BACK, TerraLootTable.VILLAGE_FLETCHER);

            // A great game board on the right, with pieces left mid game
            int u0 = mid + 3;
            int u1 = Math.min(w - 3, u0 + 8);
            for (int u = u0; u <= u1; u++) {
                for (int v = 5; v <= 12; v++) {
                    fr.set(u, 0, v, (u + v) % 2 == 0 ? Material.SMOOTH_QUARTZ : Material.SPRUCE_PLANKS);
                    if (rand.nextInt(6) == 0) {
                        fr.set(u, 1, v, rand.nextBoolean()
                                        ? Material.POLISHED_BLACKSTONE_PRESSURE_PLATE
                                        : Material.BIRCH_PRESSURE_PLATE);
                    }
                }
            }
            // Clubhouse behind the board
            int h0 = d - 9;
            int h1 = d - 4;
            int hu = w - 3;
            int door = (u0 + hu) / 2;
            fr.fill(u0, hu, 0, 0, h0, h1, Material.CHERRY_PLANKS);
            RichWorks.walls(fr, u0, hu, h0, h1, 1, 4);
            fr.fill(door, door, 1, 2, h0, h0, Material.AIR);
            fr.door(door, 1, h0, Material.MANGROVE_DOOR, BACK);
            RichWorks.roof(fr, u0 - 1, hu + 1, h0 - 1, h1 + 1, 5, 99, tiles);
            RichWorks.eaves(fr, u0, hu, h0, h1, 5, 5);
            fr.fill(u0 + 1, hu - 1, 4, 4, h0 + 2, h0 + 2, POST);
            fr.lantern(door, 3, h0 + 2, true);
            RichWorks.table(fr, u0 + 2, 1, h0 + 2);
            fr.bed(u0 + 1, 1, h1 - 1, Material.RED_BED, RIGHT);
            fr.bed(hu - 1, 1, h1 - 1, Material.RED_BED, LEFT);
            fr.chest(hu - 1, 1, h0 + 1, LEFT, TerraLootTable.SIMPLE_DUNGEON);
            fr.spawn(5, 1, 7, EntityType.VILLAGER);
            fr.spawn(door, 1, h0 + 1, EntityType.VILLAGER);
            fr.spawn(u0 + 2, 1, 8, EntityType.VILLAGER);
        }
    };

    abstract void build(@NotNull RichFrame fr, @NotNull Random rand, @NotNull RichWorks.Tiles tiles);
}

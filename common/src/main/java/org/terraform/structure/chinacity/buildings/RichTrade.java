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
import static org.terraform.structure.chinacity.buildings.RichWorks.POST;

/**
 * The grander shops and gathering places. Like the leisure venues, each fills a
 * plot whose ground, outer wall and gate are already standing.
 */
enum RichTrade {
    COVERED_MARKET {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int u0 = 3;
            int u1 = fr.width - 4;
            int v0 = 7;
            int v1 = fr.depth - 4;
            int mid = (fr.width - 1) / 2;
            fr.fill(u0, u1, 0, 0, v0, v1, Material.POLISHED_DIORITE);
            for (int u = u0; u <= u1; u++) {
                for (int v = v0; v <= v1; v++) {
                    boolean side = u == u0 || u == u1;
                    boolean end = v == v0 || v == v1;
                    if (!side && !end) {
                        continue;
                    }
                    fr.set(u, 5, v, POST);
                    // A column every fourth block, leaving the entrance clear
                    boolean column = side ? (v - v0) % 4 == 0 || v == v1 : (u - u0) % 4 == 0;
                    if (column && Math.abs(u - mid) > 1) {
                        fr.fill(u, u, 1, 4, v, v, POST);
                    }
                }
            }
            RichWorks.roof(fr, u0 - 2, u1 + 2, v0 - 2, v1 + 2, 6, 99, tiles);
            for (int v = v0 + 4; v < v1; v += 5) {
                fr.fill(u0 + 1, u1 - 1, 5, 5, v, v, POST);
                for (int u = u0 + 3; u < u1; u += 5) {
                    fr.lantern(u, 4, v, true);
                }
            }
            // Stalls along both sides of the aisle
            Material[] goods = {Material.MELON, Material.PUMPKIN, Material.HAY_BLOCK, Material.CAKE,
                    Material.DECORATED_POT, Material.HONEYCOMB_BLOCK};
            Material[] jobs = {Material.BARREL, Material.SMOKER, Material.COMPOSTER, Material.FLETCHING_TABLE};
            int n = 0;
            for (int v = v0 + 2; v <= v1 - 6; v += 4) {
                for (int u : new int[] {u0 + 1, mid + 3}) {
                    int end = u == u0 + 1 ? mid - 3 : u1 - 1;
                    for (int x = u; x <= end; x++) {
                        fr.facing(x, 1, v, Material.BARREL, FRONT);
                        if ((x - u) % 2 == 0) {
                            fr.set(x, 2, v, goods[rand.nextInt(goods.length)]);
                        }
                    }
                    fr.facing(u, 1, v + 1, jobs[n++ % jobs.length], BACK);
                    fr.spawn(u + 2, 1, v + 1, EntityType.VILLAGER);
                    if (n >= 4) {
                        break;
                    }
                }
                if (n >= 4) {
                    break;
                }
            }
            // Store room across the back
            fr.fill(u0, u1, 1, 4, v1 - 3, v1 - 3, Material.DARK_OAK_PLANKS);
            fr.fill(mid - 1, mid + 1, 1, 3, v1 - 3, v1 - 3, Material.AIR);
            fr.fill(u0, u1, 1, 4, v1, v1, RichWorks.PLASTER);
            fr.fill(u0, u0, 1, 4, v1 - 3, v1, RichWorks.PLASTER);
            fr.fill(u1, u1, 1, 4, v1 - 3, v1, RichWorks.PLASTER);
            fr.bed(u0 + 1, 1, v1 - 1, Material.RED_BED, RIGHT);
            fr.bed(u1 - 1, 1, v1 - 1, Material.RED_BED, LEFT);
            fr.chest(mid - 3, 1, v1 - 1, FRONT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
            fr.chest(mid + 3, 1, v1 - 1, FRONT, TerraLootTable.SHIPWRECK_SUPPLY);
        }
    },
    SILK_AND_PORCELAIN {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int u0 = 4;
            int u1 = fr.width - 5;
            int v0 = fr.depth - 12;
            int v1 = fr.depth - 5;
            int mid = (fr.width - 1) / 2;
            RichWorks.hall(fr, u0, u1, v0, v1, 1, 5, 2, tiles, Material.CHERRY_PLANKS, true);
            Material[] silks = {Material.RED_WOOL, Material.YELLOW_WOOL, Material.PINK_WOOL,
                    Material.LIGHT_BLUE_WOOL, Material.LIME_WOOL, Material.PURPLE_WOOL};
            // Bolts of silk on the left, porcelain on the right
            for (int u = u0 + 1; u <= mid - 3; u++) {
                fr.set(u, 2, v1 - 1, silks[rand.nextInt(silks.length)]);
                fr.set(u, 3, v1 - 1, silks[rand.nextInt(silks.length)]);
            }
            for (int u = mid + 3; u <= u1 - 1; u++) {
                fr.set(u, 2, v1 - 1, u % 2 == 0 ? Material.BLUE_GLAZED_TERRACOTTA : Material.SMOOTH_QUARTZ);
                fr.set(u, 3, v1 - 1, Material.DECORATED_POT);
            }
            fr.facing(u0 + 1, 2, v0 + 2, Material.LOOM, RIGHT);
            fr.facing(u0 + 1, 2, v0 + 3, Material.LOOM, RIGHT);
            fr.facing(u1 - 1, 2, v0 + 2, Material.BLAST_FURNACE, LEFT);
            fr.fill(mid - 1, mid + 1, 2, 2, v0 + 2, v1 - 2, Material.RED_CARPET);
            fr.chest(mid - 1, 2, v1 - 1, FRONT, TerraLootTable.VILLAGE_SHEPHERD);
            fr.chest(mid + 1, 2, v1 - 1, FRONT, TerraLootTable.DESERT_PYRAMID);
            fr.bed(u0 + 1, 2, v1 - 3, Material.PINK_BED, RIGHT);
            fr.bed(u1 - 1, 2, v1 - 3, Material.LIGHT_BLUE_BED, LEFT);
            for (int u : new int[] {4, 7, fr.width - 8, fr.width - 5}) {
                fr.set(u, 1, 6, Material.CHISELED_QUARTZ_BLOCK);
                fr.set(u, 2, 6, Material.DECORATED_POT);
            }
            fr.spawn(mid - 3, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid + 3, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid, 1, 6, EntityType.VILLAGER);
        }
    },
    JEWELLER {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int u0 = 5;
            int u1 = fr.width - 6;
            int v0 = fr.depth - 13;
            int v1 = fr.depth - 4;
            int mid = (fr.width - 1) / 2;
            RichWorks.hall(fr, u0, u1, v0, v1, 1, 5, 2, tiles, Material.POLISHED_BLACKSTONE, false);
            // Display plinths
            Material[] gems = {Material.AMETHYST_CLUSTER, Material.DECORATED_POT, Material.LANTERN};
            for (int u = u0 + 2; u <= u1 - 2; u += 3) {
                if (Math.abs(u - mid) <= 1) {
                    continue;
                }
                fr.set(u, 2, v0 + 3, Material.CHISELED_QUARTZ_BLOCK);
                fr.set(u, 3, v0 + 3, gems[rand.nextInt(gems.length)]);
            }
            // Barred strong room
            for (int u = u0 + 1; u <= u1 - 1; u++) {
                if (u != mid) {
                    fr.fence(u, 2, v1 - 3, Material.IRON_BARS);
                    fr.fence(u, 3, v1 - 3, Material.IRON_BARS);
                }
            }
            fr.set(mid - 2, 2, v1 - 1, Material.GOLD_BLOCK);
            fr.set(mid + 2, 2, v1 - 1, Material.EMERALD_BLOCK);
            fr.chest(mid - 1, 2, v1 - 1, FRONT, TerraLootTable.BURIED_TREASURE);
            fr.chest(mid + 1, 2, v1 - 1, FRONT, TerraLootTable.SHIPWRECK_TREASURE);
            fr.facing(u0 + 1, 2, v0 + 1, Material.SMITHING_TABLE, RIGHT);
            fr.data(u1 - 1, 2, v0 + 1, "minecraft:grindstone[face=floor]");
            fr.bed(u0 + 1, 2, v1 - 2, Material.RED_BED, RIGHT);
            fr.bed(u1 - 1, 2, v1 - 2, Material.RED_BED, LEFT);
            RichWorks.garden(fr, 2, 7, 5, v0 - 4, rand);
            RichWorks.garden(fr, fr.width - 8, fr.width - 3, 5, v0 - 4, rand);
            fr.spawn(mid, 2, v0 + 1, EntityType.VILLAGER);
            fr.spawn(mid - 2, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid, 1, 5, EntityType.IRON_GOLEM);
        }
    },
    TEA_TOWER {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int cu = (fr.width - 1) / 2;
            int cv = fr.depth - 10;
            fr.fill(cu - 6, cu + 6, 0, 0, cv - 6, cv + 6, Material.SMOOTH_QUARTZ);
            int floor = 0;
            for (int half = 5; half >= 3; half--) {
                fr.fill(cu - half, cu + half, floor, floor, cv - half, cv + half, Material.CHERRY_PLANKS);
                RichWorks.walls(fr, cu - half, cu + half, cv - half, cv + half, floor + 1, floor + 4);
                if (half == 5) {
                    fr.fill(cu - 1, cu + 1, 1, 3, cv - half, cv - half, Material.AIR);
                }
                RichWorks.roof(fr, cu - half - 2, cu + half + 2, cv - half - 2, cv + half + 2, floor + 5,
                        half == 3 ? 99 : 3, tiles);
                RichWorks.eaves(fr, cu - half, cu + half, cv - half, cv + half, floor + 5, floor + 5);
                fr.lantern(cu - 2, floor + 4, cv - half, true);
                fr.lantern(cu + 2, floor + 4, cv - half, true);
                RichWorks.table(fr, cu - half + 2, floor + 1, cv - 1);
                fr.lantern(cu + half - 1, floor + 1, cv - half + 1, false);
                fr.spawn(cu, floor + 1, cv - 1, EntityType.VILLAGER);
                floor += 5;
            }
            // Ladder up a central post
            fr.fill(cu, cu, 1, 14, cv + 3, cv + 3, POST);
            for (int h = 1; h <= 11; h++) {
                fr.facing(cu, h, cv + 2, Material.LADDER, FRONT);
            }
            fr.facing(cu + 2, 1, cv + 4, Material.SMOKER, FRONT);
            fr.set(cu - 2, 1, cv + 4, Material.BREWING_STAND);
            fr.bed(cu + 3, 6, cv + 2, Material.RED_BED, FRONT);
            fr.bed(cu - 3, 6, cv + 2, Material.RED_BED, FRONT);
            fr.chest(cu + 3, 1, cv + 4, FRONT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
            fr.chest(cu + 2, 11, cv + 2, FRONT, TerraLootTable.SHIPWRECK_TREASURE);
            RichWorks.garden(fr, 2, cu - 8, 5, fr.depth - 3, rand);
            RichWorks.garden(fr, cu + 8, fr.width - 3, 5, fr.depth - 3, rand);
        }
    },
    LIBRARY {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int u0 = 3;
            int u1 = fr.width - 4;
            int v0 = fr.depth - 15;
            int v1 = fr.depth - 4;
            int mid = (fr.width - 1) / 2;
            RichWorks.hall(fr, u0, u1, v0, v1, 1, 6, 2, tiles, Material.DARK_OAK_PLANKS, false);
            for (int u = u0 + 2; u <= u1 - 2; u += 3) {
                if (Math.abs(u - mid) > 2) {
                    fr.fill(u, u, 2, 4, v0 + 3, v1 - 2, Material.BOOKSHELF);
                }
            }
            fr.fill(mid - 1, mid + 1, 2, 2, v0 + 2, v1 - 3, Material.GREEN_CARPET);
            fr.facing(mid - 2, 2, v0 + 2, Material.LECTERN, RIGHT);
            fr.facing(mid + 2, 2, v0 + 2, Material.LECTERN, LEFT);
            fr.set(mid - 2, 2, v1 - 1, Material.CARTOGRAPHY_TABLE);
            RichWorks.table(fr, mid, 2, v1 - 2);
            fr.bed(u0 + 1, 2, v1 - 1, Material.RED_BED, FRONT);
            fr.bed(u1 - 1, 2, v1 - 1, Material.RED_BED, FRONT);
            fr.chest(mid + 2, 2, v1 - 1, FRONT, TerraLootTable.STRONGHOLD_LIBRARY);
            fr.chest(mid - 1, 2, v1 - 1, FRONT, TerraLootTable.VILLAGE_CARTOGRAPHER);
            RichWorks.garden(fr, 2, mid - 5, 4, v0 - 4, rand);
            RichWorks.garden(fr, mid + 5, fr.width - 3, 4, v0 - 4, rand);
            fr.spawn(mid, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid - 1, 2, v0 + 4, EntityType.VILLAGER);
            fr.spawn(mid + 1, 2, v0 + 4, EntityType.VILLAGER);
        }
    },
    BANQUET_HALL {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int u0 = 3;
            int u1 = fr.width - 4;
            int v0 = 8;
            int v1 = fr.depth - 5;
            int mid = (fr.width - 1) / 2;
            RichWorks.hall(fr, u0, u1, v0, v1, 2, 6, 2, tiles, Material.MANGROVE_PLANKS, true);
            // Long tables with benches
            for (int u : new int[] {u0 + 4, u1 - 4}) {
                for (int v = v0 + 3; v <= v1 - 6; v++) {
                    fr.fence(u, 3, v, Material.DARK_OAK_FENCE);
                    fr.set(u, 4, v, v % 3 == 0 ? Material.CAKE : Material.DARK_OAK_PRESSURE_PLATE);
                    fr.stair(u - 1, 3, v, Material.DARK_OAK_STAIRS, LEFT);
                    fr.stair(u + 1, 3, v, Material.DARK_OAK_STAIRS, RIGHT);
                }
            }
            fr.fill(mid - 1, mid + 1, 3, 3, v0 + 2, v1 - 5, Material.RED_CARPET);
            // Kitchen behind a screen
            fr.fill(u0 + 1, u1 - 1, 3, 5, v1 - 3, v1 - 3, Material.STRIPPED_CHERRY_WOOD);
            fr.fill(mid - 1, mid + 1, 3, 4, v1 - 3, v1 - 3, Material.AIR);
            fr.facing(mid - 2, 3, v1 - 1, Material.SMOKER, FRONT);
            fr.facing(mid - 1, 3, v1 - 1, Material.SMOKER, FRONT);
            fr.set(mid, 3, v1 - 1, Material.CAULDRON);
            fr.facing(mid + 1, 3, v1 - 1, Material.BARREL, FRONT);
            fr.bed(u0 + 1, 3, v1 - 1, Material.RED_BED, FRONT);
            fr.bed(u1 - 1, 3, v1 - 1, Material.RED_BED, FRONT);
            fr.chest(u0 + 3, 3, v1 - 1, FRONT, TerraLootTable.VILLAGE_BUTCHER);
            fr.chest(u1 - 3, 3, v1 - 1, FRONT, TerraLootTable.SIMPLE_DUNGEON);
            for (int u : new int[] {3, fr.width - 4}) {
                RichWorks.lamp(fr, u, 0, 4);
            }
            fr.spawn(mid, 3, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid - 2, 3, v0 + 3, EntityType.VILLAGER);
            fr.spawn(mid + 2, 3, v0 + 3, EntityType.VILLAGER);
            fr.spawn(mid, 3, v1 - 2, EntityType.VILLAGER);
        }
    },
    APOTHECARY {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int u0 = 4;
            int u1 = fr.width - 5;
            int v0 = fr.depth - 11;
            int v1 = fr.depth - 4;
            int mid = (fr.width - 1) / 2;
            RichWorks.hall(fr, u0, u1, v0, v1, 1, 5, 2, tiles, Material.SPRUCE_PLANKS, false);
            // Walls of little drawers behind the counter
            for (int u = u0 + 1; u <= u1 - 1; u++) {
                fr.facing(u, 2, v1 - 1, Material.BARREL, FRONT);
                fr.facing(u, 3, v1 - 1, Material.BARREL, FRONT);
                if (Math.abs(u - mid) > 1) {
                    fr.facing(u, 2, v1 - 3, Material.BARREL, FRONT);
                }
            }
            fr.set(mid - 3, 3, v1 - 3, Material.BREWING_STAND);
            fr.set(mid + 3, 3, v1 - 3, Material.FLOWER_POT);
            fr.set(u0 + 1, 2, v0 + 1, Material.CAULDRON);
            fr.bed(u1 - 1, 2, v0 + 1, Material.RED_BED, LEFT);
            fr.chest(u0 + 1, 2, v0 + 2, RIGHT, TerraLootTable.VILLAGE_TEMPLE);
            fr.chest(u1 - 1, 2, v0 + 2, LEFT, TerraLootTable.SIMPLE_DUNGEON);
            // Herb beds in the front court
            RichWorks.garden(fr, 3, mid - 3, 5, v0 - 4, rand);
            RichWorks.garden(fr, mid + 3, fr.width - 4, 5, v0 - 4, rand);
            fr.spawn(mid, 2, v1 - 2, EntityType.VILLAGER);
            fr.spawn(mid, 2, v0 + 2, EntityType.VILLAGER);
        }
    },
    MONEY_HOUSE {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int u0 = 5;
            int u1 = fr.width - 6;
            int v0 = fr.depth - 12;
            int v1 = fr.depth - 4;
            int mid = (fr.width - 1) / 2;
            RichWorks.hall(fr, u0, u1, v0, v1, 1, 6, 2, tiles, Material.POLISHED_DEEPSLATE, true);
            for (int u = u0 + 1; u <= u1 - 1; u++) {
                fr.facing(u, 2, v0 + 3, Material.BARREL, FRONT);
                fr.fence(u, 3, v0 + 3, Material.IRON_BARS);
            }
            fr.fill(mid, mid, 2, 3, v0 + 3, v0 + 3, Material.AIR);
            fr.set(u0 + 1, 2, v1 - 1, Material.GOLD_BLOCK);
            fr.set(u1 - 1, 2, v1 - 1, Material.GOLD_BLOCK);
            fr.chest(mid - 2, 2, v1 - 1, FRONT, TerraLootTable.BURIED_TREASURE);
            fr.chest(mid + 2, 2, v1 - 1, FRONT, TerraLootTable.SHIPWRECK_TREASURE);
            fr.facing(u0 + 1, 2, v0 + 5, Material.LECTERN, RIGHT);
            fr.bed(u1 - 1, 2, v0 + 5, Material.RED_BED, LEFT);
            for (int u : new int[] {4, fr.width - 5}) {
                RichWorks.lamp(fr, u, 0, 6);
            }
            fr.spawn(mid - 1, 2, v0 + 5, EntityType.VILLAGER);
            fr.spawn(mid, 2, v0 + 1, EntityType.VILLAGER);
            fr.spawn(mid, 1, 6, EntityType.IRON_GOLEM);
        }
    },
    INN {
        @Override
        void build(RichFrame fr, Random rand, RichWorks.Tiles tiles) {
            int u0 = 3;
            int u1 = fr.width - 4;
            int v0 = fr.depth - 12;
            int v1 = fr.depth - 4;
            int mid = (fr.width - 1) / 2;
            RichWorks.hall(fr, u0, u1, v0, v1, 1, 5, 2, tiles, Material.CHERRY_PLANKS, false);
            // Private rooms along the back
            fr.fill(u0 + 1, u1 - 1, 2, 5, v1 - 3, v1 - 3, Material.DARK_OAK_PLANKS);
            for (int u = u0 + 2; u <= u1 - 2; u += 4) {
                fr.fill(u, u, 2, 3, v1 - 3, v1 - 3, Material.AIR);
                fr.bed(u, 2, v1 - 1, Material.RED_BED, FRONT);
                fr.fill(u + 2, u + 2, 2, 5, v1 - 2, v1 - 1, Material.DARK_OAK_PLANKS);
            }
            RichWorks.table(fr, u0 + 3, 2, v0 + 2);
            RichWorks.table(fr, u1 - 3, 2, v0 + 2);
            fr.facing(mid, 2, v1 - 4, Material.SMOKER, FRONT);
            fr.chest(u0 + 1, 2, v0 + 1, RIGHT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
            fr.chest(u1 - 1, 2, v0 + 1, LEFT, TerraLootTable.VILLAGE_BUTCHER);
            RichWorks.pavilion(fr, 5, 7, 0, tiles);
            RichWorks.garden(fr, mid + 4, fr.width - 3, 4, v0 - 4, rand);
            fr.spawn(mid, 2, v0 + 2, EntityType.VILLAGER);
            fr.spawn(mid, 1, 6, EntityType.VILLAGER);
        }
    };

    abstract void build(@NotNull RichFrame fr, @NotNull Random rand, @NotNull RichWorks.Tiles tiles);
}

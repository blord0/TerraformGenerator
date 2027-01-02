package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.chinacity.buildings.RichFrame.BACK;
import static org.terraform.structure.chinacity.buildings.RichFrame.FRONT;
import static org.terraform.structure.chinacity.buildings.RichFrame.LEFT;
import static org.terraform.structure.chinacity.buildings.RichFrame.RIGHT;
import static org.terraform.structure.chinacity.buildings.RichWorks.POST;
import static org.terraform.structure.chinacity.buildings.RichWorks.Tiles.GOLDEN;
import static org.terraform.structure.chinacity.buildings.RichWorks.Tiles.GREEN;

/**
 * The outer palace, where the business of government is done. From the street:
 * gate tower, a market forecourt crossed by a moat, the middle gate, the court
 * of the great hall with the archive and treasury, the inner gate, and last the
 * council hall between two ministries, with ways through the back wall. Needs at
 * least 80 blocks each way.
 */
public final class PalacePlots {
    private static final Material RAMPART = Material.RED_TERRACOTTA;
    private static final Material PAVING = Material.SMOOTH_STONE;
    private static final Material WAY = Material.SMOOTH_QUARTZ;

    private PalacePlots() {
    }

    public static void build(@NotNull PopulatorDataAbstract data, @NotNull Random rand, int minX, int minZ,
                             int sizeX, int sizeZ, int groundY, @NotNull BlockFace front)
    {
        RichFrame fr = new RichFrame(data, minX, minZ, sizeX, sizeZ, groundY, front, false);
        int w = fr.width;
        int d = fr.depth;
        // The courts do not fit in anything smaller
        if (w < 80 || d < 80) {
            RichWorks.garden(fr, 1, w - 2, 1, d - 2, rand);
            fr.finish();
            return;
        }
        int mid = (w - 1) / 2;
        // Where the middle and inner gate walls stand
        int first = Math.max(30, d / 3);
        int second = Math.max(first + 29, d * 18 / 25);

        ground(fr, mid);
        outerWalls(fr);
        moat(fr, mid);
        firstCourt(fr, rand, mid, first);
        gateWall(fr, mid, first, 7, 5, 2, 3, new int[] {mid - 18, mid + 15});
        greatCourt(fr, mid, first, second);
        gateWall(fr, mid, second, 5, 4, 1, 2, new int[] {mid - 17, mid + 14});
        councilHall(fr, mid);
        ministries(fr, rand, mid, second);
        rearWays(fr, mid);
        gateTower(fr, mid);
        cornerTower(fr, 4, 4, TerraLootTable.VILLAGE_WEAPONSMITH);
        cornerTower(fr, w - 5, 4, TerraLootTable.VILLAGE_ARMORER);
        cornerTower(fr, 4, d - 5, TerraLootTable.VILLAGE_FLETCHER);
        cornerTower(fr, w - 5, d - 5, TerraLootTable.VILLAGE_CARTOGRAPHER);
        fr.finish();
    }

    private static void ground(RichFrame fr, int mid) {
        for (int u = 0; u < fr.width; u++) {
            for (int v = 0; v < fr.depth; v++) {
                fr.fill(u, u, 1, 8, v, v, Material.AIR);
                int off = Math.abs(u - mid);
                Material type = off <= 3 ? (off == 3 ? Material.CHISELED_QUARTZ_BLOCK : WAY)
                                         : (u % 6 == 0 || v % 6 == 0 ? Material.POLISHED_ANDESITE : PAVING);
                fr.set(u, 0, v, type);
            }
        }
    }

    private static void outerWalls(RichFrame fr) {
        int w = fr.width;
        int d = fr.depth;
        RichWorks.wall(fr, 0, w - 1, 0, 2, 7, RAMPART, GOLDEN);
        RichWorks.wall(fr, 0, w - 1, d - 3, d - 1, 7, RAMPART, GOLDEN);
        RichWorks.wall(fr, 0, 2, 3, d - 4, 7, RAMPART, GOLDEN);
        RichWorks.wall(fr, w - 3, w - 1, 3, d - 4, 7, RAMPART, GOLDEN);
    }

    private static void gateTower(RichFrame fr, int mid) {
        for (int u = mid - 9; u <= mid + 9; u++) {
            fr.fill(u, u, 1, 2, 0, 7, Material.STONE_BRICKS);
            fr.fill(u, u, 3, 7, 0, 7, RAMPART);
            fr.fill(u, u, 8, 8, 0, 7, WAY);
        }
        // Passage
        fr.fill(mid - 2, mid + 2, 1, 5, 0, 7, Material.AIR);
        fr.fill(mid - 2, mid + 2, 0, 0, 0, 7, WAY);
        fr.fill(mid - 2, mid - 2, 5, 5, 0, 7, WAY);
        fr.fill(mid + 2, mid + 2, 5, 5, 0, 7, WAY);
        fr.lantern(mid, 5, 2, true);
        fr.lantern(mid, 5, 5, true);

        RichWorks.walls(fr, mid - 6, mid + 6, 2, 6, 9, 12);
        RichWorks.roof(fr, mid - 9, mid + 9, 0, 8, 13, 3, GOLDEN);
        RichWorks.walls(fr, mid - 6, mid + 6, 2, 6, 13, 16);
        RichWorks.roof(fr, mid - 8, mid + 8, 0, 8, 17, 99, GOLDEN);
        RichWorks.eaves(fr, mid - 6, mid + 6, 2, 6, 17, 17);
        fr.fill(mid - 5, mid + 5, 16, 16, 4, 4, POST);
        fr.lantern(mid - 3, 15, 4, true);
        fr.lantern(mid + 3, 15, 4, true);

        // Ladder up from the court
        fr.fill(mid - 5, mid - 5, 1, 2, 6, 7, Material.AIR);
        for (int h = 1; h <= 8; h++) {
            fr.facing(mid - 5, h, 5, Material.LADDER, BACK);
        }
        fr.chest(mid + 5, 9, 5, FRONT, TerraLootTable.PILLAGER_OUTPOST);
        fr.spawn(mid, 1, 10, EntityType.IRON_GOLEM);
    }

    private static void cornerTower(RichFrame fr, int u, int v, TerraLootTable loot) {
        fr.fill(u - 3, u + 3, 1, 7, v - 3, v + 3, RAMPART);
        RichWorks.pavilion(fr, u, v, 8, GOLDEN);
        fr.chest(u + 1, 9, v + 1, FRONT, loot);
        // Ladder on the side facing into the compound
        boolean nearStreet = v < fr.depth / 2;
        int face = nearStreet ? v + 4 : v - 4;
        for (int h = 1; h <= 7; h++) {
            fr.facing(u, h, face, Material.LADDER, nearStreet ? BACK : FRONT);
        }
    }

    private static void moat(RichFrame fr, int mid) {
        int v0 = 13;
        int v1 = 16;
        int w = fr.width;
        fr.fill(3, w - 4, -2, -2, v0, v1, Material.STONE_BRICKS);
        fr.fill(3, w - 4, -1, 0, v0, v1, Material.WATER);
        for (int u = 3; u <= w - 4; u++) {
            fr.fence(u, 1, v0 - 1, Material.DIORITE_WALL);
            fr.fence(u, 1, v1 + 1, Material.DIORITE_WALL);
            if (u % 9 == 4) {
                fr.set(u, -2, v0 + 1, Material.SEA_LANTERN);
            }
        }
        int[][] bridges = {{mid - 4, mid + 4}, {mid - 18, mid - 15}, {mid + 15, mid + 18}};
        for (int[] b : bridges) {
            // Clear the balustrade where the bridge lands
            fr.fill(b[0], b[1], 1, 1, v0 - 1, v0 - 1, Material.AIR);
            fr.fill(b[0], b[1], 1, 1, v1 + 1, v1 + 1, Material.AIR);
            RichWorks.bridge(fr, b[0], b[1], v0, v1);
        }
    }

    // Guard houses either side of the way in
    private static void firstCourt(RichFrame fr, Random rand, int mid, int first) {
        int w = fr.width;
        int v0 = first - 9;
        int v1 = first - 4;
        guardHouse(fr, 8, 20, v0, v1);
        guardHouse(fr, w - 21, w - 9, v0, v1);
        for (int side = -1; side <= 1; side += 2) {
            RichWorks.lamp(fr, mid + side * 6, 0, 10);
            RichWorks.lamp(fr, mid + side * 6, 0, 19);
            // Flower pavilions between the moat and the middle gate
            int u = mid + side * 11;
            if (side > 0) {
                RichWorks.pavilion(fr, u, first - 8, 0, GREEN);
            }
            else {
                observatory(fr, u, first - 8);
            }
        }
        marketRow(fr, rand, 10, mid - 12);
        marketRow(fr, rand, mid + 12, w - 11);
    }

    // A stone platform carrying the sky watchers' instruments
    private static void observatory(RichFrame fr, int u, int v) {
        fr.fill(u - 2, u + 2, 1, 4, v - 2, v + 2, Material.STONE_BRICKS);
        for (int h = 1; h <= 4; h++) {
            fr.facing(u, h, v - 3, Material.LADDER, FRONT);
        }
        for (int i = -2; i <= 2; i += 4) {
            fr.fence(u + i, 5, v + i, Material.DIORITE_WALL);
            fr.fence(u - i, 5, v + i, Material.DIORITE_WALL);
        }
        fr.set(u, 5, v, Material.CHISELED_STONE_BRICKS);
        fr.set(u, 6, v, Material.LIGHTNING_ROD);
        fr.set(u + 1, 5, v, Material.CARTOGRAPHY_TABLE);
        fr.chest(u - 1, 5, v, FRONT, TerraLootTable.VILLAGE_CARTOGRAPHER);
    }

    // The imperial market: a row of silk awnings over laden counters
    private static void marketRow(RichFrame fr, Random rand, int from, int to) {
        Material[] goods = {Material.MELON, Material.PUMPKIN, Material.HAY_BLOCK, Material.CAKE,
                Material.DECORATED_POT, Material.HONEYCOMB_BLOCK};
        Material[] jobs = {Material.BARREL, Material.SMOKER, Material.LOOM, Material.FLETCHING_TABLE};
        int stall = 0;
        for (int u = from; u + 4 <= to; u += 6) {
            for (int du = 0; du <= 4; du += 4) {
                fr.fill(u + du, u + du, 1, 3, 6, 6, POST);
                fr.fill(u + du, u + du, 1, 3, 9, 9, POST);
            }
            for (int du = 0; du <= 4; du++) {
                fr.fill(u + du, u + du, 4, 4, 6, 9, du % 2 == 0 ? Material.YELLOW_WOOL : Material.RED_WOOL);
            }
            for (int du = 1; du <= 3; du++) {
                fr.facing(u + du, 1, 6, Material.BARREL, FRONT);
                fr.set(u + du, 2, 6, goods[rand.nextInt(goods.length)]);
            }
            fr.facing(u + 1, 1, 9, jobs[stall % jobs.length], FRONT);
            fr.lantern(u + 2, 3, 8, true);
            if (stall++ % 2 == 0) {
                fr.spawn(u + 2, 1, 8, EntityType.VILLAGER);
            }
        }
    }

    private static void guardHouse(RichFrame fr, int u0, int u1, int v0, int v1) {
        RichWorks.hall(fr, u0, u1, v0, v1, 1, 4, 2, GREEN, Material.SPRUCE_PLANKS, false);
        for (int i = 0; i < 2; i++) {
            fr.bed(u0 + 1 + i * 2, 2, v1 - 1, Material.RED_BED, FRONT);
        }
        fr.chest(u1 - 1, 2, v1 - 1, FRONT, TerraLootTable.VILLAGE_WEAPONSMITH);
        fr.data(u1 - 3, 2, v1 - 1, "minecraft:grindstone[face=floor]");
        fr.facing(u1 - 4, 2, v1 - 1, Material.SMITHING_TABLE, FRONT);
        fr.spawn(u0 + 3, 2, v0 + 1, EntityType.VILLAGER);
        fr.spawn(u1 - 3, 2, v0 + 1, EntityType.VILLAGER);
    }

    // A wall across the compound with a gate hall on the axis and two side openings
    private static void gateWall(RichFrame fr, int mid, int v, int half, int height, int before, int after,
                                 int[] openings)
    {
        int w = fr.width;
        RichWorks.wall(fr, 3, w - 4, v, v + 1, 6, RAMPART, GOLDEN);
        for (int u : openings) {
            fr.fill(u, u + 3, 1, 4, v, v + 1, Material.AIR);
            fr.fill(u, u + 3, 0, 0, v, v + 1, WAY);
            fr.fill(u, u + 3, 5, 5, v, v + 1, POST);
        }
        int v0 = v - before;
        int v1 = v + after;
        RichWorks.hall(fr, mid - half, mid + half, v0, v1, 1, height, 2, GOLDEN, Material.POLISHED_DIORITE, false);
        // Open right through to the court behind
        fr.fill(mid - 1, mid + 1, 2, 4, v1, v1, Material.AIR);
        for (int u = mid - 2; u <= mid + 2; u++) {
            fr.stair(u, 1, v1 + 2, Material.SMOOTH_QUARTZ_STAIRS, FRONT);
        }
        fr.fill(mid - 1, mid + 1, 1, 1, v0, v1, Material.RED_WOOL);
    }

    private static void greatCourt(RichFrame fr, int mid, int first, int second) {
        int lo = first + 11;
        int hi = second - 8;
        int length = Math.min(18, hi - lo + 1);
        int v0 = (lo + hi - length + 1) / 2;
        int v1 = v0 + length - 1;
        int half = Math.min(18, fr.width / 2 - 22);
        greatHall(fr, mid, half, v0, v1);

        // Side halls facing each other across the court
        int sideU = Math.max(3, mid - 39);
        int sideV0 = first + 6;
        int sideV1 = Math.min(second - 5, sideV0 + 23);
        archive(fr.turned(sideU, sideU + 12, sideV0, sideV1, RIGHT));
        treasury(fr.turned(fr.width - 1 - sideU - 12, fr.width - 1 - sideU, sideV0, sideV1, LEFT));

        for (int side = -1; side <= 1; side += 2) {
            for (int v = first + 7; v <= second - 5; v += 8) {
                RichWorks.lamp(fr, mid + side * (half + 5), 0, v);
            }
        }
    }

    // Shelves of records, with the clerks' desks in front
    private static void archive(RichFrame fr) {
        sideHall(fr, TerraLootTable.STRONGHOLD_LIBRARY,
                new Material[] {Material.LECTERN, Material.CARTOGRAPHY_TABLE, Material.LECTERN});
        int v1 = fr.depth - 4;
        for (int u = 10; u <= fr.width - 6; u += 2) {
            fr.fill(u, u, 2, 4, v1 - 3, v1 - 1, Material.BOOKSHELF);
        }
        fr.chest(fr.width - 5, 2, 5, FRONT, TerraLootTable.VILLAGE_CARTOGRAPHER);
    }

    // Bullion and coffers behind iron bars
    private static void treasury(RichFrame fr) {
        sideHall(fr, TerraLootTable.WOODLAND_MANSION,
                new Material[] {Material.SMITHING_TABLE, Material.BLAST_FURNACE, Material.STONECUTTER});
        int v1 = fr.depth - 4;
        for (int u = 10; u <= fr.width - 5; u++) {
            fr.fence(u, 2, v1 - 3, Material.IRON_BARS);
            fr.fence(u, 3, v1 - 3, Material.IRON_BARS);
        }
        fr.fill(10, 10, 2, 3, v1 - 2, v1 - 1, Material.IRON_BARS);
        fr.set(11, 2, v1 - 1, Material.GOLD_BLOCK);
        fr.set(11, 3, v1 - 1, Material.GOLD_BLOCK);
        fr.set(11, 2, v1 - 2, Material.EMERALD_BLOCK);
        fr.chest(12, 2, v1 - 2, FRONT, TerraLootTable.END_CITY_TREASURE);
    }

    private static void sideHall(RichFrame fr, TerraLootTable loot, Material[] jobs) {
        int u0 = 3;
        int u1 = fr.width - 4;
        int v0 = 3;
        int v1 = fr.depth - 4;
        RichWorks.hall(fr, u0, u1, v0, v1, 1, 5, 2, GREEN, Material.DARK_OAK_PLANKS, false);
        int mid = (u0 + u1) / 2;
        for (int i = 0; i < jobs.length; i++) {
            int u = u0 + 1 + i;
            if (Math.abs(u - mid) <= 1) {
                fr.facing(u, 2, v1 - 1, jobs[i], FRONT);
            }
            else {
                fr.facing(u, 2, v0 + 1, jobs[i], BACK);
            }
        }
        // A cot for whoever is on night duty
        fr.bed(u0 + 1, 2, v1 - 1, Material.RED_BED, FRONT);
        fr.chest(u1 - 1, 2, v1 - 1, FRONT, loot);
        fr.chest(u1 - 1, 2, v0 + 1, LEFT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
        for (int i = 0; i < 2; i++) {
            fr.spawn(u0 + 2 + i * 2, 2, v0 + 2, EntityType.VILLAGER);
        }
    }

    private static void greatHall(RichFrame fr, int mid, int half, int v0, int v1) {
        int u0 = mid - half;
        int u1 = mid + half;
        int base = 3;
        RichWorks.hall(fr, u0, u1, v0, v1, base, 7, 3, GOLDEN, Material.POLISHED_BLACKSTONE_BRICKS, true);
        int floor = base + 1;

        // Marble balustrade around the terrace
        for (int u = u0 - 2; u <= u1 + 2; u++) {
            // The veranda columns stand on this edge too
            int off = Math.abs(u - mid);
            if (off > 2 && off % 4 != 0 && u != u0 && u != u1) {
                fr.fence(u, floor, v0 - 2, Material.DIORITE_WALL);
            }
            fr.fence(u, floor, v1 + 2, Material.DIORITE_WALL);
        }
        for (int v = v0 - 1; v <= v1 + 1; v++) {
            fr.fence(u0 - 2, floor, v, Material.DIORITE_WALL);
            fr.fence(u1 + 2, floor, v, Material.DIORITE_WALL);
        }

        // Rows of tall columns on gilded footings
        for (int u = u0 + 4; u <= u1 - 4; u += 4) {
            if (Math.abs(u - mid) < 4) {
                continue;
            }
            for (int v : new int[] {v0 + 3, v1 - 3}) {
                fr.set(u, floor, v, Material.GOLD_BLOCK);
                fr.fill(u, u, floor + 1, base + 7, v, v, POST);
                fr.lantern(u, floor + 3, v - 1, true);
                fr.fence(u, floor + 4, v - 1, RichWorks.LATTICE);
            }
        }
        fr.fill(mid - 1, mid + 1, floor, floor, v0 + 1, v1 - 4, Material.RED_CARPET);

        // Raised seat before a carved screen
        fr.fill(mid - 4, mid + 4, floor, floor, v1 - 3, v1 - 2, WAY);
        for (int u = mid - 1; u <= mid + 1; u++) {
            fr.stair(u, floor, v1 - 4, Material.SMOOTH_QUARTZ_STAIRS, BACK);
        }
        fr.stair(mid, floor + 1, v1 - 2, Material.CRIMSON_STAIRS, BACK);
        fr.set(mid - 1, floor + 1, v1 - 2, Material.GOLD_BLOCK);
        fr.set(mid + 1, floor + 1, v1 - 2, Material.GOLD_BLOCK);
        fr.lantern(mid - 4, floor + 1, v1 - 2, false);
        fr.lantern(mid + 4, floor + 1, v1 - 2, false);
        for (int u = mid - 5; u <= mid + 5; u++) {
            fr.fill(u, u, floor, floor + 4, v1 - 1, v1 - 1,
                    Math.abs(u - mid) % 5 == 0 ? POST : Material.STRIPPED_DARK_OAK_WOOD);
            fr.set(u, floor + 5, v1 - 1, Material.CUT_COPPER_SLAB);
        }

        // Treasure stores in the far corners
        fr.chest(u0 + 1, floor, v1 - 1, FRONT, TerraLootTable.END_CITY_TREASURE);
        fr.chest(u0 + 3, floor, v1 - 1, FRONT, TerraLootTable.BURIED_TREASURE);
        fr.chest(u1 - 1, floor, v1 - 1, FRONT, TerraLootTable.END_CITY_TREASURE);
        fr.chest(u1 - 3, floor, v1 - 1, FRONT, TerraLootTable.BASTION_TREASURE);
        fr.set(u0 + 1, floor, v0 + 1, Material.DECORATED_POT);
        fr.set(u1 - 1, floor, v0 + 1, Material.DECORATED_POT);
        fr.spawn(mid - 3, floor, v0 + 2, EntityType.VILLAGER);
        fr.spawn(mid + 3, floor, v0 + 2, EntityType.VILLAGER);
    }

    // Where ministers report, at the back of the last court
    private static void councilHall(RichFrame fr, int mid) {
        int u0 = mid - 12;
        int u1 = mid + 12;
        int v0 = fr.depth - 14;
        int v1 = fr.depth - 8;
        RichWorks.hall(fr, u0, u1, v0, v1, 2, 5, 2, GOLDEN, Material.DARK_OAK_PLANKS, false);
        int floor = 3;
        // Two facing rows of seats before the chair
        for (int u = mid - 8; u <= mid + 8; u++) {
            if (Math.abs(u - mid) > 2) {
                fr.stair(u, floor, v0 + 2, Material.DARK_OAK_STAIRS, FRONT);
                fr.stair(u, floor, v0 + 4, Material.DARK_OAK_STAIRS, BACK);
            }
        }
        fr.stair(mid, floor, v1 - 1, Material.CRIMSON_STAIRS, BACK);
        fr.set(mid - 1, floor, v1 - 1, Material.GOLD_BLOCK);
        fr.set(mid + 1, floor, v1 - 1, Material.GOLD_BLOCK);
        fr.facing(u0 + 1, floor, v0 + 1, Material.LECTERN, RIGHT);
        fr.facing(u1 - 1, floor, v0 + 1, Material.LECTERN, LEFT);
        fr.chest(u0 + 1, floor, v1 - 1, FRONT, TerraLootTable.STRONGHOLD_CROSSING);
        fr.chest(u1 - 1, floor, v1 - 1, FRONT, TerraLootTable.JUNGLE_TEMPLE);
        fr.spawn(mid - 4, floor, v0 + 3, EntityType.VILLAGER);
        fr.spawn(mid + 4, floor, v0 + 3, EntityType.VILLAGER);
    }

    // Offices facing each other across the last court
    private static void ministries(RichFrame fr, Random rand, int mid, int second) {
        int u = Math.max(8, mid - 31);
        int v0 = second + 5;
        int v1 = Math.min(fr.depth - 5, v0 + 22);
        int kind = rand.nextInt(4);
        ministry(fr.turned(u, u + 12, v0, v1, RIGHT), kind);
        ministry(fr.turned(fr.width - 13 - u, fr.width - 1 - u, v0, v1, LEFT), (kind + 1 + rand.nextInt(3)) % 4);
    }

    // Revenue, works, physicians or granary
    private static void ministry(RichFrame fr, int kind) {
        TerraLootTable[] loot = {TerraLootTable.SHIPWRECK_TREASURE, TerraLootTable.VILLAGE_MASON,
                TerraLootTable.VILLAGE_TEMPLE, TerraLootTable.VILLAGE_PLAINS_HOUSE};
        Material[][] jobs = {
                {Material.LECTERN, Material.BARREL, Material.CARTOGRAPHY_TABLE},
                {Material.STONECUTTER, Material.SMITHING_TABLE, Material.GRINDSTONE},
                {Material.BREWING_STAND, Material.CAULDRON, Material.LECTERN},
                {Material.COMPOSTER, Material.BARREL, Material.SMOKER}
        };
        Material[] stores = {Material.GOLD_BLOCK, Material.CHISELED_STONE_BRICKS, Material.FLOWERING_AZALEA,
                Material.HAY_BLOCK};
        sideHall(fr, loot[kind], jobs[kind]);
        // Their stores, along the far end of the back wall
        fr.set(fr.width - 6, 2, fr.depth - 5, stores[kind]);
    }

    // Through the back wall, towards whatever lies beyond
    private static void rearWays(RichFrame fr, int mid) {
        for (int u : new int[] {mid - 18, mid + 15}) {
            fr.fill(u, u + 3, 1, 4, fr.depth - 3, fr.depth - 1, Material.AIR);
            fr.fill(u, u + 3, 0, 0, fr.depth - 3, fr.depth - 1, WAY);
            fr.fill(u, u + 3, 5, 5, fr.depth - 3, fr.depth - 1, POST);
        }
    }
}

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

/**
 * A walled plot in the richer streets, meant to be 24 to 32 blocks wide. Most
 * hold a mansion: gatehouse, front court, a side wing, a garden with a pond and
 * the main hall at the back. The rest are places of leisure and trade.
 */
public final class RichPlots {
    private static final Material[] FLOORS = {
            Material.SPRUCE_PLANKS, Material.DARK_OAK_PLANKS, Material.CHERRY_PLANKS
    };
    private static final TerraLootTable[] HALL_LOOT = {
            TerraLootTable.SHIPWRECK_TREASURE, TerraLootTable.DESERT_PYRAMID,
            TerraLootTable.VILLAGE_WEAPONSMITH, TerraLootTable.SIMPLE_DUNGEON
    };

    private RichPlots() {
    }

    public static void build(@NotNull PopulatorDataAbstract data, @NotNull Random rand, int minX, int minZ,
                             int sizeX, int sizeZ, int groundY, @NotNull BlockFace front)
    {
        RichFrame fr = new RichFrame(data, minX, minZ, sizeX, sizeZ, groundY, front, rand.nextBoolean());
        int w = fr.width;
        int d = fr.depth;
        // Too small for a mansion, so just lay out a garden
        if (w < 22 || d < 22) {
            RichWorks.garden(fr, 1, w - 2, 1, d - 2, rand);
            fr.finish();
            return;
        }
        RichWorks.Tiles tiles = rand.nextBoolean() ? RichWorks.Tiles.GREY : RichWorks.Tiles.GREEN;
        Material floor = FLOORS[rand.nextInt(FLOORS.length)];
        int mid = (w - 1) / 2;

        // Ground
        fr.fill(0, w - 1, 1, 10, 0, d - 1, Material.AIR);
        for (int u = 0; u < w; u++) {
            for (int v = 0; v < d; v++) {
                fr.set(u, 0, v, (u + v) % 7 == 0 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS);
            }
        }

        // Outer wall
        RichWorks.wall(fr, 0, w - 1, 0, 0, 4, RichWorks.PLASTER, tiles);
        RichWorks.wall(fr, 0, w - 1, d - 1, d - 1, 4, RichWorks.PLASTER, tiles);
        RichWorks.wall(fr, 0, 0, 1, d - 2, 4, RichWorks.PLASTER, tiles);
        RichWorks.wall(fr, w - 1, w - 1, 1, d - 2, 4, RichWorks.PLASTER, tiles);

        // Out of twenty plots, eight are for leisure, five for trade and the rest are homes
        int use = rand.nextInt(20);
        if (use < 13) {
            gate(fr, mid, tiles);
            fr.fill(mid - 1, mid + 1, 0, 0, 2, 4, Material.POLISHED_DIORITE);
            if (use < 8) {
                // The teahouse tower, library and banquet hall count as leisure too
                int pick = rand.nextInt(RichLeisure.values().length + 4);
                if (pick < RichLeisure.values().length) {
                    RichLeisure.values()[pick].build(fr, rand, tiles);
                }
                else {
                    RichTrade[] halls = {RichTrade.TEA_TOWER, RichTrade.LIBRARY, RichTrade.BANQUET_HALL, RichTrade.INN};
                    halls[pick - RichLeisure.values().length].build(fr, rand, tiles);
                }
            }
            else {
                RichTrade[] shops = {RichTrade.COVERED_MARKET, RichTrade.SILK_AND_PORCELAIN, RichTrade.JEWELLER,
                        RichTrade.APOTHECARY, RichTrade.MONEY_HOUSE};
                shops[rand.nextInt(shops.length)].build(fr, rand, tiles);
            }
            fr.finish();
            return;
        }

        int hallV0 = d - 11;
        int wingV1 = d - 15;

        garden(fr, rand, mid, wingV1, tiles);
        wing(fr, rand, wingV1, tiles, floor);
        gate(fr, mid, tiles);
        mainHall(fr, rand, hallV0, tiles, floor);

        // Central path and the lamps lining it
        fr.fill(mid - 1, mid + 1, 0, 0, 1, hallV0 - 3, Material.POLISHED_DIORITE);
        for (int v = 5; v <= hallV0 - 5; v += 6) {
            RichWorks.lamp(fr, mid - 2, 0, v);
            RichWorks.lamp(fr, mid + 2, 0, v);
        }
        fr.spawn(mid, 1, hallV0 - 4, EntityType.CAT);
        fr.finish();
    }

    private static void gate(RichFrame fr, int mid, RichWorks.Tiles tiles) {
        fr.fill(mid - 3, mid + 3, 1, 5, 0, 1, RichWorks.PLASTER);
        for (int u = mid - 3; u <= mid + 3; u += 6) {
            fr.fill(u, u, 1, 5, 0, 1, RichWorks.POST);
        }
        fr.fill(mid - 2, mid + 2, 5, 5, 0, 1, RichWorks.POST);
        fr.fill(mid - 1, mid + 1, 1, 3, 0, 1, Material.AIR);
        fr.fill(mid - 1, mid + 1, 0, 0, 0, 1, Material.POLISHED_DIORITE);
        RichWorks.roof(fr, mid - 5, mid + 5, 0, 3, 6, 99, tiles);
        fr.lantern(mid - 2, 4, 2, true);
        fr.lantern(mid + 2, 4, 2, true);
        fr.set(mid - 2, 5, 2, RichWorks.POST);
        fr.set(mid + 2, 5, 2, RichWorks.POST);
    }

    private static void mainHall(RichFrame fr, Random rand, int v0, RichWorks.Tiles tiles, Material floor) {
        int u0 = 4;
        int u1 = fr.width - 5;
        int v1 = fr.depth - 4;
        int mid = (u0 + u1) / 2;
        RichWorks.hall(fr, u0, u1, v0, v1, 1, 5, 2, tiles, floor, false);

        // Screens close off a bedroom at each end
        for (int u : new int[] {u0 + 5, u1 - 5}) {
            fr.fill(u, u, 2, 4, v0 + 3, v1 - 1, Material.DARK_OAK_PLANKS);
            for (int v = v0 + 3; v < v1; v++) {
                fr.fence(u, 3, v, RichWorks.LATTICE);
            }
        }
        fr.bed(u0 + 1, 2, v1 - 1, Material.RED_BED, FRONT);
        fr.bed(u1 - 1, 2, v1 - 1, Material.RED_BED, FRONT);
        fr.chest(u0 + 2, 2, v1 - 1, FRONT, HALL_LOOT[rand.nextInt(HALL_LOOT.length)]);
        fr.chest(u1 - 2, 2, v1 - 1, FRONT, HALL_LOOT[rand.nextInt(HALL_LOOT.length)]);
        fr.facing(u0 + 4, 2, v1 - 1, Material.BARREL, FRONT);
        fr.set(u1 - 4, 2, v1 - 1, Material.DECORATED_POT);

        // Reception at the back of the middle room
        for (int u = mid - 2; u <= mid + 2; u++) {
            fr.set(u, 2, v1 - 1, Material.CHISELED_BOOKSHELF);
            fr.set(u, 3, v1 - 1, u % 2 == 0 ? Material.FLOWER_POT : Material.AIR);
        }
        fr.fill(mid - 2, mid + 2, 2, 2, v0 + 2, v1 - 3, Material.RED_CARPET);
        RichWorks.table(fr, mid, 2, v1 - 3);

        fr.spawn(mid - 2, 2, v0 + 2, EntityType.VILLAGER);
        fr.spawn(mid + 2, 2, v0 + 2, EntityType.VILLAGER);
    }

    // The study and workshop down the left side
    private static void wing(RichFrame fr, Random rand, int v1, RichWorks.Tiles tiles, Material floor) {
        int u0 = 3;
        int u1 = (fr.width - 1) / 2 - 4;
        int v0 = 5;
        if (v1 - v0 < 3) {
            v1 = v0 + 3;
        }
        v1 = Math.min(v1, v0 + 10);
        RichWorks.walls(fr, u0, u1, v0, v1, 1, 4);
        fr.fill(u0, u1, 0, 0, v0, v1, floor);
        // Door onto the central path
        int doorV = (v0 + v1) / 2;
        fr.door(u1, 1, doorV, Material.MANGROVE_DOOR, LEFT);
        RichWorks.roof(fr, u0 - 1, u1 + 1, v0 - 1, v1 + 1, 5, 99, tiles);
        RichWorks.eaves(fr, u0, u1, v0, v1, 5, 5);
        fr.fill(u0 + 1, u1 - 1, 4, 4, doorV, doorV, RichWorks.POST);
        fr.lantern((u0 + u1) / 2, 3, doorV, true);

        Material[] jobs = {
                Material.LECTERN, Material.CARTOGRAPHY_TABLE, Material.LOOM, Material.SMITHING_TABLE,
                Material.STONECUTTER, Material.SMOKER
        };
        int first = rand.nextInt(jobs.length);
        fr.facing(u0 + 1, 1, v0 + 1, jobs[first], RIGHT);
        if (u1 - u0 >= 5) {
            fr.facing(u0 + 3, 1, v0 + 1, jobs[(first + 1) % jobs.length], BACK);
        }
        fr.bed(u0 + 1, 1, v1 - 1, Material.RED_BED, RIGHT);
        fr.chest(u0 + 1, 1, doorV, RIGHT,
                rand.nextBoolean() ? TerraLootTable.STRONGHOLD_LIBRARY : TerraLootTable.VILLAGE_CARTOGRAPHER);
        fr.fill(u1 - 1, u1 - 1, 1, 2, v0 + 1, v0 + 1, Material.BOOKSHELF);
        fr.spawn(u1 - 1, 1, v0 + 2, EntityType.VILLAGER);
    }

    // Garden, pond and perhaps a pavilion down the right side
    private static void garden(RichFrame fr, Random rand, int mid, int wingV1, RichWorks.Tiles tiles) {
        int u0 = mid + 3;
        int u1 = fr.width - 2;
        int v1 = wingV1 + 1;
        int pondV0 = 4;
        int pondV1 = Math.min(v1, pondV0 + 10);
        if (pondV1 - pondV0 < 5) {
            RichWorks.garden(fr, u0, u1, 2, v1, rand);
            return;
        }
        if (pondV0 - 1 >= 2) {
            RichWorks.garden(fr, u0, u1, 2, pondV0 - 1, rand);
        }
        if (pondV1 + 1 <= v1) {
            RichWorks.garden(fr, u0, u1, pondV1 + 1, v1, rand);
        }
        RichWorks.pond(fr, u0, u1, pondV0, pondV1, rand);
        int cu = (u0 + u1) / 2;
        int cv = (pondV0 + pondV1) / 2;
        if (u1 - u0 >= 8 && pondV1 - pondV0 >= 8) {
            // Island pavilion reached by a causeway from the path
            RichWorks.pavilion(fr, cu, cv, 0, tiles);
            fr.fill(cu - 1, cu + 1, -1, -1, cv - 1, cv + 1, Material.STONE);
            fr.fill(u0, cu - 3, 0, 0, cv, cv, Material.SMOOTH_QUARTZ);
        }
        else {
            fr.fill(u0, u1, 0, 0, cv, cv + 1, Material.SMOOTH_QUARTZ);
        }
        RichWorks.lamp(fr, u1, 0, pondV0);
    }
}

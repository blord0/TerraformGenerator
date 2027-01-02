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

/**
 * The emperor's private residence, ringed by a broad moat with a
 * bridge on every side. Behind the inner gate lie the gardens and lotus pond, the consorts' halls facing each other
 * and the emperor's hall at the back. At least 88 blocks each way, best at 104
 * to 120.
 */
public final class InnerPalacePlots {
    private static final Material RAMPART = Material.RED_TERRACOTTA;
    private static final Material WAY = Material.SMOOTH_QUARTZ;

    private InnerPalacePlots() {
    }

    public static void build(@NotNull PopulatorDataAbstract data, @NotNull Random rand, int minX, int minZ,
                             int sizeX, int sizeZ, int groundY, @NotNull BlockFace front)
    {
        build(data, rand, minX, minZ, sizeX, sizeZ, groundY, front, false, false, false);
    }

    public static void build(@NotNull PopulatorDataAbstract data, @NotNull Random rand, int minX, int minZ,
                             int sizeX, int sizeZ, int groundY, @NotNull BlockFace front, boolean goldPortal,
                             boolean heavenPortal, boolean elevator)
    {
        RichFrame plot = new RichFrame(data, minX, minZ, sizeX, sizeZ, groundY, front, false);
        if (plot.width < 88 || plot.depth < 88) {
            RichWorks.garden(plot, 1, plot.width - 2, 1, plot.depth - 2, rand);
            plot.finish();
            return;
        }
        for (int u = 0; u < plot.width; u++) {
            for (int v = 0; v < plot.depth; v++) {
                plot.set(u, 0, v, Math.abs(u - (plot.width - 1) / 2) <= 2 ? WAY
                        : ((u / 2 + v / 2) % 2 == 0 ? Material.POLISHED_DIORITE : Material.POLISHED_ANDESITE));
            }
        }
        moat(plot);

        // The compound stands inside the moat, laid out in its own coordinates
        RichFrame fr = plot.turned(4, plot.width - 5, 4, plot.depth - 5, FRONT);
        int w = fr.width;
        int d = fr.depth;
        int mid = (w - 1) / 2;
        int sideEnd = Math.min(d - 30, 50);
        int sideGate = sideEnd + 4;
        rampart(fr, mid);
        outerGates(fr, mid, sideGate);

        // Private gardens inside the gate and behind the side pavilions
        RichWorks.garden(fr, mid - 16, mid - 6, 11, 21, rand);
        RichWorks.garden(fr, mid + 6, w - 1 - (mid - 16), 11, 21, rand);
        RichWorks.garden(fr, 10, mid - 17, d - 13, d - 10, rand);
        RichWorks.garden(fr, mid + 17, w - 11, d - 13, d - 10, rand);

        lotusPond(fr, rand, mid);
        kitchen(fr, 12, mid - 18);
        curioRoom(fr, w - 1 - (mid - 18), w - 13);

        int su = Math.max(9, mid - 31);
        consortHall(fr.turned(su, su + 14, 24, sideEnd, RIGHT), Material.PINK_BED,
                TerraLootTable.WOODLAND_MANSION);
        consortHall(fr.turned(w - 1 - su - 14, w - 1 - su, 24, sideEnd, LEFT), Material.PURPLE_BED,
                TerraLootTable.JUNGLE_TEMPLE);

        emperorHall(fr, mid, elevator);
        RichWorks.pavilion(fr, 14, d - 18, 0, GOLDEN);
        // A bathing pool balances the pavilion
        RichWorks.pond(fr, w - 19, w - 11, d - 22, d - 14, rand);

        for (int v = 13; v <= d - 30; v += 8) {
            fr.fill(mid - 14, mid - 14, 1, 6, v, v, Material.AIR);
            RichWorks.lamp(fr, mid - 14, 0, v);
            fr.fill(mid + 14, mid + 14, 1, 6, v, v, Material.AIR);
            RichWorks.lamp(fr, mid + 14, 0, v);
        }

        if (goldPortal) {
            goldPortal(fr, mid);
        }
        if (heavenPortal) {
            heavenPortal(fr, mid);
        }

        bridges(plot, sideGate + 4);
        plot.finish();
    }

    // Ceremonial lit gold portal on a raised dais in the open front courtyard
    private static void goldPortal(RichFrame fr, int mid) {
        int u0 = mid - 2;
        int u1 = mid + 2;
        int v = 17;
        fr.fill(u0 - 2, u1 + 2, 1, 7, v - 3, v + 3, Material.AIR);
        fr.fill(u0 - 1, u1 + 1, 1, 1, v - 1, v + 1, Material.SMOOTH_QUARTZ);
        for (int u = u0; u <= u1; u++) {
            fr.stair(u, 1, v - 2, Material.QUARTZ_STAIRS, BACK);
            fr.stair(u, 1, v + 2, Material.QUARTZ_STAIRS, FRONT);
        }
        fr.fill(u0, u1, 1, 5, v, v, Material.GOLD_BLOCK);
        for (int u = u0 + 1; u <= u1 - 1; u++) {
            for (int h = 2; h <= 4; h++) {
                fr.goldPortalGateway(u, h, v);
            }
        }
        fr.lantern(u0 - 1, 2, v - 1, false);
        fr.lantern(u1 + 1, 2, v - 1, false);
    }

    // Matching lit quartz heaven portal in the open plaza between the lotus pond and the emperor's hall
    private static void heavenPortal(RichFrame fr, int mid) {
        int u0 = mid - 2;
        int u1 = mid + 2;
        int v = fr.depth - 32;
        fr.fill(u0 - 2, u1 + 2, 1, 7, v - 3, v + 3, Material.AIR);
        fr.fill(u0 - 1, u1 + 1, 1, 1, v - 1, v + 1, Material.SMOOTH_QUARTZ);
        for (int u = u0; u <= u1; u++) {
            fr.stair(u, 1, v - 2, Material.QUARTZ_STAIRS, BACK);
            fr.stair(u, 1, v + 2, Material.QUARTZ_STAIRS, FRONT);
        }
        fr.fill(u0, u1, 1, 5, v, v, Material.QUARTZ_BLOCK);
        for (int u = u0 + 1; u <= u1 - 1; u++) {
            for (int h = 2; h <= 4; h++) {
                fr.heavenPortalGateway(u, h, v);
            }
        }
        fr.lantern(u0 - 1, 2, v - 1, false);
        fr.lantern(u1 + 1, 2, v - 1, false);
    }

    // Nine blocks of water between two stone banks
    private static void moat(RichFrame fr) {
        int mid = (fr.width - 1) / 2;
        for (int u = 0; u < fr.width; u++) {
            for (int v = 0; v < fr.depth; v++) {
                int off = Math.min(Math.min(u, v), Math.min(fr.width - 1 - u, fr.depth - 1 - v));
                if (off > 10) {
                    continue;
                }
                if (off == 0 || off == 10) {
                    fr.fill(u, u, -2, 0, v, v, Material.STONE_BRICKS);
                    if (off == 10 && Math.abs(u - mid) > 7) {
                        fr.fence(u, 1, v, Material.DIORITE_WALL);
                    }
                    continue;
                }
                fr.set(u, -2, v, off == 5 && (u + v) % 9 == 0 ? Material.SEA_LANTERN : Material.STONE_BRICKS);
                fr.fill(u, u, -1, 0, v, v, Material.WATER);
            }
        }
    }

    // A broad bridge at the front and one on each other side, each with a pair of pavilions
    private static void bridges(RichFrame fr, int sideV) {
        int w = fr.width;
        int d = fr.depth;
        int mid = (w - 1) / 2;
        // Clear the balustrade where the side and back bridges land
        fr.fill(10, 10, 1, 1, sideV - 4, sideV + 4, Material.AIR);
        fr.fill(w - 11, w - 11, 1, 1, sideV - 4, sideV + 4, Material.AIR);
        fr.fill(mid - 4, mid + 4, 1, 1, d - 11, d - 11, Material.AIR);

        RichWorks.bridge(fr, mid - 7, mid + 7, 1, 9);
        for (int u = mid - 3; u <= mid + 3; u += 6) {
            fr.fence(u, 2, 5, Material.DIORITE_WALL);
            fr.lantern(u, 3, 5, false);
        }
        RichWorks.bridge(fr.turned(0, 10, sideV - 4, sideV + 4, LEFT), 0, 8, 1, 9);
        RichWorks.bridge(fr.turned(w - 11, w - 1, sideV - 4, sideV + 4, RIGHT), 0, 8, 1, 9);
        RichWorks.bridge(fr.turned(mid - 4, mid + 4, d - 11, d - 1, BACK), 0, 8, 1, 9);

        for (int side = -1; side <= 1; side += 2) {
            waterPavilion(fr, mid + side * 13, 5, 0, 1);
            waterPavilion(fr, 5, sideV + side * 10, 1, 0);
            waterPavilion(fr, w - 6, sideV + side * 10, -1, 0);
            waterPavilion(fr, mid + side * 10, d - 6, 0, -1);
        }
    }

    // A pavilion on a pier, with a walk to the inner bank in the direction du, dv
    private static void waterPavilion(RichFrame fr, int u, int v, int du, int dv) {
        fr.fill(u - 2, u + 2, -2, -1, v - 2, v + 2, Material.STONE_BRICKS);
        RichWorks.pavilion(fr, u, v, 0, GOLDEN);
        for (int i = 3; i <= 5; i++) {
            fr.set(u + du * i, 0, v + dv * i, WAY);
            fr.set(u + du * i, 1, v + dv * i, Material.AIR);
        }
    }

    // Gateways through the sides and back of the wall
    private static void outerGates(RichFrame fr, int mid, int sideV) {
        int w = fr.width;
        int d = fr.depth;
        for (int u : new int[] {7, w - 9}) {
            fr.fill(u, u + 1, 1, 7, sideV - 4, sideV + 4, RAMPART);
            fr.fill(u, u + 1, 1, 5, sideV - 2, sideV + 2, Material.AIR);
            RichWorks.roof(fr, u - 3, u + 4, sideV - 6, sideV + 6, 8, 99, GOLDEN);
        }
        fr.fill(mid - 4, mid + 4, 1, 7, d - 9, d - 8, RAMPART);
        fr.fill(mid - 2, mid + 2, 1, 5, d - 9, d - 8, Material.AIR);
        RichWorks.roof(fr, mid - 6, mid + 6, d - 12, d - 5, 8, 99, GOLDEN);
    }

    private static void kitchen(RichFrame fr, int u0, int u1) {
        RichWorks.hall(fr, u0, u1, 14, 19, 1, 4, 2, GOLDEN, Material.POLISHED_ANDESITE, false);
        for (int i = 0; i < 3; i++) {
            fr.facing(u0 + 1 + i, 2, 18, Material.SMOKER, FRONT);
        }
        fr.facing(u1 - 1, 2, 18, Material.BARREL, FRONT);
        fr.set(u1 - 2, 2, 18, Material.CAULDRON);
        fr.set(u1 - 1, 2, 15, Material.CAKE);
        fr.chest(u0 + 1, 2, 15, RIGHT, TerraLootTable.VILLAGE_BUTCHER);
        fr.spawn((u0 + u1) / 2, 2, 16, EntityType.VILLAGER);
    }

    // The emperor's cabinet of curiosities
    private static void curioRoom(RichFrame fr, int u0, int u1) {
        RichWorks.hall(fr, u0, u1, 14, 19, 1, 4, 2, GOLDEN, Material.DARK_OAK_PLANKS, false);
        Material[] curios = {Material.DECORATED_POT, Material.AMETHYST_BLOCK, Material.EMERALD_BLOCK,
                Material.GOLD_BLOCK};
        for (int u = u0 + 1; u <= u1 - 1; u += 2) {
            fr.set(u, 2, 18, Material.CHISELED_QUARTZ_BLOCK);
            fr.set(u, 3, 18, curios[(u - u0) / 2 % curios.length]);
        }
        fr.chest(u0 + 2, 2, 18, FRONT, TerraLootTable.END_CITY_TREASURE);
    }

    private static void rampart(RichFrame fr, int mid) {
        int w = fr.width;
        int d = fr.depth;
        RichWorks.wall(fr, 7, w - 8, 7, 8, 6, RAMPART, GOLDEN);
        RichWorks.wall(fr, 7, w - 8, d - 9, d - 8, 6, RAMPART, GOLDEN);
        RichWorks.wall(fr, 7, 8, 9, d - 10, 6, RAMPART, GOLDEN);
        RichWorks.wall(fr, w - 9, w - 8, 9, d - 10, 6, RAMPART, GOLDEN);

        // Inner gate
        fr.fill(mid - 6, mid + 6, 1, 7, 7, 9, RAMPART);
        fr.fill(mid - 2, mid + 2, 1, 5, 7, 9, Material.AIR);
        fr.fill(mid - 2, mid + 2, 0, 0, 7, 9, WAY);
        fr.fill(mid - 3, mid - 3, 1, 5, 7, 9, POST);
        fr.fill(mid + 3, mid + 3, 1, 5, 7, 9, POST);
        RichWorks.roof(fr, mid - 9, mid + 9, 6, 11, 8, 99, GOLDEN);
        fr.lantern(mid, 5, 8, true);
        fr.set(mid, 6, 8, POST);
        fr.spawn(mid - 4, 1, 11, EntityType.IRON_GOLEM);
        fr.spawn(mid + 4, 1, 11, EntityType.IRON_GOLEM);
    }

    private static void lotusPond(RichFrame fr, Random rand, int mid) {
        int v0 = 24;
        int v1 = fr.depth - 36;
        RichWorks.pond(fr, mid - 12, mid + 12, v0, v1, rand);
        RichWorks.bridge(fr, mid - 2, mid + 2, v0 + 1, v1 - 1);
        int cv = (v0 + v1) / 2;
        for (int side = -1; side <= 1; side += 2) {
            int cu = mid + side * 7;
            RichWorks.pavilion(fr, cu, cv, 0, GOLDEN);
        }
    }

    private static void consortHall(RichFrame fr, Material bed, TerraLootTable loot) {
        int u0 = 3;
        int u1 = fr.width - 4;
        int v0 = 3;
        int v1 = fr.depth - 4;
        int mid = (u0 + u1) / 2;
        RichWorks.hall(fr, u0, u1, v0, v1, 1, 5, 2, GOLDEN, Material.CHERRY_PLANKS, false);
        for (int u : new int[] {u0 + 5, u1 - 5}) {
            fr.fill(u, u, 2, 4, v0 + 3, v1 - 1, Material.STRIPPED_CHERRY_WOOD);
        }
        fr.bed(u0 + 2, 2, v1 - 1, bed, FRONT);
        fr.bed(u1 - 2, 2, v1 - 1, bed, FRONT);
        fr.chest(u0 + 1, 2, v1 - 1, FRONT, loot);
        fr.chest(u1 - 1, 2, v1 - 1, FRONT, TerraLootTable.SHIPWRECK_TREASURE);
        fr.facing(u0 + 1, 2, v0 + 1, Material.LOOM, RIGHT);
        fr.set(u1 - 1, 2, v0 + 1, Material.BREWING_STAND);
        fr.set(u0 + 4, 2, v1 - 1, Material.DECORATED_POT);
        fr.set(u1 - 4, 2, v1 - 1, Material.DECORATED_POT);
        fr.fill(mid - 2, mid + 2, 2, 2, v0 + 2, v1 - 2, Material.PINK_CARPET);
        RichWorks.table(fr, mid, 2, v1 - 2);
        fr.spawn(mid, 2, v0 + 2, EntityType.VILLAGER);
        fr.spawn(mid - 2, 2, v0 + 2, EntityType.VILLAGER);
        fr.spawn(mid + 2, 2, v0 + 2, EntityType.VILLAGER);
    }

    private static void emperorHall(RichFrame fr, int mid, boolean elevator) {
        int u0 = mid - 11;
        int u1 = mid + 11;
        int v0 = fr.depth - 23;
        int v1 = fr.depth - 16;
        RichWorks.hall(fr, u0, u1, v0, v1, 3, 6, 3, GOLDEN, Material.POLISHED_BLACKSTONE_BRICKS, true);
        int floor = 4;
        // Bedchamber to one side, study to the other
        for (int u : new int[] {mid - 5, mid + 5}) {
            fr.fill(u, u, floor, floor + 3, v0 + 3, v1 - 1, Material.STRIPPED_MANGROVE_WOOD);
        }
        fr.bed(u0 + 1, floor, v1 - 1, Material.YELLOW_BED, FRONT);
        fr.bed(u0 + 2, floor, v1 - 1, Material.YELLOW_BED, FRONT);
        fr.set(u0 + 3, floor, v1 - 1, Material.GOLD_BLOCK);
        fr.chest(u0 + 4, floor, v1 - 1, FRONT, TerraLootTable.END_CITY_TREASURE);
        fr.chest(u0 + 1, floor, v0 + 1, RIGHT, TerraLootTable.ANCIENT_CITY);
        if (elevator) {
            // The shafts take up the back of the study, so its books line the front
            fr.fill(u1 - 4, u1 - 4, floor, floor + 2, v0 + 1, v0 + 1, Material.BOOKSHELF);
            fr.fill(u1 - 2, u1 - 2, floor, floor + 2, v0 + 1, v0 + 1, Material.BOOKSHELF);
            fr.fill(u1 - 5, u1 - 1, floor + 3, floor + 4, v1 - 1, v1 - 1, Material.BOOKSHELF);
            fr.chest(u1 - 5, floor, v0 + 3, FRONT, TerraLootTable.END_CITY_TREASURE);
            fr.chest(u1 - 1, floor, v0 + 2, LEFT, TerraLootTable.BASTION_TREASURE);
        }
        else {
            fr.fill(u1 - 3, u1 - 1, floor, floor + 2, v1 - 1, v1 - 1, Material.BOOKSHELF);
            fr.chest(u1 - 4, floor, v1 - 1, FRONT, TerraLootTable.END_CITY_TREASURE);
            fr.chest(u1 - 1, floor, v1 - 3, LEFT, TerraLootTable.BASTION_TREASURE);
        }
        fr.facing(u1 - 1, floor, v0 + 1, Material.LECTERN, LEFT);
        fr.set(u1 - 3, floor, v0 + 1, Material.CARTOGRAPHY_TABLE);
        // Private seat between treasures
        fr.fill(mid - 3, mid + 3, floor, floor, v1 - 2, v1 - 1, WAY);
        fr.stair(mid, floor + 1, v1 - 1, Material.CRIMSON_STAIRS, BACK);
        fr.set(mid - 1, floor + 1, v1 - 1, Material.GOLD_BLOCK);
        fr.set(mid + 1, floor + 1, v1 - 1, Material.GOLD_BLOCK);
        fr.lantern(mid - 3, floor + 1, v1 - 1, false);
        fr.lantern(mid + 3, floor + 1, v1 - 1, false);
        fr.chest(mid - 4, floor, v1 - 1, FRONT, TerraLootTable.BURIED_TREASURE);
        fr.fill(mid - 1, mid + 1, floor, floor, v0 + 1, v1 - 3, Material.RED_CARPET);
        fr.spawn(mid, floor, v0 + 2, EntityType.VILLAGER);
        fr.spawn(mid - 3, floor, v0 + 2, EntityType.VILLAGER);
        fr.spawn(mid + 3, floor, v0 + 2, EntityType.VILLAGER);
        fr.spawn(u0 + 2, floor, v0 + 2, EntityType.CAT);
    }
}

package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

/**
 * The celestial sanctum: a raised marble terrace carrying a round temple under
 * three tiers of roof, which stands above everything else in the city
 */
public final class SanctumPlot {
    // The floor of the temple, above the ground
    private static final int TERRACE = 5;

    private SanctumPlot() {
    }

    public static void build(@NotNull PopulatorDataAbstract data, @NotNull Random rand, int minX, int minZ,
                             int sizeX, int sizeZ, int groundY, @NotNull BlockFace front)
    {
        RichFrame fr = new RichFrame(data, minX, minZ, sizeX, sizeZ, groundY, front, false);
        int mid = (Math.min(fr.width, fr.depth) - 1) / 2;
        int reach = mid - 5;

        court(fr, rand, mid);
        terrace(fr, mid, reach);
        stairs(fr, mid, reach);

        int first = reach - 9;
        drum(fr, mid, first, TERRACE + 1, TERRACE + 10);
        roof(fr, mid, first + 4, first - 5, TERRACE + 11);
        drum(fr, mid, first - 4, TERRACE + 13, TERRACE + 22);
        roof(fr, mid, first, first - 9, TERRACE + 23);
        drum(fr, mid, first - 8, TERRACE + 25, TERRACE + 33);
        spire(fr, mid, first - 4, TERRACE + 34);
        inside(fr, mid, first);
        fr.finish();
    }

    private static void court(RichFrame fr, Random rand, int mid) {
        for (int u = 0; u < fr.width; u++) {
            for (int v = 0; v < fr.depth; v++) {
                fr.fill(u, u, 1, 12, v, v, Material.AIR);
                boolean way = Math.abs(u - mid) <= 2 || Math.abs(v - mid) <= 2;
                fr.set(u, 0, v, way ? Material.SMOOTH_QUARTZ
                        : (u + v) % 7 == 0 ? Material.POLISHED_DIORITE : Material.SMOOTH_STONE);
            }
        }
        // Marble pillars and old pines in the four corners
        for (int u : new int[] {4, fr.width - 5}) {
            for (int v : new int[] {4, fr.depth - 5}) {
                fr.fill(u - 1, u + 1, 1, 1, v - 1, v + 1, Material.POLISHED_DIORITE);
                fr.fill(u, u, 2, 10, v, v, Material.QUARTZ_PILLAR);
                fr.set(u, 11, v, Material.CHISELED_QUARTZ_BLOCK);
                fr.fence(u, 12, v, Material.DIORITE_WALL);
                pine(fr, u < mid ? u + 6 : u - 6, v, 6 + rand.nextInt(3));
                // Bronze incense burners
                int b = v < mid ? v + 6 : v - 6;
                fr.set(u, 1, b, Material.CAULDRON);
            }
        }
    }

    private static void pine(RichFrame fr, int u, int v, int height) {
        fr.set(u, 0, v, Material.ROOTED_DIRT);
        fr.fill(u, u, 1, height, v, v, Material.SPRUCE_LOG);
        for (int h = 3; h <= height + 1; h++) {
            int r = h > height ? 0 : (height - h) % 2 == 0 ? 1 : 2;
            for (int a = -r; a <= r; a++) {
                for (int b = -r; b <= r; b++) {
                    if (Math.abs(a) + Math.abs(b) <= r && (a != 0 || b != 0 || h > height)) {
                        fr.data(u + a, h, v + b, "minecraft:spruce_leaves[persistent=true]");
                    }
                }
            }
        }
    }

    // Two steps of white marble, each with its balustrade
    private static void terrace(RichFrame fr, int mid, int reach) {
        for (int u = mid - reach; u <= mid + reach; u++) {
            for (int v = mid - reach; v <= mid + reach; v++) {
                double r = Math.hypot(u - mid, v - mid);
                if (r > reach + 0.5) {
                    continue;
                }
                boolean upper = r <= reach - 3.5;
                fr.fill(u, u, 1, upper ? TERRACE : 2, v, v, Material.QUARTZ_BLOCK);
                boolean rim = upper ? r > reach - 4.8 : r > reach - 0.8;
                int top = upper ? TERRACE : 2;
                if (rim) {
                    fr.set(u, top, v, Material.CHISELED_QUARTZ_BLOCK);
                    fr.fence(u, top + 1, v, Material.DIORITE_WALL);
                }
                else {
                    fr.set(u, top, v, (int) r % 5 == 0 ? Material.POLISHED_DIORITE : Material.SMOOTH_QUARTZ);
                }
            }
        }
    }

    // A flight up each side, cut through both balustrades
    private static void stairs(RichFrame fr, int mid, int reach) {
        BlockFace[] uphill = {RichFrame.BACK, RichFrame.FRONT, RichFrame.RIGHT, RichFrame.LEFT};
        for (int side = 0; side < 4; side++) {
            // From the top step outwards, one block down at a time
            for (int out = 0; out <= 9; out++) {
                int away = reach - 5 + out;
                int height = Math.min(TERRACE, TERRACE - (out - 3));
                for (int across = -3; across <= 3; across++) {
                    int u = side < 2 ? mid + across : side == 2 ? mid - away : mid + away;
                    int v = side < 2 ? (side == 0 ? mid - away : mid + away) : mid + across;
                    if (height < 1) {
                        continue;
                    }
                    fr.fill(u, u, height + 1, TERRACE + 2, v, v, Material.AIR);
                    fr.fill(u, u, 1, height, v, v, Material.QUARTZ_BLOCK);
                    if (Math.abs(across) == 3) {
                        fr.fence(u, height + 1, v, Material.DIORITE_WALL);
                    }
                    else if (height < TERRACE || out == 3) {
                        fr.stair(u, height, v, Material.QUARTZ_STAIRS, uphill[side]);
                    }
                }
            }
        }
    }

    // A round wall of red columns and lattice, with a doorway to each side
    private static void drum(RichFrame fr, int mid, int r, int from, int to) {
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                double dist = Math.hypot(a, b);
                if (dist > r + 0.4 || dist <= r - 0.9) {
                    continue;
                }
                double turn = (Math.atan2(b, a) / (2 * Math.PI) + 1) % 1 * 24;
                boolean column = Math.abs(turn - Math.round(turn)) * 2 * Math.PI * r / 24 < 0.7;
                boolean door = from == TERRACE + 1 && (Math.abs(a) <= 1 || Math.abs(b) <= 1);
                for (int h = from; h <= to; h++) {
                    if (door && h < from + 4) {
                        continue;
                    }
                    if (column || h == to) {
                        fr.set(mid + a, h, mid + b, RichWorks.POST);
                    }
                    else if (h == to - 1) {
                        fr.set(mid + a, h, mid + b, Material.LAPIS_BLOCK);
                    }
                    else if (h > from + 1 && h < to - 2) {
                        fr.fence(mid + a, h, mid + b, RichWorks.LATTICE);
                    }
                    else {
                        fr.set(mid + a, h, mid + b, Material.RED_TERRACOTTA);
                    }
                }
            }
        }
    }

    // A skirt of blue tiles from the eaves in to the next drum
    private static void roof(RichFrame fr, int mid, int outer, int inner, int y) {
        for (int a = -outer; a <= outer; a++) {
            for (int b = -outer; b <= outer; b++) {
                double dist = Math.hypot(a, b);
                double in = outer + 0.4 - dist;
                if (in < 0 || dist < inner) {
                    continue;
                }
                int u = mid + a;
                int v = mid + b;
                if (in < 1.2) {
                    fr.slab(u, y, v, Material.DARK_PRISMARINE_SLAB, true);
                    continue;
                }
                int rise = (int) ((in - 1) / 2);
                fr.fill(u, u, y + Math.max(0, rise - 1), y + rise, v, v, Material.DARK_PRISMARINE);
                if (in % 2 >= 1.2 || in % 2 < 0.2) {
                    fr.slab(u, y + rise + 1, v, Material.DARK_PRISMARINE_SLAB, false);
                }
            }
        }
        // Lanterns under the eaves
        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.5) * Math.PI / 4;
            int a = (int) Math.round((outer - 1.5) * Math.cos(angle));
            int b = (int) Math.round((outer - 1.5) * Math.sin(angle));
            fr.lantern(mid + a, y - 1, mid + b, true);
        }
    }

    // The tall cone of the top roof and its gilded knob
    private static void spire(RichFrame fr, int mid, int r, int y) {
        int layers = 2 * r;
        for (int i = 0; i <= layers; i++) {
            double across = r + 0.4 - r * Math.pow(i / (double) layers, 0.85);
            int whole = (int) Math.ceil(across);
            for (int a = -whole; a <= whole; a++) {
                for (int b = -whole; b <= whole; b++) {
                    double dist = Math.hypot(a, b);
                    if (dist > across) {
                        continue;
                    }
                    fr.set(mid + a, y + i, mid + b, i == 0 ? Material.LAPIS_BLOCK : Material.DARK_PRISMARINE);
                }
            }
        }
        int top = y + layers + 1;
        fr.fill(mid - 1, mid + 1, top, top, mid - 1, mid + 1, Material.GOLD_BLOCK);
        fr.fill(mid, mid, top + 1, top + 3, mid, mid, Material.GOLD_BLOCK);
        fr.fence(mid, top + 4, mid, Material.MANGROVE_FENCE);
    }

    private static void inside(RichFrame fr, int mid, int r) {
        int floor = TERRACE;
        for (int a = -r + 1; a <= r - 1; a++) {
            for (int b = -r + 1; b <= r - 1; b++) {
                double dist = Math.hypot(a, b);
                if (dist < r - 0.9) {
                    fr.set(mid + a, floor, mid + b, (int) dist % 3 == 0 ? Material.CHISELED_QUARTZ_BLOCK
                            : Material.POLISHED_DIORITE);
                }
            }
        }
        // Four great columns carrying the upper drums
        int off = (int) Math.round((r - 8) * 0.7) + 1;
        for (int a : new int[] {-off, off}) {
            for (int b : new int[] {-off, off}) {
                fr.fill(mid + a, mid + a, floor + 1, floor + 24, mid + b, mid + b, RichWorks.POST);
                fr.lantern(mid + a - Integer.signum(a), floor + 9, mid + b, false);
                fr.set(mid + a - Integer.signum(a), floor + 8, mid + b, RichWorks.POST);
            }
        }
        // The altar, open to the height of the roof
        fr.fill(mid - 2, mid + 2, floor + 1, floor + 1, mid - 2, mid + 2, Material.SMOOTH_QUARTZ);
        fr.fill(mid - 1, mid + 1, floor + 2, floor + 2, mid - 1, mid + 1, Material.QUARTZ_BLOCK);
        fr.set(mid, floor + 3, mid, Material.CHISELED_QUARTZ_BLOCK);
        fr.lantern(mid, floor + 4, mid, false);
        for (int a : new int[] {-2, 2}) {
            for (int b : new int[] {-2, 2}) {
                fr.set(mid + a, floor + 2, mid + b, Material.CAULDRON);
            }
        }
    }
}

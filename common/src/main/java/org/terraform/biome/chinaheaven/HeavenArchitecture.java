package org.terraform.biome.chinaheaven;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

/**
 * The pieces standing on the summits: palaces and pavilions of white jade and
 * gold, lotus pools, cranes, dragons and blossom. Offsets are from the middle of
 * a piece, with y counted up from the ground block. No piece reaches further
 * than 15 blocks.
 */
final class HeavenArchitecture {
    private static final String POST = "stripped_mangrove_log";
    private static final String LATTICE = "birch_fence";

    private final PopulatorDataAbstract data;
    private final int x;
    private final int y;
    private final int z;

    private HeavenArchitecture(PopulatorDataAbstract data, int x, int y, int z) {
        this.data = data;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    // Two marble terraces and three storeys under sweeping golden-edged roofs
    static void palace(@NotNull PopulatorDataAbstract data, int x, int y, int z) {
        HeavenArchitecture a = new HeavenArchitecture(data, x, y, z);
        a.square(6, 1, "smooth_quartz");
        a.square(5, 2, "quartz_bricks");
        for (int d = -2; d <= 2; d++) {
            for (int side = 0; side < 4; side++) {
                a.stair(side, d, 7, 1, "quartz_stairs", true);
                a.stair(side, d, 6, 2, "quartz_stairs", true);
            }
        }
        a.walls(4, 3, 7);
        a.square(4, 8, "birch_planks");
        a.walls(3, 9, 13);
        a.roof(6, 8, 3, "prismarine_brick");
        a.square(3, 14, "birch_planks");
        a.walls(2, 15, 19);
        a.roof(5, 14, 2, "prismarine_brick");
        a.square(2, 20, "birch_planks");
        a.roof(4, 20, 0, "prismarine_brick");
        for (int sx = -3; sx <= 3; sx += 6) {
            for (int sz = -3; sz <= 3; sz += 6) {
                a.set(sx, 7, sz, "lantern[hanging=true]");
                a.set(sx * 2, 2, sz * 2, "gold_block");
                a.set(sx * 2, 3, sz * 2, "end_rod");
            }
        }
        a.set(0, 3, 0, "gold_block");
        a.set(0, 4, 0, "pearlescent_froglight");
    }

    static void pavilion(@NotNull PopulatorDataAbstract data, int x, int y, int z) {
        HeavenArchitecture a = new HeavenArchitecture(data, x, y, z);
        a.square(2, 1, "smooth_quartz");
        for (int sx = -2; sx <= 2; sx += 4) {
            for (int sz = -2; sz <= 2; sz += 4) {
                for (int h = 2; h <= 5; h++) {
                    a.set(sx, h, sz, "quartz_pillar");
                }
            }
        }
        a.square(2, 6, "birch_planks");
        a.roof(3, 6, 0, "prismarine_brick");
        a.set(0, 5, 0, "lantern[hanging=true]");
    }

    // Held in on all sides and underneath, so the water stays put
    static void pool(@NotNull PopulatorDataAbstract data, int x, int y, int z) {
        HeavenArchitecture a = new HeavenArchitecture(data, x, y, z);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    a.set(dx, 0, dz, "gold_block");
                    continue;
                }
                a.set(dx, -1, dz, "sea_lantern");
                a.set(dx, 0, dz, "water");
                if ((dx + dz & 1) == 0 && (dx != 0 || dz != 0)) {
                    a.set(dx, 1, dz, "lily_pad");
                }
            }
        }
    }

    // A crane with raised wings, standing in its pool and facing outwards
    static void crane(@NotNull PopulatorDataAbstract data, int x, int y, int z, int facing) {
        HeavenArchitecture a = new HeavenArchitecture(data, x, y, z);
        for (int leg = -1; leg <= 1; leg += 2) {
            a.set(leg, 0, 0, "gold_block");
            for (int h = 1; h <= 3; h++) {
                a.set(leg, h, 0, "end_rod");
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                a.set(dx, 4, dz * facing, "white_concrete");
            }
        }
        for (int wing = 2; wing <= 5; wing++) {
            for (int side = -wing; side <= wing; side += 2 * wing) {
                a.set(side, 3 + wing, 0, "white_concrete");
                a.set(side, 3 + wing, -facing, wing == 5 ? "black_concrete" : "white_concrete");
                a.set(side, 2 + wing, 0, "white_concrete");
            }
        }
        a.set(0, 4, -2 * facing, "black_concrete");
        a.set(0, 5, -3 * facing, "black_concrete");
        for (int h = 5; h <= 8; h++) {
            a.set(0, h, 2 * facing, "white_concrete");
        }
        a.set(0, 9, 2 * facing, "red_concrete");
        a.set(0, 8, 3 * facing, "gold_block");
    }

    // A golden dragon circling the palace, its head reared
    static void dragon(@NotNull PopulatorDataAbstract data, int x, int y, int z) {
        HeavenArchitecture a = new HeavenArchitecture(data, x, y, z);
        int dx = 0;
        int dy = 0;
        int dz = 0;
        for (int i = 0; i <= 130; i++) {
            double t = i / 130.0;
            double angle = t * Math.PI * 1.7;
            dx = (int) Math.round(Math.cos(angle) * 12);
            dz = (int) Math.round(Math.sin(angle) * 12);
            dy = (int) Math.round(14 + 8 * t + 2.5 * Math.sin(t * Math.PI * 7));
            a.set(dx, dy, dz, i % 9 == 0 ? "emerald_block" : "gold_block");
            if (t > 0.12) {
                a.set(dx, dy + 1, dz, "gold_block");
            }
            if (i % 4 == 0) {
                a.set(dx, dy + 2, dz, "red_nether_brick_wall");
            }
        }
        for (int ox = -1; ox <= 1; ox++) {
            for (int oz = -1; oz <= 1; oz++) {
                for (int h = 0; h <= 2; h++) {
                    a.set(dx + ox, dy + h, dz + oz, "gold_block");
                }
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            a.set(dx + side, dy + 2, dz + side, "sea_lantern");
            a.set(dx + side, dy + 3, dz, "end_rod");
            a.set(dx + side, dy + 4, dz, "end_rod");
        }
    }

    // A peach in flower, with lights among the petals
    static void blossom(@NotNull PopulatorDataAbstract data, int x, int y, int z) {
        // Never in mid air or on a cloud
        Material ground = data.getType(x, y, z);
        if (!ground.isSolid() || ground.name().endsWith("GLASS")) {
            return;
        }
        HeavenArchitecture a = new HeavenArchitecture(data, x, y, z);
        for (int h = 1; h <= 4; h++) {
            a.set(0, h, 0, "cherry_log");
        }
        for (int ox = -2; ox <= 2; ox++) {
            for (int oz = -2; oz <= 2; oz++) {
                int reach = Math.abs(ox) + Math.abs(oz);
                if (reach < 4) {
                    a.set(ox, 5, oz, reach == 2 && ox * oz != 0
                                     ? "pearlescent_froglight" : "cherry_leaves[persistent=true]");
                }
                if (reach < 3) {
                    a.set(ox, 6, oz, "cherry_leaves[persistent=true]");
                }
            }
        }
    }

    // Red posts and golden beam, lattice windows and a wide opening in each side
    private void walls(int half, int from, int to) {
        for (int d = -half; d <= half; d++) {
            for (int h = from; h <= to; h++) {
                for (int side = 0; side < 4; side++) {
                    boolean alongX = side % 2 == 0;
                    String type = "smooth_quartz";
                    if (h == to) {
                        type = "gold_block";
                    }
                    else if (Math.abs(d) == half || Math.abs(d) == 2) {
                        type = POST;
                    }
                    else if (Math.abs(d) < 2) {
                        type = "air";
                    }
                    else if (h == from + 1) {
                        type = LATTICE + (alongX ? "[east=true,west=true]" : "[north=true,south=true]");
                    }
                    ring(side, d, half, h, type);
                }
            }
        }
    }

    /**
     * Tiers of jade tiles rising towards the middle, closed all the way, with
     * golden ridges sweeping up at the corners and a gilded finial
     *
     * @param inner leave a hole this wide for the storey above, 0 for none
     */
    private void roof(int half, int from, int inner, String tile) {
        int h = from;
        for (int r = half; r > inner; r--, h++) {
            for (int d = -r + 1; d < r; d++) {
                for (int side = 0; side < 4; side++) {
                    stair(side, d, r, h, tile + "_stairs", false);
                }
            }
            for (int sx = -r; sx <= r; sx += 2 * r) {
                for (int sz = -r; sz <= r; sz += 2 * r) {
                    set(sx, h, sz, "gold_block");
                    if (r == half) {
                        set(sx + Integer.signum(sx), h + 1, sz + Integer.signum(sz), "gold_block");
                        set(sx, h + 1, sz, "gold_block");
                        set(sx + Integer.signum(sx), h + 2, sz + Integer.signum(sz), "end_rod");
                    }
                }
            }
        }
        if (inner == 0) {
            set(0, h, 0, "gold_block");
            set(0, h + 1, 0, "gold_block");
            set(0, h + 2, 0, "pearlescent_froglight");
            set(0, h + 3, 0, "end_rod");
        }
    }

    private void square(int half, int h, String type) {
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                set(dx, h, dz, type);
            }
        }
    }

    // d runs along the side, out is the distance from the middle
    private void ring(int side, int d, int out, int h, String type) {
        switch (side) {
            case 0 -> set(d, h, -out, type);
            case 1 -> set(out, h, d, type);
            case 2 -> set(d, h, out, type);
            default -> set(-out, h, d, type);
        }
    }

    // A stair rising towards the middle
    private void stair(int side, int d, int out, int h, String type, boolean step) {
        String facing = switch (side) {
            case 0 -> "south";
            case 1 -> "west";
            case 2 -> "north";
            default -> "east";
        };
        ring(side, d, out, h, type + "[facing=" + facing + (step ? "]" : ",half=bottom]"));
    }

    private void set(int dx, int h, int dz, String block) {
        data.setBlockData(x + dx, y + h, z + dz, Bukkit.createBlockData("minecraft:" + block));
    }
}

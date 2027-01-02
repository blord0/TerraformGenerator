package org.terraform.backrooms;

import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.main.config.TConfig;

import static org.terraform.backrooms.Blocks.*;

/**
 * One enormous building or hall for each level, rare enough to be a find. They
 * are up to 133 blocks wide and use the whole height of the level. Each has ways
 * in where the open grid lines meet it, 24 blocks either side of the middle, and
 * never stands where a door is.
 */
final class Landmarks {
    private static final int GRID = BackroomsDoors.GRID;
    private static final int PLACE = 144;
    private static final int CITY_PLACE = 96;
    /**
     * Height of the floating palace's floor
     */
    private static final int PALACE = 24;

    private static final BlockData YELLOW = of("YELLOW_WOOL");
    private static final BlockData WALLPAPER = of("BAMBOO_PLANKS", "SMOOTH_SANDSTONE");
    private static final BlockData WAINSCOT = of("YELLOW_TERRACOTTA");
    private static final BlockData OLD_CARPET = of("BROWN_WOOL");
    private static final BlockData HAZARD = of("YELLOW_CONCRETE");
    private static final BlockData ROADWAY = of("GRAY_CONCRETE");
    private static final BlockData TABLE = of("STRIPPED_SPRUCE_WOOD", "SPRUCE_PLANKS");
    private static final BlockData OFFICE_CARPET = of("CYAN_WOOL");
    private static final BlockData FENCE = of("DARK_OAK_FENCE");
    private static final BlockData MALL_PINK = of("PINK_TERRACOTTA");
    private static final BlockData MALL_BLUE = of("LIGHT_BLUE_TERRACOTTA");
    private static final BlockData SKYLIGHT = of("WHITE_STAINED_GLASS");
    private static final BlockData PLANT = leaves("AZALEA_LEAVES", "OAK_LEAVES");
    private static final BlockData PANEL = of("STRIPPED_DARK_OAK_WOOD", "DARK_OAK_PLANKS");
    private static final BlockData CURTAIN = of("RED_WOOL");
    private static final BlockData GILT = of("YELLOW_TERRACOTTA");
    private static final BlockData POOL_TILE = of("PRISMARINE_BRICKS");
    private static final BlockData POOL_LINE = of("BLUE_TERRACOTTA");
    private static final BlockData POOL_WALL = of("QUARTZ_BRICKS");
    private static final BlockData PINK_GLASS = of("PINK_STAINED_GLASS");
    private static final BlockData PURPLE_GLASS = of("PURPLE_STAINED_GLASS");
    private static final BlockData TOY_RED = of("RED_CONCRETE");
    private static final BlockData TOY_BLUE = of("BLUE_CONCRETE");
    private static final BlockData TOY_YELLOW = of("YELLOW_CONCRETE");
    private static final BlockData TOY_PURPLE = of("PURPLE_CONCRETE");
    private static final BlockData CLOUD = of("WHITE_WOOL");
    private static final BlockData BLUE_GLASS = of("LIGHT_BLUE_STAINED_GLASS");
    private static final BlockData MOSS = of("MOSS_BLOCK", "GRASS_BLOCK");
    private static final BlockData MOSS_CARPET = of("MOSS_CARPET", "AIR");
    private static final BlockData MOSSY_BRICKS = of("MOSSY_STONE_BRICKS");
    private static final BlockData COBBLE = of("COBBLESTONE");
    private static final BlockData SAND = of("SAND");
    private static final BlockData TRUNK = of("OAK_LOG");
    private static final BlockData GREEN_TILE = of("GREEN_TERRACOTTA");
    private static final BlockData GLOW = of("ORANGE_STAINED_GLASS");
    private static final BlockData SHIP_RED = of("RED_TERRACOTTA");
    private static final BlockData PLANKING = of("SPRUCE_PLANKS");

    private static final BlockData[] QUARTZ_STAIRS = stairs("quartz");
    private static final BlockData[] WOOD_STAIRS = stairs("dark_oak");
    private static final BlockData[] TOY_STAIRS = stairs("birch");
    private static final BlockData[] STONE_STAIRS = stairs("stone_brick");
    private static final BlockData[] BRICK_STAIRS = stairs("brick");
    private static final BlockData[] OFFICE_CHAIRS = {
            state("dark_oak_stairs[facing=north]"), state("dark_oak_stairs[facing=south]"),
            state("dark_oak_stairs[facing=west]"), state("dark_oak_stairs[facing=east]")
    };
    private static final BlockData SHELF_SLAB = state("spruce_slab[type=bottom]");

    private Landmarks() {
    }

    // Rising to the east, and to the west
    private static BlockData[] stairs(String type) {
        return new BlockData[] {state(type + "_stairs[facing=east]"), state(type + "_stairs[facing=west]")};
    }

    /**
     * The city's blocks lie between its roads and not between the grid lines, so
     * what stands on them is this much further on
     */
    static int offset(@NotNull BackroomsLevel level) {
        return level == BackroomsLevel.MEADOW ? 32 : 0;
    }

    /**
     * Whether there is a door inside an area, not counting its edges
     */
    static boolean hasDoor(long seed, int x, int z, int width, int depth) {
        for (int i = (Math.floorDiv(x, GRID) + 1) * GRID; i < x + width; i += GRID) {
            for (int j = (Math.floorDiv(z, GRID) + 1) * GRID; j < z + depth; j += GRID) {
                if (BackroomsDoors.isDoor(seed, i, j)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int cell() {
        int spacing = TConfig.c.BACKROOMS_LANDMARK_SPACING;
        return spacing <= 0 ? 0 : Math.max(2, spacing / 96) * 96;
    }

    private static int width(@NotNull BackroomsLevel level) {
        return level == BackroomsLevel.MEADOW ? CITY_PLACE : PLACE;
    }

    /**
     * The corner of the place of the landmark in the same square as a block
     */
    private static int @Nullable [] place(long seed, @NotNull BackroomsLevel level, int x, int z) {
        int cell = cell();
        if (cell == 0) {
            return null;
        }
        int offset = offset(level);
        int cellX = Math.floorDiv(x - offset, cell);
        int cellZ = Math.floorDiv(z - offset, cell);
        int width = width(level);
        // The city only has room between its roads, which are further apart along x
        int step = level == BackroomsLevel.MEADOW ? CITY_PLACE : GRID;
        for (int attempt = 0; attempt < 8; attempt++) {
            long h = BackroomsDoors.mix(seed + 211 + attempt * 37L + level.ordinal() * 104729L, cellX, cellZ);
            int atX = cellX * cell + offset + step * (int) Math.floorMod(h, (long) ((cell - width) / step + 1));
            int atZ = cellZ * cell + offset + GRID * (int) Math.floorMod(h >>> 20, (long) ((cell - PLACE) / GRID + 1));
            if (!hasDoor(seed, atX, atZ, width, PLACE)) {
                return new int[] {atX, atZ};
            }
        }
        return null;
    }

    /**
     * Whether a landmark takes up part of an area that lies inside one square
     */
    static boolean overlaps(long seed, @NotNull BackroomsLevel level, int x, int z, int width, int depth) {
        int[] at = place(seed, level, x, z);
        return at != null && x < at[0] + width(level) && x + width > at[0] && z < at[1] + PLACE && z + depth > at[1];
    }

    /**
     * The landmark whose place a block is in, or null. All of a chunk is always
     * in the same place.
     */
    static @Nullable Footprint find(long seed, @NotNull BackroomsLevel level, int x, int z) {
        int[] at = place(seed, level, x, z);
        if (at == null || x < at[0] || x >= at[0] + width(level) || z < at[1] || z >= at[1] + PLACE) {
            return null;
        }
        return switch (level) {
            case MEADOW -> new Footprint(at[0] + 40, at[1] + 64, 38, 62);
            // Leaves the concourses and galleries around it whole
            case MALL -> new Footprint(at[0] + 72, at[1] + 72, 62, 62);
            default -> new Footprint(at[0] + 72, at[1] + 72, 66, 66);
        };
    }

    /**
     * Where the four food chests are: blocks from the middle to either side
     * along x and z, and the height
     */
    static int @NotNull [] chest(@NotNull BackroomsLevel level) {
        return switch (level) {
            case LOBBY -> new int[] {36, 36, 0};
            case GARAGE -> new int[] {58, 58, 1};
            case OFFICES -> new int[] {50, 50, 1};
            case MALL -> new int[] {46, 46, 1};
            case HOTEL -> new int[] {60, 50, 1};
            case POOLROOMS -> new int[] {60, 60, 1};
            case STILL_WATER -> new int[] {40, 30, 1};
            case PLAYGROUND -> new int[] {10, 10, 1};
            case SKY_ROOMS -> new int[] {12, 12, PALACE + 1};
            case MEADOW -> new int[] {33, 40, 1};
            case LIBRARY -> new int[] {36, 36, 1};
            case STATION -> new int[] {36, 8, 1};
            case PIPEWORKS -> new int[] {36, 36, 1};
            case DRY_SEA -> new int[] {12, 7, 1};
        };
    }

    /**
     * Builds this column of a landmark, which it has to be part of
     */
    static void build(@NotNull Column c, @NotNull BackroomsLevel level, @NotNull Footprint at) {
        int u = c.x - at.x();
        int v = c.z - at.z();
        int edge = at.fromEdge(c.x, c.z);
        if (level.isOpen()) {
            c.fill(-BackroomsLevel.UNDERFLOOR, -1, shell(level).under());
        }
        switch (level) {
            case LOBBY -> grandLobby(c, u, v, edge);
            case GARAGE -> spiral(c, u, v, edge);
            case OFFICES -> boardroom(c, u, v, edge);
            case MALL -> atrium(c, u, v, edge);
            case HOTEL -> ballroom(c, u, v, edge);
            case POOLROOMS -> swimmingHall(c, u, v, edge);
            case STILL_WATER -> cathedral(c, u, v, edge);
            case PLAYGROUND -> castle(c, u, v, edge);
            case SKY_ROOMS -> palace(c, u, v);
            case MEADOW -> towerBlock(c, u, v, edge);
            case LIBRARY -> rotunda(c, u, v, edge);
            case STATION -> terminus(c, u, v, edge);
            case PIPEWORKS -> reactor(c, u, v);
            case DRY_SEA -> liner(c, u, v);
        }
        int[] chest = chest(level);
        if (Math.abs(u) == chest[0] && Math.abs(v) == chest[1]) {
            if (level == BackroomsLevel.STILL_WATER) {
                c.set(chest[2] - 1, QUARTZ);
            }
            c.set(chest[2], Stashes.CHEST);
            c.fill(chest[2] + 1, chest[2] + 2, AIR);
        }
    }

    // ---- Parts

    /**
     * Position along the nearest side, from its middle
     */
    private static int alongSide(int u, int v, int halfX, int edge) {
        return Math.abs(halfX - Math.abs(u) == edge ? v : u);
    }

    private static boolean isGate(int along) {
        return Math.abs(along - 24) <= 3;
    }

    private static void wall(Column c, int along, int gate, BlockData wall, BlockData trim) {
        c.fill(isGate(along) ? gate + 1 : 1, c.headroom, wall);
        if (!isGate(along)) {
            c.set(1, trim);
        }
        else {
            c.set(gate + 1, trim);
        }
    }

    private static void dig(Column c, int depth, BlockData floor) {
        if (depth > 0) {
            c.fill(1 - depth, 0, AIR);
        }
        c.set(-depth, floor);
    }

    /**
     * Flights of stairs one above the other, each between two floors, going
     * east in turns on either of two lanes. Clears its own way through floors.
     *
     * @param step which step this is, from 1 to storey
     * @param lane 1 for even flights, -1 for odd ones
     */
    private static void flights(Column c, int step, int lane, int from, int storey, int count,
                                BlockData[] stairs, BlockData solid)
    {
        if (step < 1 || step > storey || lane == 0) {
            return;
        }
        for (int k = lane > 0 ? 0 : 1; k < count; k += 2) {
            int base = from + k * storey;
            c.fill(Math.max(base + 1, base + step - 1), base + step - 1, solid);
            c.set(base + step, stairs[0]);
            c.fill(base + step + 1, base + step + 4, AIR);
        }
    }

    private static int lattice(int a, int size) {
        int r = Math.floorMod(a, size);
        return Math.min(r, size - r);
    }

    private static int square(int a, int b) {
        return a * a + b * b;
    }

    /**
     * Angle around the middle, from 0 up to 1
     */
    private static double turn(int u, int v) {
        double a = Math.atan2(v, u) / (2 * Math.PI);
        return a < 0 ? a + 1 : a;
    }

    /**
     * A ramp winding up around the middle four floors to a turn, half a block at
     * a time
     */
    private static void helix(Column c, int u, int v, double r, double inner, double outer, int storey, int top,
                              BlockData solid, BlockData rail)
    {
        if (r < inner || r >= outer) {
            return;
        }
        double start = turn(u, v) * 4 * storey;
        for (double h = start; h <= top + 0.5; h += 4 * storey) {
            int halves = (int) (h * 2);
            int y = halves / 2;
            if (y > 0) {
                c.set(y, solid);
            }
            if ((halves & 1) == 1) {
                c.set(y + 1, SHELF_SLAB);
            }
            if (r < inner + 1) {
                c.set(y + 1, solid);
                c.set(y + 2, rail);
            }
        }
    }

    // Whether the ramp is level with the floor next to it here
    private static boolean meets(int u, int v, int storey, int floor) {
        double start = turn(u, v) * 4 * storey;
        double off = Math.floorMod((int) Math.round(start - floor) + 2 * storey, 4 * storey) - 2 * storey;
        return Math.abs(off) <= 1;
    }

    // ---- The first stack

    /**
     * Terraces going down to a reception nobody is at
     */
    private static void grandLobby(Column c, int u, int v, int edge) {
        if (Math.floorMod(c.x, 6) <= 1 && Math.floorMod(c.z, 6) == 3) {
            c.ceiling(WARM_LAMP);
        }
        int along = alongSide(u, v, 66, edge);
        if (edge == 0) {
            wall(c, along, 4, WALLPAPER, WAINSCOT);
            return;
        }
        int reach = Math.max(Math.abs(u), Math.abs(v));
        int depth = reach > 46 ? 0 : reach > 30 ? 1 : reach > 20 ? 2 : 3;
        boolean rim = reach == 46 || reach == 30 || reach == 20;
        dig(c, depth, rim ? OLD_CARPET : (Math.floorDiv(u, 4) + Math.floorDiv(v, 4) & 1) == 0
                ? YELLOW : WAINSCOT);
        if (lattice(u - 6, 12) <= 1 && lattice(v - 6, 12) <= 1 && reach > 14) {
            c.fill(1 - depth, c.headroom, WALLPAPER);
            c.set(1 - depth, WAINSCOT);
            return;
        }
        double r = Math.sqrt(square(u, v));
        if (r >= 8 && r < 10 && Math.abs(u) > 2) {
            // The desk
            c.set(1 - depth, r < 9 ? TABLE : PANEL);
        }
        else if (r < 2.5) {
            c.fill(1 - depth, c.headroom, r < 1 ? WARM_LAMP : PANEL);
        }
    }

    /**
     * A ramp that winds down and in, and then just ends
     */
    private static void spiral(Column c, int u, int v, int edge) {
        if (lattice(c.x, 12) == 0 && lattice(c.z, 12) <= 1) {
            c.ceiling(SEA_LANTERN);
        }
        if (edge == 0) {
            wall(c, alongSide(u, v, 66, edge), 4, LIGHT_GRAY, HAZARD);
            return;
        }
        double r = Math.sqrt(square(u, v));
        if (r >= 58) {
            return;
        }
        if (r < 8) {
            dig(c, 3, r < 7 && r >= 6 ? HAZARD : ROADWAY);
            if (r < 2) {
                c.fill(-2, c.headroom, LIGHT_GRAY);
            }
            return;
        }
        double a = turn(u, v);
        double t = r / 15 - a;
        int coil = (int) Math.floor(t);
        double across = t - coil;
        // How many times round from here to the middle
        double turns = coil + a;
        int depth = Math.max(0, Math.min(3, 3 - (int) Math.floor((turns - 0.2) * 1.2)));
        if (across < 0.1 && r < 52) {
            // A kerb between one round and the next, with pillars on it
            dig(c, depth, ROADWAY);
            boolean pillar = Math.floorMod((int) (a * r * 2 * Math.PI), 14) < 2;
            c.fill(1 - depth, pillar ? c.headroom : 1, pillar ? LIGHT_GRAY : HAZARD);
            return;
        }
        boolean line = Math.abs(across - 0.55) < 0.04 && Math.floorMod((int) (a * r * 2 * Math.PI), 9) < 5;
        dig(c, depth, line ? WHITE : ROADWAY);
    }

    /**
     * One meeting table for about three hundred people
     */
    private static void boardroom(Column c, int u, int v, int edge) {
        if (Math.floorMod(c.z, 6) == 0 && Math.floorMod(c.x, 6) <= 2) {
            c.ceiling(SOFT_LAMP);
        }
        int along = alongSide(u, v, 66, edge);
        if (edge == 0) {
            c.fill(isGate(along) ? 5 : 1, c.headroom, along % 6 == 0 || isGate(along) ? WHITE : GLASS);
            return;
        }
        double r = Math.sqrt(square(u, v));
        if (r < 54) {
            c.set(0, r >= 52 || r < 28 && r >= 27 ? WHITE : OFFICE_CARPET);
        }
        // Gaps to get to the middle through
        if (Math.min(Math.abs(u), Math.abs(v)) <= 2 || isGate(Math.abs(u)) || isGate(Math.abs(v))) {
            return;
        }
        if (r >= 38 && r < 42) {
            c.set(1, TABLE);
            if (r >= 40 && r < 41 && c.roll(71, c.x, c.z) < 6) {
                c.set(2, BLACK);
            }
        }
        else if ((r >= 36 && r < 37 || r >= 43 && r < 44) && (u + v & 1) == 0) {
            boolean outside = r > 40;
            boolean sideways = Math.abs(u) > Math.abs(v);
            c.set(1, chair(sideways ? 2 : 0, sideways ? u > 0 == outside : v > 0 == outside));
        }
        else if (Math.max(Math.abs(u), Math.abs(v)) == 5) {
            // Screens, all switched off
            c.fill(2, c.headroom, BLACK);
        }
    }

    private static BlockData chair(int axis, boolean positive) {
        return OFFICE_CHAIRS[axis + (positive ? 1 : 0)];
    }

    /**
     * Three floors of galleries around a dry fountain under a dome of glass
     */
    private static void atrium(Column c, int u, int v, int edge) {
        c.glow();
        double r = Math.sqrt(square(u, v));
        int ring = (int) r;
        int off = Math.abs(v);
        c.set(0, ring % 8 == 0 ? MALL_PINK : (Math.floorDiv(u, 2) + Math.floorDiv(v, 2) & 1) == 0 ? QUARTZ : MALL_BLUE);
        c.ceiling(r < 40 ? ring % 8 == 0 ? QUARTZ : SKYLIGHT : QUARTZ);
        if (edge == 0) {
            int along = alongSide(u, v, 62, edge);
            c.fill(isGate(along) ? 6 : 1, c.headroom, QUARTZ);
            if (!isGate(along) && along % 10 > 1) {
                for (int from = 1; from <= 20; from += 9 + from / 10) {
                    c.fill(from + 1, from + 4, GLASS);
                    c.set(from + 5, MALL_PINK);
                }
            }
            return;
        }
        if (r >= 40) {
            // Floors at 10 and 19, each with a railing around the middle
            c.fill(9, 10, QUARTZ);
            c.fill(18, 19, QUARTZ);
            boolean up = off <= 2;
            if (r < 41) {
                if (!(up && u > 0)) {
                    c.set(11, GLASS);
                }
                c.set(20, GLASS);
            }
            if (ring % 12 == 4 && Math.floorMod(u, 12) < 2 && !up) {
                c.fill(1, c.headroom, QUARTZ);
            }
            // The way on from the first to the second, through a hole in it
            int step = -u - 43;
            if (step >= 1 && step <= 9 && off <= 3) {
                if (up) {
                    c.fill(18, 20, AIR);
                    c.fill(11, 9 + step, QUARTZ);
                    c.set(10 + step, QUARTZ_STAIRS[1]);
                }
                else {
                    c.set(20, GLASS);
                }
            }
            if (step == 0 && up) {
                c.set(20, GLASS);
            }
            return;
        }
        int step = u - 30;
        if (off <= 2 && step >= 1) {
            c.fill(1, step - 1, QUARTZ);
            c.set(Math.min(step, 10), QUARTZ_STAIRS[0]);
            return;
        }
        if (r < 12) {
            // The fountain
            int height = r < 3 ? 14 : r < 7 ? 4 : r >= 11 ? 1 : 0;
            c.fill(1, height, r < 3 && ring == 2 ? MALL_BLUE : QUARTZ);
            if (height == 4 && r >= 4) {
                c.set(5, PLANT);
            }
        }
        else if (r >= 24 && r < 27 && lattice(u, 16) > 4 && lattice(v, 16) > 4 && !isGate(Math.abs(u)) && !isGate(off)) {
            c.set(1, QUARTZ);
            c.fill(2, 2 + c.roll(72, c.x, c.z) % 2, PLANT);
        }
    }

    /**
     * A ballroom with a balcony all around, and a stage
     */
    private static void ballroom(Column c, int u, int v, int edge) {
        int along = alongSide(u, v, 66, edge);
        if (edge == 0) {
            wall(c, along, 4, PANEL, DARK_PLANKS);
            if (!isGate(along) && along % 6 != 0) {
                c.fill(7, 9, GILT);
            }
            return;
        }
        boolean middle = Math.max(Math.abs(u), Math.abs(v)) < 44;
        c.set(0, !middle ? CURTAIN : (Math.floorDiv(u, 3) + Math.floorDiv(v, 3) & 1) == 0 ? DARK_PLANKS : TABLE);
        boolean east = Math.abs(u) > Math.abs(v);
        if (edge <= 9) {
            // The balcony, and pillars under its edge
            c.set(5, DARK_PLANKS);
            if (edge == 9) {
                if (lattice(along - 6, 12) == 0) {
                    c.wall(PANEL);
                }
                else if (!(east && along <= 2)) {
                    c.set(6, FENCE);
                }
            }
            else if (edge == 5 && along % 12 == 0) {
                c.set(4, WARM_LAMP);
                c.set(c.headroom, WARM_LAMP);
            }
            return;
        }
        if (east && along <= 2 && edge <= 14) {
            int step = 15 - edge;
            c.fill(1, step - 1, DARK_PLANKS);
            c.set(step, WOOD_STAIRS[u > 0 ? 0 : 1]);
            return;
        }
        if (Math.abs(u) <= 16 && v >= -54 && v <= -42) {
            // The stage, with its curtains drawn back
            c.set(1, DARK_PLANKS);
            if (v == -54 || Math.abs(u) >= 14 && v <= -50) {
                c.fill(2, c.headroom, CURTAIN);
            }
            return;
        }
        int a = lattice(u - 12, 24);
        int b = lattice(v - 12, 24);
        if (a + b <= 4) {
            // Chandeliers, as wide as a room
            if (a + b == 0) {
                c.fill(8, c.headroom, GILT);
            }
            else {
                c.set(a + b == 4 || a + b == 2 ? 8 : 9, a + b == 4 || a + b == 2 ? WARM_LAMP : GILT);
            }
        }
    }

    /**
     * An Olympic pool, or several of them, and a diving tower
     */
    private static void swimmingHall(Column c, int u, int v, int edge) {
        c.glow();
        int a = Math.abs(u);
        int b = Math.abs(v);
        int along = alongSide(u, v, 66, edge);
        if (edge == 0) {
            wall(c, along, 5, POOL_WALL, POOL_TILE);
            if (!isGate(along) && along % 12 > 2) {
                c.fill(8, 14, BLUE_GLASS);
            }
            return;
        }
        // Ribs holding up the roof
        boolean rib = lattice(u - 6, 12) == 0;
        int arch = 23 - b * b / 260;
        c.fill(rib ? arch - 1 : arch + 1, c.headroom, rib ? QUARTZ : POOL_WALL);
        if (b % 12 == 6 && lattice(u, 12) <= 1) {
            c.set(arch + 1, SEA_LANTERN);
        }
        int rim = Math.min(48 - a, 28 - b);
        if (rim == 0) {
            c.set(0, POOL_TILE);
        }
        else if (rim > 0) {
            int depth = Math.min(4, rim);
            c.fill(1 - depth, 0, WATER);
            c.set(-depth, Math.floorMod(v, 8) == 4 && a < 44 ? POOL_LINE
                    : Math.floorMod(u, 8) == 0 && Math.floorMod(v, 8) == 0 ? SEA_LANTERN : POOL_TILE);
        }
        // The tower stands at the western end, and the top board reaches over the water
        if (u >= -57 && u <= -42 && b <= 2) {
            c.set(12, QUARTZ);
            if (b == 2 && u < -46 && (v < 0 || u > -55)) {
                c.set(13, POOL_WALL);
            }
            if (u <= -52 && u >= -53 && b == 2) {
                c.fill(1, 11, POOL_WALL);
            }
        }
        int step = 15 - v;
        if (u >= -57 && u <= -55 && v >= 3 && v <= 14) {
            c.set(step, QUARTZ);
            c.fill(Math.max(1, step - 1), step - 1, QUARTZ);
            if (v == 3) {
                c.set(12, QUARTZ);
            }
        }
        if (b >= 40 && b <= 54 && !isGate(a) && a <= 56) {
            // Stands for the crowd
            int tier = (b - 38) / 2;
            c.fill(1, tier, b % 2 == 0 ? QUARTZ : POOL_TILE);
        }
    }

    /**
     * A cathedral up to its ankles in water
     */
    private static void cathedral(Column c, int u, int v, int edge) {
        c.glow();
        int a = Math.abs(u);
        int b = Math.abs(v);
        boolean path = b <= 2 || c.lineX <= 1 || c.lineZ <= 1;
        if (path) {
            c.set(0, QUARTZ);
        }
        if (b > 42) {
            // Only its buttresses get out this far
            if (b <= 50 && lattice(u - 6, 12) == 0) {
                int top = 20 - (b - 42) * 2;
                c.fill(b >= 49 ? 0 : Math.max(0, top - 4), top, POOL_WALL);
            }
            return;
        }
        boolean broken = c.noise(73, c.x, c.z, 14) > 0.68;
        int roof = b <= 14 ? 38 - b * b / 20 : 24 - (b - 14) * (b - 14) / 110;
        boolean rib = lattice(u - 6, 12) == 0;
        if (!broken) {
            c.fill(roof, roof + 1, rib ? QUARTZ : POOL_WALL);
        }
        else if (rib) {
            c.set(roof, QUARTZ);
        }
        if (a == 66) {
            // The ends, with a round window over the way in
            boolean open = b <= 4 || isGate(b);
            for (int dy = open ? 9 : 0; dy < roof; dy++) {
                int r = square(v, dy - 24);
                c.set(dy, r <= 64 && b <= 13 ? r % 7 < 3 ? PURPLE_GLASS : PINK_GLASS : POOL_WALL);
            }
            return;
        }
        int bay = lattice(u - 6, 12);
        if (b == 42) {
            boolean gate = isGate(a);
            for (int dy = gate ? 7 : 0; dy < roof; dy++) {
                // Tall windows, and a pointed arch on each
                boolean window = bay >= 3 && dy >= 5 && dy <= 9 + bay;
                c.set(dy, window ? bay % 2 == 0 ? PURPLE_GLASS : PINK_GLASS : POOL_WALL);
            }
            return;
        }
        if ((b >= 14 && b <= 15 || b >= 28 && b <= 29) && bay <= 1) {
            c.fill(0, roof, QUARTZ);
        }
        else if (b == 14) {
            // Arches between the columns
            c.fill(12 + bay * 2, roof, POOL_WALL);
        }
        else if (u >= 48 && u <= 60 && b <= 9) {
            // The altar, and whatever it is that glows on it
            int height = Math.min(3, Math.min((u - 46) / 2, 10 - b));
            c.fill(0, height, QUARTZ);
            if (u == 56 && b == 0) {
                c.fill(4, 7, SOFT_LAMP);
            }
        }
        else if (b >= 4 && b <= 11 && u > -50 && u < 42 && Math.floorMod(u, 4) == 0 && !isGate(a)
                 && c.roll(74, Math.floorDiv(u, 4), v > 0 ? 1 : 0) < 65)
        {
            // Pews
            c.fill(0, 1, PLANKING);
        }
    }

    /**
     * A toy castle with a real inside
     */
    private static void castle(Column c, int u, int v, int edge) {
        int a = Math.abs(u);
        int b = Math.abs(v);
        int along = alongSide(u, v, 66, edge);
        if (lattice(u, 16) == 8 && lattice(v, 16) == 8 && edge > 4 && Math.max(a, b) > 22) {
            c.fill(1, 5, FENCE);
            c.set(6, WARM_LAMP);
        }
        // Corner towers
        int tower = square(a - 55, b - 55);
        if (tower <= 121) {
            c.set(0, TOY_YELLOW);
            double r = Math.sqrt(tower);
            boolean door = a + b < 110 && Math.abs(a - b) <= 3;
            if (r >= 9.5) {
                for (int dy = door ? 5 : 1; dy <= 25; dy++) {
                    c.set(dy, dy % 8 == 0 ? CLOUD : TOY_BLUE);
                }
            }
            int cone = (int) ((11.4 - r) * 0.9);
            c.fill(25, 25 + cone, TOY_RED);
            if (r < 1) {
                c.set(24, SOFT_LAMP);
            }
            return;
        }
        if (edge <= 3) {
            // The wall, with a walk along the top
            int from = isGate(along) ? 7 : 1;
            for (int dy = from; dy <= 12; dy++) {
                c.set(dy, dy == 12 ? CLOUD : dy == from && from > 1 ? TOY_YELLOW : TOY_RED);
            }
            if (edge == 0) {
                c.fill(13, along % 4 < 2 ? 14 : 13, TOY_YELLOW);
            }
            return;
        }
        boolean east = a > b;
        if (Math.min(a, b) <= 2 && edge <= 15) {
            // Up to the walk
            int step = 16 - edge;
            c.fill(Math.max(1, step - 2), step - 1, TOY_BLUE);
            c.set(step, east ? TOY_STAIRS[u > 0 ? 0 : 1] : TOY_BLUE);
            return;
        }
        int reach = Math.max(a, b);
        if (reach > 20) {
            return;
        }
        // The keep: three floors and a roof to stand on
        c.set(0, (Math.floorDiv(u, 2) + Math.floorDiv(v, 2) & 1) == 0 ? CLOUD : TOY_PURPLE);
        int side = Math.min(a, b);
        if (reach == 20) {
            for (int dy = side <= 2 ? 6 : 1; dy <= 24; dy++) {
                int up = dy % 8;
                boolean window = side >= 7 && side <= 9 && up >= 3 && up <= 5;
                c.set(dy, window ? BLUE_GLASS : up == 0 ? CLOUD : TOY_PURPLE);
            }
            c.fill(25, side % 4 < 2 ? 26 : 25, TOY_YELLOW);
            return;
        }
        for (int dy = 8; dy <= 24; dy += 8) {
            c.set(dy, CLOUD);
            if (lattice(u, 10) == 5 && lattice(v, 10) == 5) {
                c.set(dy, SOFT_LAMP);
            }
        }
        flights(c, u + 10, v >= 15 && v <= 17 ? 1 : v <= -15 && v >= -17 ? -1 : 0, 0, 8, 3, TOY_STAIRS, TOY_YELLOW);
    }

    /**
     * A palace on a cloud, with four long flights of steps hanging from it
     */
    private static void palace(Column c, int u, int v) {
        c.glow();
        int a = Math.abs(u);
        int b = Math.abs(v);
        double r = Math.sqrt(square(u, v));
        int far = Math.max(a, b);
        if (Math.min(a, b) <= 3 && far >= 67 - PALACE) {
            int step = 67 - far;
            if (step >= 1) {
                c.fill(Math.max(1, step - 3), step, step % 4 == 0 ? LIGHT_GRAY : QUARTZ);
                if (Math.min(a, b) == 3) {
                    c.set(step + 1, WHITE);
                }
            }
            return;
        }
        if (r >= 46) {
            return;
        }
        // The cloud it stands on is thickest in the middle
        int under = (int) ((1 - r / 46) * 7 + c.noise(75, c.x, c.z, 9) * 5);
        c.fill(PALACE - 1 - under, PALACE - 1, CLOUD);
        c.set(PALACE, r >= 33 ? (Math.floorDiv(u, 3) + Math.floorDiv(v, 3) & 1) == 0 ? WHITE : LIGHT_GRAY
                : (int) r % 6 == 0 ? BLUE_GLASS : QUARTZ);
        if (r >= 45) {
            c.set(PALACE + 1, WHITE);
            return;
        }
        if (r >= 33) {
            return;
        }
        int base = PALACE + 17;
        if (r >= 28) {
            // The colonnade, and the beam it carries
            boolean column = Math.floorMod((int) Math.floor(turn(u, v) * 48), 2) == 0;
            if (r < 31 && r >= 29 && column) {
                c.fill(PALACE + 1, base - 1, QUARTZ);
            }
            c.fill(base, base + 1, WHITE);
        }
        double outer = 32.5 * 32.5 - r * r;
        double inner = 30.5 * 30.5 - r * r;
        int top = (int) (Math.sqrt(Math.max(0, outer)) * 0.8);
        int hollow = inner <= 0 ? 0 : (int) (Math.sqrt(inner) * 0.8);
        if (r >= 5) {
            boolean spoke = Math.floorMod((int) Math.floor(turn(u, v) * 48), 4) == 0;
            c.fill(base + 1 + hollow, base + 1 + top, spoke ? QUARTZ : BLUE_GLASS);
        }
        if (r < 4) {
            // Nobody has sat here for a while
            c.set(PALACE + 1, CLOUD);
            if (a <= 1 && v <= 0 && v >= -1) {
                c.fill(PALACE + 2, PALACE + (v == -1 ? 6 : 2), v == -1 ? SOFT_LAMP : BLUE_GLASS);
            }
        }
    }

    /**
     * What is left of a tower block, twelve floors around a yard
     */
    private static void towerBlock(Column c, int u, int v, int edge) {
        boolean grown = c.noise(76, c.x, c.z, 9) > 0.5;
        int roll = c.roll(77, c.x, c.z);
        c.set(0, grown ? MOSS : COBBLE);
        // The roads on either side go right through under it
        boolean passage = Math.abs(Math.abs(v) - 24) <= 4;
        int along = alongSide(u, v, 38, edge);
        boolean entrance = passage || v > 0 && Math.abs(u) <= 3;
        if (edge > 13) {
            // The yard
            if (!passage && grown && roll < 30) {
                c.set(1, MOSS_CARPET);
            }
            if (square(Math.abs(u) - 12, v) <= 30 && !passage) {
                int top = 9 - square(Math.abs(u) - 12, v) / 8;
                if (Math.abs(u) == 12 && v == 0) {
                    c.fill(1, 7, TRUNK);
                }
                c.fill(Math.abs(u) == 12 && v == 0 ? 8 : 6, top + 2, PLANT);
            }
            return;
        }
        boolean stairwell = v < -48 && Math.abs(u) <= 9;
        int standing = (int) (18 + c.noise(78, c.x, c.z, 34) * 58 + c.noise(79, c.x, c.z, 7) * 8);
        standing = stairwell ? 56 : Math.min(58, standing);
        boolean facade = edge == 0 || edge == 13;
        boolean party = !facade && Math.abs(v) < 48 && Math.floorMod(v, 12) == 0;
        boolean slab = c.roll(80, c.x >> 2, c.z >> 2) < 88 || stairwell;
        for (int dy = 1; dy <= standing; dy++) {
            int up = dy % 5;
            if (up == 0) {
                if (slab || facade) {
                    c.set(dy, grown && roll < 40 && dy > standing - 6 ? MOSS : LIGHT_GRAY);
                }
                continue;
            }
            if (entrance && dy < 5) {
                continue;
            }
            int worn = c.roll(81, c.x * 31 + dy, c.z);
            BlockData wall = worn < 30 - dy ? MOSS : worn > 92 ? MOSSY_BRICKS : LIGHT_GRAY;
            if (facade) {
                // Rows of windows without any glass
                if (up == 1 || up == 4 || along % 4 == 0) {
                    c.set(dy, wall);
                }
            }
            else if (party && (edge < 5 || edge > 8)) {
                c.set(dy, wall);
            }
        }
        if (!facade) {
            flights(c, u, v <= -58 && v >= -60 ? 1 : v <= -53 && v >= -55 ? -1 : 0, 0, 5, 11, STONE_STAIRS, COBBLE);
        }
        if (grown && roll < 35 && !entrance && !facade && !stairwell) {
            c.set(1, MOSS_CARPET);
        }
    }

    // ---- The second stack

    /**
     * A round reading room with books all the way up
     */
    private static void rotunda(Column c, int u, int v, int edge) {
        c.glow();
        double r = Math.sqrt(square(u, v));
        int a = Math.abs(u);
        int b = Math.abs(v);
        int ring = (int) r;
        c.set(0, ring % 10 < 2 ? GREEN_TILE : (u + v & 2) == 0 ? DARK_PLANKS : PLANKING);
        c.ceiling(r < 24 ? ring % 8 == 0 ? DARK_PLANKS : SKYLIGHT : DARK_PLANKS);
        if (edge == 0) {
            int along = alongSide(u, v, 66, edge);
            wall(c, along, 6, FarLevels.SHELF_END, DARK_PLANKS);
            return;
        }
        boolean through = isGate(a) || isGate(b) || Math.min(a, b) <= 2;
        if (r >= 56) {
            if (r < 62) {
                for (int dy = through ? 6 : 1; dy <= c.headroom; dy++) {
                    c.set(dy, dy % 10 == 0 || dy == 6 && through ? FarLevels.SHELF_END
                            : Math.floorMod((int) (turn(u, v) * 96), 4) == 0 ? FarLevels.SHELF_END : FarLevels.BOOKS);
                }
            }
            return;
        }
        if (r >= 50) {
            // A gallery for every ten shelves, level with the ramp at one point
            for (int dy = 10; dy <= 50; dy += 10) {
                c.set(dy, DARK_PLANKS);
                if (r < 51 && !meets(u, v, 10, dy)) {
                    c.set(dy + 1, FENCE);
                }
                if (r >= 54 && Math.floorMod((int) (turn(u, v) * 96), 8) == 0) {
                    c.set(dy, WARM_LAMP);
                }
            }
            return;
        }
        helix(c, u, v, r, 45, 50, 10, 50, FarLevels.LEDGE, FENCE);
        if (through) {
            return;
        }
        if (r >= 32 && r < 34 || r >= 22 && r < 24) {
            c.set(1, TABLE);
            if (Math.floorMod((int) (turn(u, v) * 96), 6) == 0 && ring % 2 == 0) {
                c.set(2, GREEN_LAMP);
            }
        }
        else if (r < 9) {
            // The catalogue
            c.fill(1, 40 - (int) (r * r / 3), r < 8 && ring % 3 == 2 ? FarLevels.LEDGE : FarLevels.BOOKS);
        }
    }

    /**
     * The hall where every line ends, under one iron roof
     */
    private static void terminus(Column c, int u, int v, int edge) {
        int a = Math.abs(u);
        int b = Math.abs(v);
        int roof = 42 - b * b / 170;
        boolean rib = lattice(u, 12) <= 1;
        c.fill(roof, roof + (rib ? 1 : 0), rib ? FarLevels.IRON : SKYLIGHT);
        if (rib) {
            c.set(roof - 1, FarLevels.IRON);
        }
        c.glow(lightOf(12));
        int along = alongSide(u, v, 66, edge);
        if (edge == 0) {
            int from = isGate(along) || along <= 4 ? 7 : 1;
            for (int dy = from; dy <= roof; dy++) {
                int clock = square(along, dy - 24);
                boolean window = along % 8 >= 2 && along % 8 <= 6 && dy >= 9 && dy <= 15;
                c.set(dy, a == 66 && clock <= 81
                        ? clock > 56 ? BLACK : v == 0 && dy >= 24 || dy == 24 && v > 0 && v < 5 ? BLACK : WHITE
                        : window ? GLASS : dy == 1 || dy == from ? FarLevels.TILE_BAND : FarLevels.BRICK);
            }
            return;
        }
        // Eight tracks, with the grid lines along the platforms between them
        int w = Math.floorMod(v + 8, 16) - 8;
        int off = Math.abs(w);
        boolean tracks = b <= 56 && a <= 58;
        boolean crossing = Math.abs(a - 24) <= 5 || a <= 4;
        if (off > 3 || !tracks) {
            c.set(0, (Math.floorDiv(u, 3) + Math.floorDiv(v, 3) & 1) == 0 ? FarLevels.PLATFORM : QUARTZ);
        }
        if (tracks) {
            FarLevels.track(c, w, crossing);
            int number = Math.floorDiv(v + 8, 16);
            int car = a >= 31 && a <= 57 ? u > 0 ? 1 : 2 : 0;
            if (off <= 2 && car > 0 && c.roll(82, c.x - u + number, car) < 60) {
                FarLevels.train(c, a - 31, 26, w, c.roll(83, c.x - u + number, 0));
            }
        }
        if (off == 8 && a % 12 == 6 && b < 60) {
            c.fill(1, roof - 1, FarLevels.IRON);
            c.set(5, WARM_LAMP);
        }
        // A footbridge over all of them, with stairs down to each platform
        if (b <= 60) {
            if (a <= 2) {
                c.set(8, FarLevels.PLATFORM);
                boolean landing = off >= 7 && u == -2;
                if (a == 2 && !landing || b == 60) {
                    c.set(9, FarLevels.IRON);
                }
            }
            else if (off >= 7 && b <= 57) {
                int step = u + 11;
                if (step >= 1 && step <= 8) {
                    c.fill(1, 12, AIR);
                    c.fill(Math.max(1, step - 1), step - 1, FarLevels.BRICK);
                    c.set(step, BRICK_STAIRS[0]);
                }
            }
        }
    }

    /**
     * A vessel as tall as the level with something burning in it
     */
    private static void reactor(Column c, int u, int v) {
        c.glow(lightOf(9));
        double r = Math.sqrt(square(u, v));
        int a = Math.abs(u);
        int b = Math.abs(v);
        int near = Math.min(a, b);
        c.set(0, (int) r % 9 == 0 ? HAZARD : lattice(u, 4) == 0 || lattice(v, 4) == 0 ? FarLevels.GRATE : BLACK);
        // Tanks in the corners
        FarLevels.tank(c, a - 51, b - 51, 11, 38, FarLevels.COPPER[3]);
        // Four mains into the vessel, and out through the walls of whatever is next
        if (near <= 5 && r >= 26) {
            for (int dy = 12; dy <= 22; dy++) {
                int off = square(near, dy - 17);
                if (off <= 27) {
                    c.set(dy, Math.floorMod(Math.max(a, b), 12) < 2 ? FarLevels.IRON : off >= 15 ? FarLevels.COPPER[0] : AIR);
                }
            }
            if (near <= 1 && Math.floorMod(Math.max(a, b), 16) == 8) {
                c.fill(1, 12, FarLevels.IRON);
            }
        }
        if (r < 26) {
            if (r >= 23) {
                for (int dy = near <= 3 ? 7 : 1; dy <= c.headroom; dy++) {
                    boolean slit = Math.floorMod((int) (turn(u, v) * 64), 4) == 0 && dy % 12 >= 5 && dy % 12 <= 9 && dy > 12;
                    c.set(dy, slit ? GLOW : dy % 12 == 0 ? FarLevels.IRON : FarLevels.COPPER[1]);
                }
            }
            else if (r < 7) {
                // The fire
                for (int dy = 1; dy <= c.headroom; dy++) {
                    c.set(dy, dy % 9 == 0 || dy < 3 ? FarLevels.IRON : r >= 6 && (dy / 9 & 1) == 0 ? HAZARD : FarLevels.FIRE);
                }
            }
            return;
        }
        // Catwalks around it, joined by a ramp
        if (r < 32) {
            for (int dy = 12; dy <= 36; dy += 12) {
                c.set(dy, FarLevels.GRATE);
                c.fill(dy + 1, dy + 3, AIR);
                if (r >= 31 && !meets(u, v, 12, dy)) {
                    c.set(dy + 1, FENCE);
                }
            }
        }
        else if (r < 37) {
            reactorRamp(c, u, v, r);
        }
    }

    // Like the helix, but with its railing on the outside
    private static void reactorRamp(Column c, int u, int v, double r) {
        int halves = (int) (turn(u, v) * 4 * 12 * 2);
        int y = halves / 2;
        if (y > 37) {
            return;
        }
        c.fill(y + 1, y + 4, AIR);
        if (y > 0) {
            c.set(y, FarLevels.GRATE);
        }
        if ((halves & 1) == 1) {
            c.set(y + 1, SHELF_SLAB);
        }
        if (r >= 36) {
            c.fill(y + 1, y + 2, FarLevels.IRON);
        }
    }

    /**
     * An ocean liner, upright and a long way from any water
     */
    private static void liner(Column c, int u, int v) {
        c.set(0, SAND);
        int b = Math.abs(v);
        // Narrowing to a point at the bow, and round at the stern
        double beam = u > 20 ? 15 * Math.sqrt(Math.max(0, 1 - (u - 20) / 45.0))
                : u < -50 ? 15 * Math.sqrt(Math.max(0, 1 - square(u + 50, 0) / 225.0)) : 15;
        if (beam < 1) {
            return;
        }
        for (int dy = 1; dy <= 18; dy++) {
            double half = beam * (0.66 + 0.34 * Math.min(1, dy / 9.0));
            if (b > half) {
                continue;
            }
            // Torn open right through, where the grid lines cross it
            boolean torn = Math.abs(Math.abs(u) - 24) <= 4 && dy <= 5;
            if (b > half - 1.2 || dy == 18 && b > half - 2) {
                if (!torn) {
                    boolean porthole = (dy == 9 || dy == 15) && Math.floorMod(u, 6) == 0;
                    c.set(dy, porthole ? GLASS : dy <= 5 ? SHIP_RED : dy >= 17 ? WHITE : BLACK);
                }
            }
            else if (dy % 6 == 0) {
                c.set(dy, lattice(u, 10) == 5 && b == 5 ? WARM_LAMP : PLANKING);
            }
            else if (Math.floorMod(u, 16) == 8 && b > 1 && !(u > -12 && u < 0)) {
                // Bulkheads
                c.set(dy, LIGHT_GRAY);
            }
        }
        if (b <= beam && b > beam - 1.2) {
            c.set(19, WHITE);
        }
        // Two more decks above, and the funnels
        if (u >= -44 && u <= 24 && b <= 9) {
            boolean side = b == 9 || u == -44 || u == 24;
            for (int dy = 19; dy <= 30; dy++) {
                int up = dy % 6;
                if (up == 0) {
                    c.set(dy, lattice(u, 10) == 5 && b == 5 ? WARM_LAMP : WHITE);
                }
                else if (side && !(dy < 22 && (b <= 1 || Math.floorMod(u, 20) <= 1))) {
                    c.set(dy, up >= 2 && up <= 4 && Math.floorMod(u, 4) != 0 && b == 9 ? GLASS : WHITE);
                }
            }
            if (side) {
                c.set(31, FENCE);
            }
        }
        for (int middle = -32; middle <= 16; middle += 24) {
            if (square((u - middle) * 3 / 4, v) <= 14) {
                c.fill(31, 42, TOY_RED);
                c.fill(43, 46, BLACK);
            }
        }
        flights(c, u + 9, v >= 2 && v <= 4 ? 1 : v <= -2 && v >= -4 ? -1 : 0, 0, 6, 5, WOOD_STAIRS, PLANKING);
    }
}

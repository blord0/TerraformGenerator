package org.terraform.backrooms;

import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;

import static org.terraform.backrooms.Blocks.*;

/**
 * Levels 0 to 5: the yellow rooms, garage, offices, mall, hotel and pools
 */
final class IndoorLevels {
    private static final BlockData WALLPAPER = of("BAMBOO_PLANKS", "SMOOTH_SANDSTONE");
    private static final BlockData SKIRTING = of("YELLOW_TERRACOTTA");
    private static final BlockData DAMP = of("BROWN_WOOL");

    private static final BlockData PAINT = of("WHITE_CONCRETE");
    private static final BlockData HAZARD = of("YELLOW_CONCRETE");
    private static final BlockData BEAM = of("SMOOTH_STONE");
    private static final BlockData OIL = of("BLACK_CONCRETE_POWDER");
    private static final BlockData[] BAY_COLOURS = {of("RED_TERRACOTTA"), of("CYAN_TERRACOTTA"), of("LIME_TERRACOTTA"), of("PURPLE_TERRACOTTA")};
    private static final BlockData[] CAR_COLOURS = {of("RED_CONCRETE"), of("BLUE_CONCRETE"), of("WHITE_CONCRETE"), of("GREEN_CONCRETE")};
    private static final BlockData WINDSCREEN = of("LIGHT_BLUE_STAINED_GLASS");

    private static final BlockData PARTITION = of("CYAN_TERRACOTTA");
    private static final BlockData WORN = of("GRAY_WOOL");
    private static final BlockData DESK = state("birch_slab[type=top]");
    private static final BlockData CHAIR_NORTH = state("dark_oak_stairs[facing=south]");
    private static final BlockData CHAIR_SOUTH = state("dark_oak_stairs[facing=north]");

    private static final BlockData MALL_TILE = of("POLISHED_DIORITE");
    private static final BlockData MALL_STRIPE = of("PINK_TERRACOTTA");
    private static final BlockData MALL_TRIM = of("LIGHT_BLUE_TERRACOTTA");
    private static final BlockData SHOP_FLOOR = of("LIGHT_GRAY_TERRACOTTA");
    private static final BlockData SKYLIGHT = of("WHITE_STAINED_GLASS");
    private static final BlockData ESCALATOR = state("polished_andesite_stairs[facing=east]");
    private static final BlockData PLANT = leaves("AZALEA_LEAVES", "OAK_LEAVES");

    private static final BlockData RUNNER = of("YELLOW_TERRACOTTA");
    private static final BlockData HOTEL_WALL = of("STRIPPED_DARK_OAK_WOOD", "DARK_OAK_PLANKS");
    private static final BlockData HOTEL_PANEL = of("GREEN_TERRACOTTA");
    private static final BlockData DOOR_LOWER = half("spruce_door", "lower");
    private static final BlockData DOOR_UPPER = half("spruce_door", "upper");
    private static final BlockData BED_FOOT = state("white_bed[facing=east,part=foot]");
    private static final BlockData BED_HEAD = state("white_bed[facing=east,part=head]");
    private static final BlockData HANGING_LANTERN = state("lantern[hanging=true]");

    private static final BlockData TILE = of("QUARTZ_BLOCK");
    private static final BlockData POOL_WALL = of("QUARTZ_BRICKS");
    private static final BlockData POOL_BOTTOM = of("PRISMARINE_BRICKS");
    private static final BlockData POOL_EDGE = of("LIGHT_BLUE_TERRACOTTA");

    private IndoorLevels() {
    }

    /**
     * Rooms 12 blocks wide. A wall always has a gap in it, so there is a way
     * through everywhere, and one square in three has no walls at all.
     */
    static void lobby(@NotNull Column c) {
        if (c.roll(1, c.x >> 2, c.z >> 2) < 6) {
            c.set(0, DAMP);
        }
        int lx = Math.floorMod(c.x, 6);
        int lz = Math.floorMod(c.z, 6);
        if (lz == 3 && (lx == 2 || lx == 3)) {
            // The odd one is dead, and now and then the lights of a whole area are
            boolean dark = c.roll(2, Math.floorDiv(c.x, 6), Math.floorDiv(c.z, 6)) < 12
                           || c.noise(3, c.x, c.z, 90) > 0.8;
            c.ceiling(dark ? SKYLIGHT : WARM_LAMP);
        }
        if (c.clear) {
            return;
        }
        // Lines halfway between the multiples of 12, which puts doors mid-room
        int rx = Math.floorMod(c.x - 6, 12);
        int rz = Math.floorMod(c.z - 6, 12);
        if (rx != 0 && rz != 0) {
            return;
        }
        int roomX = Math.floorDiv(c.x - 6, 12);
        int roomZ = Math.floorDiv(c.z - 6, 12);
        boolean hall = c.noise(4, roomX * 12, roomZ * 12, 70) > 0.66;
        boolean wall;
        if (rx == 0 && rz == 0) {
            wall = true;
        }
        else if (hall) {
            wall = false;
        }
        else {
            boolean west = rx == 0;
            int along = west ? rz : rx;
            long h = c.hash(west ? 5 : 6, roomX, roomZ);
            int gap = 1 + (int) Math.floorMod(h >> 8, 6L);
            int width = 3 + (int) Math.floorMod(h >> 16, 4L);
            wall = Math.floorMod(h, 100L) < 62 && (along < gap || along >= gap + width);
        }
        if (wall) {
            c.wall(WALLPAPER);
            c.set(1, SKIRTING);
        }
    }

    /**
     * Driving lanes along x every 24 blocks, with parking bays back to back between
     */
    static void garage(@NotNull Column c) {
        int lane = Math.floorMod(c.z, 24);
        int bay = Math.floorMod(c.x, 12);
        boolean crossing = c.lineX <= 5;
        boolean parking = lane >= 6 && lane <= 18;
        if (c.roll(1, c.x >> 1, c.z >> 1) < 2) {
            c.set(0, OIL);
        }
        if (parking && !crossing && (bay % 4 == 2 || lane == 12)) {
            c.set(0, PAINT);
        }
        else if (lane == 0 && Math.floorMod(c.x, 8) < 3) {
            c.set(0, HAZARD);
        }
        if (lane == 12) {
            c.ceiling(BEAM);
        }
        if ((lane == 5 || lane == 19) && bay >= 4 && bay <= 6) {
            c.ceiling(c.roll(2, Math.floorDiv(c.x, 12), Math.floorDiv(c.z, 24)) < 15 ? SKYLIGHT : SEA_LANTERN);
        }
        else if (lane == 12 && bay == 8) {
            c.ceiling(SEA_LANTERN);
        }
        if (c.clear) {
            return;
        }
        // Long walls, open where every other lane crosses them
        if (c.gx == 24 && c.lineZ > 5 && c.rollSquare(3) < 35) {
            c.wall(LIGHT_GRAY);
            return;
        }
        if ((lane == 11 || lane == 12) && (bay == 1 || bay == 2)) {
            BlockData colour = BAY_COLOURS[(int) Math.floorMod(c.hash(4, Math.floorDiv(c.x, 96), Math.floorDiv(c.z, 96)), 4L)];
            c.wall(LIGHT_GRAY);
            c.set(1, HAZARD);
            c.set(3, colour);
            c.set(4, colour);
            return;
        }
        if (parking && !crossing) {
            car(c, lane, Math.floorMod(c.x - 2, 4));
        }
    }

    private static void car(Column c, int lane, int across) {
        // Bays either side of the line at 12, each car 5 long and 3 wide
        int along = lane < 12 ? lane - 6 : 18 - lane;
        long h = c.hash(5, Math.floorDiv(c.x - 2, 4), Math.floorDiv(c.z, 24) * 2 + (lane < 12 ? 0 : 1));
        if (Math.floorMod(h, 100L) >= 3 || across == 0 || along > 4) {
            return;
        }
        BlockData paint = CAR_COLOURS[(int) Math.floorMod(h >> 10, 4L)];
        c.set(1, along == 0 || along == 4 ? paint : across == 2 ? paint : BLACK);
        if (along >= 1 && along <= 3) {
            c.set(2, along == 2 ? paint : WINDSCREEN);
        }
    }

    /**
     * Open plan floors between aisles. Half of them have been cleared out.
     */
    static void offices(@NotNull Column c) {
        if (c.noise(1, c.x, c.z, 14) > 0.82) {
            c.set(0, WORN);
        }
        int lx = Math.floorMod(c.x, 8);
        int lz = Math.floorMod(c.z, 8);
        if (lz == 4 && lx >= 3 && lx <= 4) {
            c.ceiling(c.roll(2, Math.floorDiv(c.x, 8), Math.floorDiv(c.z, 8)) < 12 ? LIGHT_GRAY : SOFT_LAMP);
        }
        int u = c.gx - 6;
        int v = c.gz - 6;
        if (c.clear || u < 0 || u > 36 || v < 0 || v > 36) {
            return;
        }
        if ((u == 0 || u == 36 || u == 18) && (v == 0 || v == 36 || v == 18)) {
            c.wall(WHITE);
            return;
        }
        int type = c.rollSquare(3);
        if (type < 24) {
            cubicles(c, u, v);
        }
        else if (type < 36) {
            // A glass meeting room with one long table
            boolean edgeU = u == 8 || u == 28;
            boolean edgeV = v == 10 || v == 26;
            boolean inside = u >= 8 && u <= 28 && v >= 10 && v <= 26;
            if (inside && (edgeU || edgeV) && !(edgeV && u >= 17 && u <= 19)) {
                c.wall(GLASS);
                c.set(1, LIGHT_GRAY);
            }
            else if (u >= 12 && u <= 24 && v >= 17 && v <= 19) {
                c.set(1, DESK);
            }
        }
        else if (type < 52) {
            // Bare partition walls, each open in the middle
            boolean wallU = u == 18 && Math.abs(v - 18) > 3;
            boolean wallV = (v == 0 || v == 36) && Math.abs(u - 18) > 5 && u > 2 && u < 34;
            if (wallU || wallV) {
                c.wall(WHITE);
            }
        }
    }

    private static void cubicles(Column c, int u, int v) {
        int row = v % 12;
        int unit = u % 6;
        if (v == 36 || row == 0) {
            c.fill(1, 2, PARTITION);
            return;
        }
        // An aisle down the middle of each pair of rows
        if (row >= 5 && row <= 7) {
            return;
        }
        if (unit == 0) {
            c.fill(1, 2, PARTITION);
            return;
        }
        int depth = Math.min(row, 12 - row);
        int desk = c.roll(4, Math.floorDiv(c.x - 6, 6), Math.floorDiv(c.z, 6));
        if (depth == 1 && unit >= 2 && unit <= 4) {
            c.set(1, DESK);
            if (unit == 3 && desk < 40) {
                c.set(2, BLACK);
            }
        }
        else if (depth == 2 && unit == 3 && desk % 3 == 0) {
            c.set(1, row < 6 ? CHAIR_SOUTH : CHAIR_NORTH);
        }
    }

    /**
     * Concourses 19 wide on the grid lines, blocks of empty shops between, and
     * a gallery with stairs up to it around each block. Some blocks are one big
     * store, and some are missing, which leaves a hall nearly 80 wide.
     */
    static void mall(@NotNull Column c) {
        c.glow();
        int type = c.rollSquare(6);
        boolean plaza = type < 24;
        boolean concourse = plaza || c.lineX <= 9 || c.lineZ <= 9;
        if (concourse) {
            if (Math.min(c.lineX, c.lineZ) == 6 && Math.max(c.lineX, c.lineZ) >= 6) {
                c.set(0, MALL_STRIPE);
            }
            else if (((c.x >> 2) + (c.z >> 2) & 1) == 0) {
                c.set(0, MALL_TILE);
            }
            if (c.lineX <= 3 || c.lineZ <= 3) {
                c.ceiling(Math.floorMod(c.x + c.z, 12) == 0 ? SEA_LANTERN : SKYLIGHT);
            }
        }
        if (c.clear) {
            return;
        }
        if (concourse) {
            if (plaza) {
                foodCourt(c);
            }
            else {
                gallery(c);
            }
            if (c.lineX <= 4 && c.lineZ <= 4) {
                fountain(c);
            }
            return;
        }

        // The block of shops, from 10 to 38 on both axes
        int edge = Math.min(Math.min(c.gx, c.gz), 48 - Math.max(c.gx, c.gz)) - 10;
        int along = c.gx == 10 || c.gx == 38 ? c.gz - 10 : c.gx - 10;
        boolean middle = c.gx == 24 || c.gz == 24;
        c.set(0, SHOP_FLOOR);
        c.fill(8, 9, QUARTZ);
        c.set(10, SHOP_FLOOR);
        c.fill(18, c.headroom, QUARTZ);
        if (edge == 0) {
            // Shop fronts, two to a side with a doorway each, on both floors
            boolean pillar = along % 14 == 0;
            boolean doorway = along % 14 >= 6 && along % 14 <= 8;
            front(c, 1, pillar, doorway);
            front(c, 11, pillar, doorway);
            return;
        }
        if (middle && type >= 45) {
            // Walls between the four shops
            c.fill(1, 7, QUARTZ);
            c.fill(11, 17, QUARTZ);
            return;
        }
        if (c.gx % 14 == 3 && c.gz % 14 == 3) {
            c.set(8, SEA_LANTERN);
            c.set(18, SEA_LANTERN);
        }
    }

    private static void front(Column c, int from, boolean pillar, boolean doorway) {
        if (pillar) {
            c.fill(from, from + 6, QUARTZ);
            return;
        }
        c.fill(from + 4, from + 6, MALL_TRIM);
        if (!doorway) {
            c.set(from, QUARTZ);
            c.fill(from + 1, from + 3, GLASS);
        }
    }

    private static void foodCourt(Column c) {
        // A few tables left standing in the middle
        int dx = c.gx - 24;
        int dz = c.gz - 24;
        if (Math.abs(dx) > 11 || Math.abs(dz) > 11) {
            return;
        }
        int lx = Math.floorMod(dx, 6);
        int lz = Math.floorMod(dz, 6);
        if (c.roll(7, Math.floorDiv(c.x - 24, 6), Math.floorDiv(c.z - 24, 6)) < 40 && lz == 3) {
            if (lx == 3) {
                c.set(1, DESK);
            }
        }
        else if (Math.abs(dx) == 11 && Math.abs(dz) == 11) {
            c.wall(QUARTZ);
        }
    }

    private static void gallery(Column c) {
        // How far out from the shop fronts, which start at 10 from a line
        int outX = 10 - c.lineX;
        int outZ = 10 - c.lineZ;
        int out = Math.max(outX, outZ);
        // Walkways stop at the crossings
        boolean beside = Math.min(outX, outZ) <= 0 || out <= 3;
        if (!beside) {
            return;
        }
        if (out <= 3) {
            c.fill(9, 10, QUARTZ);
            // A gap in the railing at the top of the stairs
            boolean landing = c.gz == 41 && c.gx >= 30 && c.gx <= 32;
            if (out == 3 && !landing) {
                c.set(11, GLASS);
            }
            return;
        }
        // Stairs up along the south side of each block, rising to the east
        if (c.gz == 42 || c.gz == 43) {
            int step = c.gx - 19;
            if (step >= 0 && step <= 9) {
                c.fill(1, step, QUARTZ);
                c.set(step + 1, ESCALATOR);
            }
            else if (step >= 10 && step <= 13) {
                c.fill(9, 10, QUARTZ);
            }
        }
    }

    private static void fountain(Column c) {
        int reach = Math.max(c.lineX, c.lineZ);
        int type = c.roll(5, Math.floorDiv(c.x + 24, 48), Math.floorDiv(c.z + 24, 48));
        if (type < 20) {
            // Dry, long switched off
            if (reach == 4) {
                c.set(1, QUARTZ);
            }
            else if (reach == 0) {
                c.fill(1, 4, QUARTZ);
            }
            else {
                c.set(0, MALL_TRIM);
            }
        }
        else if (type < 40 && reach <= 2) {
            c.set(1, QUARTZ);
            if (reach <= 1) {
                c.fill(2, 3, PLANT);
            }
        }
    }

    /**
     * Corridors along x every 24 blocks and along z every 48, with rooms
     * between, and now and then a ballroom instead
     */
    static void hotel(@NotNull Column c) {
        int row = Math.floorMod(c.z, 24);
        int fromRow = Math.min(row, 24 - row);
        boolean corridorX = fromRow <= 2;
        boolean corridorZ = c.lineX <= 2;
        boolean ballroom = c.rollSquare(1) < 22;
        boolean inSquare = c.lineX >= 3 && c.lineZ >= 3;

        // The corridors are narrow, so leave a lobby around what takes their place
        if (c.gap <= 3) {
            c.fill(6, c.headroom, DARK_PLANKS);
            if (c.gap == 2 && Math.floorMod(c.x + c.z, 8) == 0) {
                c.set(6, WARM_LAMP);
            }
            return;
        }

        if (ballroom && inSquare) {
            ballroom(c);
            return;
        }
        if (corridorX || corridorZ || c.clear) {
            boolean runner = corridorX && fromRow == 1 || corridorZ && c.lineX == 1;
            if (runner && Math.floorMod(c.x + c.z, 2) == 0) {
                c.set(0, RUNNER);
            }
            c.fill(6, c.headroom, DARK_PLANKS);
            if (corridorX && fromRow == 0 && Math.floorMod(c.x, 8) == 4 || corridorZ && c.lineX == 0 && row % 8 == 4) {
                c.set(6, WARM_LAMP);
            }
            return;
        }
        c.wall(HOTEL_WALL);
        int u = c.gx - 3;
        int room = u / 8;
        int across = u % 8;
        if (room > 4) {
            return;
        }
        // Two rooms deep, one on each corridor
        boolean north = row < 12;
        int depth = north ? row - 3 : 21 - row;
        long h = c.hash(2, Math.floorDiv(c.x, 48) * 8 + room, Math.floorDiv(c.z, 24) * 2 + (north ? 0 : 1));
        boolean open = Math.floorMod(h, 100L) < 30;
        if (depth == 0) {
            if (across == 4) {
                c.set(1, DOOR_LOWER);
                c.set(2, DOOR_UPPER);
            }
            else if (across != 0) {
                c.fill(2, 4, HOTEL_PANEL);
            }
            return;
        }
        // Behind the other doors is only more wall
        if (!open || across == 0 || depth == 9) {
            return;
        }
        c.fill(1, 4, AIR);
        if (depth == 6 && (across == 1 || across == 2)) {
            c.set(1, across == 1 ? BED_FOOT : BED_HEAD);
        }
        else if (depth == 4 && across == 4) {
            c.set(4, HANGING_LANTERN);
        }
    }

    private static void ballroom(Column c) {
        boolean edgeX = c.lineX == 3;
        boolean edgeZ = c.lineZ == 3;
        if (edgeX || edgeZ) {
            // A wide way in on each side
            int along = edgeX ? c.gz : c.gx;
            boolean gap = !(edgeX && edgeZ) && Math.abs(along - 24) <= 3;
            if (!c.clear) {
                c.fill(gap ? 6 : 1, c.headroom, HOTEL_WALL);
                if (!gap && along % 6 != 0) {
                    c.fill(2, 7, HOTEL_PANEL);
                }
            }
            return;
        }
        if (c.lineX > 8 && c.lineZ > 8 && (c.gx / 2 + c.gz / 2) % 2 == 0) {
            c.set(0, DARK_PLANKS);
        }
        // Chandeliers
        int dx = Math.abs(c.gx % 12 - 6);
        int dz = Math.abs(c.gz % 12 - 6);
        if (dx + dz == 0) {
            c.fill(8, c.headroom, DARK_PLANKS);
        }
        else if (dx + dz == 1) {
            c.set(8, WARM_LAMP);
        }
    }

    /**
     * Tall tiled halls with still pools. The water is level with the floor, so
     * it is always possible to climb out.
     */
    static void poolrooms(@NotNull Column c) {
        c.glow();
        if ((c.x + c.z & 1) == 0) {
            c.set(0, TILE);
        }
        if (Math.floorMod(c.x, 12) / 2 == 2 && Math.floorMod(c.z, 12) / 2 == 2) {
            c.ceiling(SEA_LANTERN);
        }
        int u = Math.abs(c.gx - 24);
        int v = Math.abs(c.gz - 24);
        int reach = Math.max(u, v);
        if (c.clear || reach > 18) {
            return;
        }
        int type = c.rollSquare(1);
        if (type < 35) {
            pool(c, reach, 16, 4);
            // Columns standing in the water
            if (u >= 8 && u <= 9 && v >= 8 && v <= 9) {
                c.fill(-3, c.headroom, POOL_WALL);
            }
        }
        else if (type < 52) {
            // Four smaller ones
            pool(c, Math.max(Math.abs(u - 9), Math.abs(v - 9)), 6, 3);
        }
        else if (type < 72) {
            if ((u - 10) * (u - 10) + (v - 10) * (v - 10) <= 10) {
                c.wall(QUARTZ);
            }
        }
        else if (reach == 18) {
            // A room of arches around a round pool
            int along = Math.min(u, v);
            if (along == 12 || along == 18) {
                c.wall(POOL_WALL);
            }
            else {
                c.fill(along < 12 ? 14 - along * along / 12 : 5, c.headroom, POOL_WALL);
            }
        }
        else if (u * u + v * v <= 121) {
            pool(c, (int) Math.sqrt(u * u + v * v), 11, 3);
        }
    }

    private static void pool(Column c, int reach, int radius, int depth) {
        if (reach > radius) {
            return;
        }
        if (reach == radius) {
            c.set(0, POOL_EDGE);
            return;
        }
        // One step down all around
        int bottom = reach == radius - 1 ? 1 : depth;
        c.set(-bottom, Math.floorMod(c.x, 8) == 4 && Math.floorMod(c.z, 8) == 4 ? SEA_LANTERN : POOL_BOTTOM);
        for (int dy = -bottom + 1; dy <= 0; dy++) {
            c.set(dy, WATER);
        }
    }
}

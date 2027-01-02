package org.terraform.backrooms;

import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;

import static org.terraform.backrooms.Blocks.*;

/**
 * Levels 6 to 8, the dreamcore ones: still water, the playground and the sky
 * rooms
 */
final class DreamLevels {
    private static final BlockData PALE_BLUE = of("LIGHT_BLUE_WOOL");
    private static final BlockData SKY_BLUE = of("LIGHT_BLUE_CONCRETE");
    private static final BlockData CLOUD = of("WHITE_WOOL");
    private static final BlockData PINK = of("PINK_WOOL");
    private static final BlockData LILAC = of("MAGENTA_TERRACOTTA");
    private static final BlockData MOSS = of("MOSS_BLOCK", "GRASS_BLOCK");
    private static final BlockData TRUNK = of("CHERRY_LOG", "BIRCH_LOG");
    private static final BlockData BLOSSOM = leaves("CHERRY_LEAVES", "FLOWERING_AZALEA_LEAVES");
    private static final BlockData STEP = state("quartz_stairs[facing=east]");

    private static final BlockData NIGHT = of("BLACK_CONCRETE");
    private static final BlockData NIGHT_PURPLE = of("BLUE_CONCRETE");
    private static final BlockData TURF = of("GREEN_WOOL");
    private static final BlockData TURF_STRIPE = of("GREEN_CONCRETE");
    private static final BlockData PATH = of("ORANGE_TERRACOTTA");
    private static final BlockData LAMP_POST = of("DARK_OAK_FENCE");
    private static final BlockData DUSK = lightOf(10);
    private static final BlockData[] MATS = {of("RED_WOOL"), of("BLUE_WOOL"), of("YELLOW_WOOL"), of("PURPLE_WOOL")};
    private static final BlockData[] RAINBOW = {
            of("PURPLE_CONCRETE"), of("LIGHT_BLUE_CONCRETE"), of("LIME_CONCRETE"),
            of("YELLOW_CONCRETE"), of("ORANGE_CONCRETE"), of("RED_CONCRETE")
    };
    private static final BlockData SLIDE = of("YELLOW_CONCRETE");
    private static final BlockData POST = of("RED_CONCRETE");
    private static final BlockData CHAIN = of("OAK_FENCE");
    private static final BlockData SEAT = state("birch_slab[type=bottom]");
    private static final BlockData PLAY_STAIRS = state("birch_stairs[facing=east]");

    private static final BlockData MOON = of("PEARLESCENT_FROGLIGHT", "SEA_LANTERN");
    private static final BlockData LONE_LOWER = half("birch_door", "lower");
    private static final BlockData LONE_UPPER = half("birch_door", "upper");


    private DreamLevels() {
    }

    /**
     * A flooded hall without end, one block deep, under a sunset ceiling.
     * Walkways follow some of the grid lines.
     */
    static void stillWater(@NotNull Column c) {
        c.glow();
        double dusk = c.noise(1, c.x, c.z, 40) * 0.7 + c.noise(2, c.x, c.z, 13) * 0.3;
        c.ceiling(dusk < 0.36 ? LILAC : dusk < 0.56 ? PINK : dusk < 0.64 ? CLOUD : PALE_BLUE);
        // Each stretch between two crossings is there or not
        int nearX = Math.floorDiv(c.x + 24, 48);
        int nearZ = Math.floorDiv(c.z + 24, 48);
        boolean walkway = c.lineX <= 1 && c.roll(5, nearX, Math.floorDiv(c.z, 48)) < 50
                          || c.lineZ <= 1 && c.roll(6, Math.floorDiv(c.x, 48), nearZ) < 50;
        if (c.clear || walkway) {
            c.set(0, QUARTZ);
            return;
        }
        int dx = c.gx - 24;
        int dz = c.gz - 24;
        int square = dx * dx + dz * dz;
        int type = c.rollSquare(3);
        if (type < 30) {
            // One column holding it all up
            if (square <= 14) {
                c.fill(0, c.headroom, QUARTZ);
            }
        }
        else if (type < 46) {
            // An island with a tree in bloom
            if (square <= 64) {
                c.set(0, MOSS);
            }
            if (square == 0) {
                c.fill(1, 9, TRUNK);
            }
            for (int dy = 6; dy <= 14; dy++) {
                int up = dy - 9;
                if (dy > 9 || square > 0) {
                    if (square + up * up * 2 <= 27 + c.hash(4, c.x, c.z + dy) % 4) {
                        c.set(dy, BLOSSOM);
                    }
                }
            }
        }
        else if (type < 56) {
            // Stairs that stop in mid-air
            if (Math.abs(dz) <= 1 && dx >= -12 && dx <= 8) {
                int step = dx + 13;
                c.fill(Math.max(0, step - 2), step - 1, QUARTZ);
                c.set(step, STEP);
            }
        }
        else if (type < 68) {
            loneDoor(c, dx, dz, 0);
        }
    }

    // An ordinary door that leads nowhere, standing by itself
    private static void loneDoor(Column c, int dx, int dz, int ground) {
        if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
            c.set(ground, QUARTZ);
        }
        if (dz != 0 || Math.abs(dx) > 1) {
            return;
        }
        if (dx != 0) {
            c.fill(ground + 1, ground + 3, WHITE);
            return;
        }
        c.set(ground + 1, LONE_LOWER);
        c.set(ground + 2, LONE_UPPER);
        c.set(ground + 3, WHITE);
    }

    // Painted sky: light blue with clouds on it
    private static BlockData sky(Column c, double across, double up) {
        double cloud = c.noise(21, across, up * 2.2, 17) * 0.65 + c.noise(22, across, up * 2.2, 6) * 0.35;
        return cloud > 0.64 ? CLOUD : cloud > 0.58 ? PALE_BLUE : SKY_BLUE;
    }

    /**
     * A playground after closing time: dark turf under a painted night sky, with
     * winding paths, pools of lamplight and toys made for someone much larger.
     * No walls anywhere.
     */
    static void playground(@NotNull Column c) {
        int nx = Math.floorMod(c.x, 12);
        int nz = Math.floorMod(c.z, 12);
        if (nx == 3 && nz == 3 || nx == 9 && nz == 9) {
            c.set(3, DUSK);
        }
        long speck = c.hash(1, c.x, c.z);
        c.ceiling(Math.floorMod(speck, 400L) < 3 ? SEA_LANTERN
                : c.noise(2, c.x, c.z, 38) * 0.7 + c.noise(3, c.x, c.z, 12) * 0.3 > 0.58 ? NIGHT_PURPLE : NIGHT);
        boolean path = Math.abs(c.noise(4, c.x, c.z, 52) - 0.5) < 0.045;
        c.set(0, path ? PATH : Math.floorMod(c.x + c.z, 16) < 8 ? TURF : TURF_STRIPE);
        if (c.clear || c.isTaken()) {
            return;
        }
        int dx = c.gx - 24;
        int dz = c.gz - 24;
        if (Math.abs(dx) == 16 && Math.abs(dz) == 16) {
            if (c.roll(5, c.x, c.z) < 70) {
                c.fill(1, 7, LAMP_POST);
                c.set(8, WARM_LAMP);
            }
            return;
        }
        int type = c.rollSquare(6);
        if (type >= 64) {
            return;
        }
        if (type >= 55) {
            tunnelHill(c, dx, dz);
            return;
        }
        // Soft ground under everything, in one colour
        int square = dx * dx + dz * dz;
        if (square <= 18 * 18) {
            int colour = (int) Math.floorMod(c.hash(7, Math.floorDiv(c.x, 48), Math.floorDiv(c.z, 48)), 4L);
            c.set(0, square > 16 * 16 ? CLOUD : MATS[colour]);
        }
        if (type < 13) {
            slide(c, dx, dz);
        }
        else if (type < 21) {
            // A rainbow to walk under
            if (Math.abs(dz) <= 1) {
                for (int dy = 1; dy <= 17; dy++) {
                    double r = Math.sqrt(dx * dx + dy * dy);
                    int band = (int) Math.floor(r - 11);
                    if (band >= 0 && band < RAINBOW.length) {
                        c.set(dy, RAINBOW[band]);
                    }
                }
            }
        }
        else if (type < 31) {
            // Toy blocks left out
            block(c, dx + 7, dz + 5, 1, 4, 0);
            block(c, dx + 6, dz + 6, 10, 3, 2);
            block(c, dx + 7, dz + 5, 17, 2, 3);
            block(c, dx - 8, dz + 3, 1, 3, 1);
            block(c, dx - 1, dz - 11, 1, 2, 3);
        }
        else if (type < 39) {
            ballPit(c, square, dx, dz);
        }
        else if (type < 47) {
            swings(c, dx, dz);
        }
        else {
            carousel(c, square, dx, dz);
        }
    }

    private static void block(Column c, int dx, int dz, int from, int radius, int colour) {
        if (Math.abs(dx) <= radius && Math.abs(dz) <= radius) {
            // White edges, like the printed ones
            boolean edge = Math.abs(dx) == radius && Math.abs(dz) == radius;
            c.fill(from, from + radius * 2, edge ? CLOUD : MATS[colour]);
            if (Math.abs(dx) == radius || Math.abs(dz) == radius) {
                c.set(from, CLOUD);
                c.set(from + radius * 2, CLOUD);
            }
        }
    }

    private static void slide(Column c, int dx, int dz) {
        if (Math.abs(dx) <= 2 && Math.abs(dz) <= 2) {
            // The tower
            c.set(14, SLIDE);
            if (Math.abs(dx) == 2 && Math.abs(dz) == 2) {
                c.fill(1, 19, POST);
            }
            else if (Math.abs(dz) == 2) {
                c.set(15, CLOUD);
            }
            c.fill(20, 22 - Math.max(Math.abs(dx), Math.abs(dz)), POST);
            return;
        }
        if (Math.abs(dz) > 2) {
            return;
        }
        int step = 17 - Math.abs(dx);
        if (step < 1 || step > 14) {
            return;
        }
        if (Math.abs(dz) == 2) {
            c.fill(step, step + 1, dx < 0 ? POST : SLIDE);
        }
        else if (dx < 0) {
            c.fill(Math.max(1, step - 1), step - 1, SLIDE);
            c.set(step, PLAY_STAIRS);
        }
        else {
            c.set(step, SLIDE);
        }
    }

    private static void ballPit(Column c, int square, int dx, int dz) {
        if (square > 14 * 14) {
            return;
        }
        if (square > 12 * 12) {
            // Open in the middle of each side, to get back out
            if (Math.abs(dx) > 2 && Math.abs(dz) > 2) {
                c.set(1, CLOUD);
            }
            return;
        }
        // Balls up to just under the floor
        c.set(0, AIR);
        c.set(-1, RAINBOW[(int) Math.floorMod(c.hash(8, c.x, c.z), (long) RAINBOW.length)]);
    }

    private static void swings(Column c, int dx, int dz) {
        int along = Math.abs(dx);
        if (along > 13 || Math.abs(dz) > 1) {
            return;
        }
        if (along >= 12) {
            c.fill(1, 17, POST);
        }
        c.fill(18, 19, POST);
        int seat = Math.abs(along - 6);
        if (seat <= 2) {
            c.set(3, SEAT);
            if (seat == 2 && dz == 0) {
                c.fill(4, 17, CHAIN);
            }
        }
    }

    // Stopped mid-turn, with the lights still on
    private static void carousel(Column c, int square, int dx, int dz) {
        if (square > 12 * 12) {
            return;
        }
        double angle = Math.atan2(dz, dx) / Math.PI * 6;
        boolean stripe = Math.floorMod((int) Math.floor(angle), 2) == 0;
        c.set(0, stripe ? CLOUD : PINK);
        int rise = (int) ((12 - Math.sqrt(square)) / 2.5);
        c.set(9 + rise, stripe ? POST : CLOUD);
        if (square <= 4) {
            c.fill(1, 8 + rise, square == 4 ? WARM_LAMP : SLIDE);
        }
        else if (square > 11 * 11) {
            c.set(8, stripe ? WARM_LAMP : POST);
        }
        // Eight poles, each with something to sit on
        int a = Math.abs(dx);
        int b = Math.abs(dz);
        if (a == 8 && b == 0 || a == 0 && b == 8 || a == 6 && b == 6) {
            c.fill(1, 8 + rise, CHAIN);
            c.fill(2, 3, MATS[(a + dx + dz) & 3]);
        }
    }

    private static void tunnelHill(Column c, int dx, int dz) {
        int square = dx * dx + dz * dz;
        // Up a block at a time, so it can be walked over from any side
        int height = (int) Math.round(7 * (1 - Math.sqrt(square) / 17));
        if (height <= 0) {
            return;
        }
        if (Math.abs(dz) <= 2) {
            // The pipe through it
            int roof = Math.abs(dz) == 2 ? 1 : 4;
            if (Math.abs(dz) < 2) {
                c.set(0, PATH);
            }
            if (height < 4) {
                if (Math.abs(dz) == 2) {
                    c.fill(1, height, SLIDE);
                }
                return;
            }
            c.fill(roof, 4, SLIDE);
            c.fill(5, height, TURF);
            return;
        }
        c.fill(1, height, TURF);
    }

    /**
     * White halls 96 blocks wide and 72 high, tiled and bright. Rows of windows
     * as tall as a house and a round hole in each ceiling look out on a sky that
     * is only painted there. Huge arches lead from hall to hall.
     */
    static void skyRooms(@NotNull Column c) {
        c.glow();
        int roomX = Math.floorDiv(c.x - 24, 96);
        int roomZ = Math.floorDiv(c.z - 24, 96);
        int wallX = Math.floorMod(c.x - 24, 96);
        int wallZ = Math.floorMod(c.z - 24, 96);
        int dx = wallX - 48;
        int dz = wallZ - 48;
        int square = dx * dx + dz * dz;
        if (square <= 34 * 34) {
            c.ceiling(square > 32 * 32 ? QUARTZ : sky(c, c.x, c.z));
        }
        else {
            c.ceiling(Math.floorMod(c.x, 8) == 0 || Math.floorMod(c.z, 8) == 0 ? LIGHT_GRAY : WHITE);
        }
        c.set(0, Math.floorMod(c.x, 8) == 0 || Math.floorMod(c.z, 8) == 0 ? LIGHT_GRAY : WHITE);
        // Two thick, so that the windows are set back
        int fromX = Math.min(wallX, 96 - wallX);
        int fromZ = Math.min(wallZ, 96 - wallZ);
        if (fromX <= 1 || fromZ <= 1) {
            skyWall(c, fromX <= 1 && fromZ <= 1 ? 0 : fromX <= 1 ? wallZ : wallX, fromX <= 1 ? c.z : c.x,
                    Math.min(fromX, fromZ));
            return;
        }
        if (c.clear || c.isTaken()) {
            return;
        }
        int thing = c.roll(6, roomX, roomZ);
        if (thing < 16) {
            // A row of doors, all the same
            if (Math.abs(dz) <= 2 && Math.abs(dx) <= 26) {
                loneDoor(c, Math.floorMod(dx + 5, 10) - 5, dz, 0);
            }
        }
        else if (thing < 32) {
            // A moon that came down
            for (int dy = 14; square <= 90 && dy <= 32; dy++) {
                int r = square + (dy - 23) * (dy - 23);
                if (r <= 90 && r > 64) {
                    c.set(dy, c.noise(7, c.x + dy, c.z - dy, 5) > 0.68 ? CLOUD : MOON);
                }
            }
        }
        else if (thing < 48) {
            // One long flight up towards the hole in the ceiling
            if (Math.abs(dz) <= 1 && dx >= -18 && dx <= 17) {
                int step = dx + 19;
                c.fill(Math.max(1, step - 2), step - 1, QUARTZ);
                c.set(step, STEP);
            }
        }
        else if (thing < 72) {
            // Clouds that came in and settled, low enough to walk over
            double edge = Math.min(1, (40 - Math.sqrt(square)) / 14);
            int height = (int) ((c.noise(3, c.x, c.z, 16) * 0.75 + c.noise(4, c.x, c.z, 7) * 0.25 - 0.4) * 12 * edge);
            if (edge > 0 && height > 0 && c.lineX > 6 && c.lineZ > 6) {
                c.fill(1, Math.min(height, Math.min(c.lineX, c.lineZ) - 6), CLOUD);
            }
        }
    }

    /**
     * @param along 0 to 95, with the open grid lines at 24 and 72. 0 is a corner.
     * @param depth 0 in the middle of the wall, 1 on its faces
     */
    private static void skyWall(Column c, int along, int across, int depth) {
        // Every 48 blocks an arch, and three windows between each two
        int fromArch = Math.abs(Math.floorMod(along, 48) - 24);
        int open = 0;
        if (fromArch <= 7) {
            open = 30 + (int) Math.sqrt(64 - fromArch * fromArch);
        }
        // Windows are 7 wide around 0 and 11 either side of it
        int fromMiddle = 24 - fromArch;
        int pane = Math.abs(fromMiddle - 11);
        int top = pane <= 3 ? 52 + (int) Math.sqrt(16 - pane * pane) : 0;
        for (int dy = open + 1; dy <= c.headroom; dy++) {
            if (dy >= 8 && dy <= top) {
                // Crossbars
                boolean bar = pane == 0 || dy % 9 == 0;
                if (depth == 0) {
                    c.set(dy, bar ? WHITE : sky(c, across, dy));
                }
                else {
                    c.set(dy, AIR);
                }
            }
            else {
                c.set(dy, dy <= 2 || dy == c.headroom ? QUARTZ : WHITE);
            }
        }
    }
}

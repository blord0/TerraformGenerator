package org.terraform.backrooms;

import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;

import static org.terraform.backrooms.Blocks.*;

/**
 * Levels 10 to 13, the second stack: the library, the station, the pipeworks
 * and the dry sea. As in the others, the grid lines always stay open.
 */
final class FarLevels {
    private static final BlockData CANDLELIGHT = lightOf(10);
    private static final BlockData EMBERS = lightOf(11);

    static final BlockData BOOKS = of("BOOKSHELF");
    private static final BlockData CARPET = of("BROWN_WOOL");
    static final BlockData SHELF_END = of("STRIPPED_DARK_OAK_WOOD", "DARK_OAK_PLANKS");
    static final BlockData LEDGE = of("SPRUCE_PLANKS");
    private static final BlockData READING_TABLE = state("dark_oak_slab[type=top]");
    private static final BlockData STOOL_NORTH = state("spruce_stairs[facing=north]");
    private static final BlockData STOOL_SOUTH = state("spruce_stairs[facing=south]");

    static final BlockData BRICK = of("BRICKS");
    static final BlockData TILE_BAND = of("DARK_PRISMARINE");
    static final BlockData PLATFORM = of("POLISHED_ANDESITE");
    private static final BlockData EDGE = of("YELLOW_CONCRETE");
    private static final BlockData BALLAST = of("GRAVEL");
    private static final BlockData RAIL = state("rail[shape=east_west]");
    private static final BlockData HANGER = of("DARK_OAK_FENCE");
    private static final BlockData[] TRAINS = {of("GREEN_CONCRETE"), of("RED_TERRACOTTA"), of("CYAN_CONCRETE")};
    private static final BlockData TRAIN_FLOOR = of("GRAY_CONCRETE");
    private static final BlockData SEATS_NORTH = state("warped_stairs[facing=north]");
    private static final BlockData SEATS_SOUTH = state("warped_stairs[facing=south]");

    static final BlockData[] COPPER = {
            of("COPPER_BLOCK", "ORANGE_TERRACOTTA"), of("EXPOSED_COPPER", "BROWN_TERRACOTTA"),
            of("WEATHERED_COPPER", "GREEN_TERRACOTTA"), of("OXIDIZED_COPPER", "CYAN_TERRACOTTA")
    };
    static final BlockData GRATE = of("CUT_COPPER", "ORANGE_TERRACOTTA");
    static final BlockData FIRE = of("SHROOMLIGHT", "GLOWSTONE");
    static final BlockData IRON = of("GRAY_CONCRETE");
    private static final BlockData VALVE = of("RED_CONCRETE");

    private static final BlockData SAND = of("SAND");
    private static final BlockData SANDSTONE = of("SANDSTONE");
    private static final BlockData SHINGLE = of("GRAVEL");
    private static final BlockData BONE = of("BONE_BLOCK");
    private static final BlockData ROCK = of("STONE");
    private static final BlockData WET_ROCK = of("MOSSY_COBBLESTONE");
    private static final BlockData DRY_KELP = of("DEAD_BUSH");
    private static final BlockData[] DEAD_CORAL = {
            of("DEAD_BRAIN_CORAL_BLOCK", "STONE"), of("DEAD_TUBE_CORAL_BLOCK", "STONE"), of("DEAD_HORN_CORAL_BLOCK", "STONE")
    };

    private FarLevels() {
    }

    private static int square(int a, int b) {
        return a * a + b * b;
    }

    /**
     * Bookshelves as tall as buildings, in rows along x
     */
    static void library(@NotNull Column c) {
        c.glow(CANDLELIGHT);
        int line = Math.min(c.lineX, c.lineZ);
        if (line <= 1) {
            c.set(0, CARPET);
        }
        else if (((c.x >> 1) + (c.z >> 1) & 1) == 0) {
            c.set(0, DARK_PLANKS);
        }
        if (Math.floorMod(c.x, 8) == 0 || Math.floorMod(c.z, 8) == 0) {
            c.ceiling(DARK_PLANKS);
        }
        if (c.clear || c.isTaken()) {
            return;
        }
        int dx = c.gx - 24;
        int dz = c.gz - 24;
        int type = c.rollSquare(1);
        if (type < 16) {
            readingRoom(c, dx, dz);
        }
        else if (type < 24) {
            // Books nobody put back
            int reach = Math.max(Math.abs(dx), Math.abs(dz));
            int height = 34 - reach * 5 + c.roll(2, c.x, c.z) / 30;
            if (reach <= 6 && height > 0) {
                c.fill(1, height, BOOKS);
            }
        }
        else if (line >= 6) {
            shelves(c, dx);
        }
    }

    private static void shelves(Column c, int dx) {
        int row = (c.gz - 6) % 6;
        int fromMiddle = Math.abs(dx);
        // An aisle across the middle of them all
        if (row > 1 || fromMiddle < 3) {
            return;
        }
        int height = 12 + c.rollSquare(3) % 5 * 8;
        if (fromMiddle == 3 || fromMiddle == 18) {
            c.fill(1, height + 1, SHELF_END);
            return;
        }
        // Here and there the lower shelves are gone, which leaves a way through
        boolean gone = fromMiddle >= 8 && fromMiddle <= 12
                       && c.roll(4, Math.floorDiv(c.x, 48) * 2 + (dx > 0 ? 1 : 0), c.z - row) < 15;
        c.fill(gone ? 5 : 1, height, BOOKS);
        for (int dy = gone ? 4 : 7; dy < height; dy += 7) {
            c.set(dy, LEDGE);
        }
        c.set(height + 1, LEDGE);
    }

    private static void readingRoom(Column c, int dx, int dz) {
        int along = Math.abs(dx);
        if (along > 15 || Math.abs(dz) > 14 || along < 2) {
            return;
        }
        int row = Math.floorMod(dz, 7);
        if (row == 3) {
            c.set(1, READING_TABLE);
            if (along % 5 == 4) {
                c.set(2, GREEN_LAMP);
            }
        }
        else if ((row == 2 || row == 4) && c.roll(5, c.x, c.z) < 45) {
            c.set(1, row == 2 ? STOOL_NORTH : STOOL_SOUTH);
        }
    }

    /**
     * Platforms without end under brick vaults, with a track every 48 blocks
     */
    static void station(@NotNull Column c) {
        int dz = c.gz - 24;
        int fromTrack = Math.abs(dz);
        c.glow(CANDLELIGHT);
        int vault = 9 + (int) (Math.sqrt(24 * 24 - fromTrack * fromTrack) * 0.7);
        int rib = Math.floorMod(c.x, 12);
        c.fill(rib == 6 ? vault : vault + 1, c.headroom, rib == 6 ? TILE_BAND : BRICK);
        if (fromTrack == 12 && rib == 0) {
            c.fill(8, vault, HANGER);
            c.set(7, c.roll(1, c.x, c.z) < 15 ? LIGHT_GRAY : WARM_LAMP);
        }
        if (fromTrack > 3 && Math.floorMod(c.x, 6) < 3 == Math.floorMod(c.z, 6) < 3) {
            c.set(0, PLATFORM);
        }
        track(c, dz, c.lineX <= 4);
        if (c.clear || c.isTaken()) {
            return;
        }
        if ((fromTrack == 15 || fromTrack == 16) && (rib == 6 || rib == 7)) {
            c.fill(1, vault, BRICK);
            c.fill(2, 3, TILE_BAND);
        }
        else if (fromTrack == 9 && Math.abs(Math.floorMod(c.x, 24) - 11) <= 2 && c.rollSquare(2) < 60) {
            c.set(1, dz < 0 ? STOOL_NORTH : STOOL_SOUTH);
        }
        if (fromTrack <= 2 && c.gx >= 7 && c.gx <= 41 && c.rollSquare(3) < 24) {
            train(c, c.gx - 7, 34, dz, c.rollSquare(4));
        }
    }

    /**
     * @param w blocks from the middle of the track, which is 5 wide and a block deep
     */
    static void track(@NotNull Column c, int w, boolean crossing) {
        int off = Math.abs(w);
        if (off == 3) {
            c.set(0, EDGE);
        }
        else if (off <= 2 && !crossing) {
            c.set(-1, BALLAST);
            c.set(0, off == 0 ? RAIL : AIR);
        }
        else if (off <= 2) {
            c.set(0, PLATFORM);
        }
    }

    /**
     * A carriage standing on a track, level with the platforms and with its
     * doors open
     */
    static void train(@NotNull Column c, int along, int length, int w, int number) {
        int off = Math.abs(w);
        boolean end = along == 0 || along == length;
        BlockData paint = TRAINS[number % TRAINS.length];
        c.set(0, TRAIN_FLOOR);
        c.set(5, off == 2 ? paint : along % 6 == 3 && off == 0 ? SOFT_LAMP : LIGHT_GRAY);
        if (!end && off < 2) {
            if (off == 1 && along % 12 >= 1 && along % 12 <= 3) {
                c.set(1, w < 0 ? SEATS_NORTH : SEATS_SOUTH);
            }
            return;
        }
        c.set(4, paint);
        if (!end && along % 12 >= 5 && along % 12 <= 7) {
            return;
        }
        c.set(1, paint);
        c.fill(2, 3, (end ? off < 2 : along % 4 != 0) ? GLASS : paint);
    }

    /**
     * A dark hall full of copper pipes, tanks and furnaces that are still lit
     */
    static void pipeworks(@NotNull Column c) {
        c.glow(EMBERS);
        if (Math.floorMod(c.x, 6) == 0 || Math.floorMod(c.z, 6) == 0) {
            c.set(0, GRATE);
        }
        if (c.isTaken()) {
            return;
        }
        // Overhead, straight on for 192 blocks at a time
        overhead(c, c.gz, Math.floorDiv(c.z, 48), c.x, 14, 1);
        overhead(c, c.gx, Math.floorDiv(c.x, 48), c.z, 26, 2);
        if (c.clear) {
            return;
        }
        int dx = c.gx - 24;
        int dz = c.gz - 24;
        int type = c.rollSquare(3);
        BlockData metal = COPPER[c.rollSquare(5) % COPPER.length];
        if (type < 22) {
            tank(c, dx, dz, 9, 24 + c.rollSquare(4) % 16, metal);
        }
        else if (type < 40) {
            // Risers
            int off = square(Math.abs(dx) - 9, Math.abs(dz) - 9);
            if (off <= 11) {
                for (int dy = 1; dy <= c.headroom; dy++) {
                    c.set(dy, dy % 13 < 2 ? IRON : metal);
                }
            }
            else if (off <= 18) {
                c.fill(1, 2, IRON);
            }
        }
        else if (type < 54) {
            furnace(c, dx, dz, metal);
        }
        else if (type < 62 && Math.abs(dz) <= 1) {
            // A valve wheel, for someone larger
            if (dx == 0) {
                c.fill(1, 10, IRON);
            }
            for (int dy = 3; dy <= 17; dy++) {
                int r = square(dx, dy - 10);
                if (r <= 52 && r >= 32 || r < 32 && dz == 0 && (dx == 0 || dy == 10)) {
                    c.set(dy, VALVE);
                }
            }
        }
    }

    private static void overhead(Column c, int across, int line, int along, int height, int salt) {
        int stretch = Math.floorDiv(along, 192);
        for (int side = 0; side < 2; side++) {
            int off = across - (side == 0 ? 11 : 37);
            long h = c.hash(20 + salt, line * 2 + side, stretch);
            if (Math.abs(off) > 4 || Math.floorMod(h, 100L) >= 60) {
                continue;
            }
            int middle = height + (int) Math.floorMod(h >>> 10, 7L);
            int radius = 2 + (int) Math.floorMod(h >>> 20, 2L);
            boolean collar = Math.floorMod(along, 16) < 2;
            BlockData metal = collar ? IRON : COPPER[(int) Math.floorMod(h >>> 30, 4L)];
            double most = radius + (collar ? 1.4 : 0.4);
            for (int dy = middle - radius - 1; dy <= middle + radius + 1; dy++) {
                if (square(off, dy - middle) <= most * most) {
                    c.set(dy, metal);
                }
            }
        }
    }

    static void tank(@NotNull Column c, int dx, int dz, int radius, int height, @NotNull BlockData metal) {
        int r = square(dx, dz);
        int most = radius * radius + radius;
        if (r > most) {
            return;
        }
        int top = height + (int) (Math.sqrt(most - r) * 0.5);
        for (int dy = 1; dy <= top; dy++) {
            c.set(dy, dy % 8 == 1 ? IRON : metal);
        }
        // A gauge down the front
        if (dx == 0 && dz == radius) {
            c.fill(3, height - 3, FIRE);
        }
    }

    private static void furnace(Column c, int dx, int dz, BlockData metal) {
        int a = Math.abs(dx);
        int b = Math.abs(dz);
        if (a > 8 || b > 6) {
            return;
        }
        c.fill(1, 12 - Math.max(0, a - 6), a == 8 || b == 6 ? IRON : metal);
        if (dz > 2 && a <= 3) {
            // The mouth
            c.fill(1, 5, dz == 3 ? FIRE : AIR);
        }
        if (a <= 2 && b <= 2) {
            c.fill(13, c.headroom, IRON);
        }
    }

    /**
     * The sea floor, with everything that sank to it, under an open sky
     */
    static void drySea(@NotNull Column c) {
        c.fill(-BackroomsLevel.UNDERFLOOR, -1, SANDSTONE);
        // Level around doors and whatever large thing is here
        int fromDoor = Math.max(Math.abs(c.doorX), Math.abs(c.doorZ));
        double fade = Math.min(1, Math.max(0, fromDoor - 6) / 10.0);
        if (c.isTaken()) {
            fade = Math.min(fade, (c.gap - 1) / 6.0);
        }
        double dune = c.noise(1, c.x, c.z, 41) * 0.7 + c.noise(2, c.x, c.z, 15) * 0.3;
        int ground = (int) (Math.max(0, dune - 0.3) * 13 * fade);
        double patch = c.noise(3, c.x, c.z, 24);
        int roll = c.roll(4, c.x, c.z);
        c.fill(0, ground, SAND);
        if (patch > 0.74 && roll < 70) {
            c.set(ground, SHINGLE);
        }
        if (c.clear || c.isTaken()) {
            return;
        }
        int dx = c.gx - 24;
        int dz = c.gz - 24;
        int type = c.rollSquare(5);
        if (type < 9) {
            whale(c, dx, dz, ground);
        }
        else if (type < 20) {
            boat(c, dx, dz, ground);
        }
        else if (type < 36) {
            // A rock that used to be an island
            double edge = 11 + c.noise(6, c.x, c.z, 5) * 4 - Math.sqrt(square(dx, dz));
            if (edge > 0) {
                int height = (int) Math.min(26, edge * edge * 0.3 + edge);
                for (int dy = 1; dy <= height; dy++) {
                    c.set(dy, c.roll(7, c.x * 31 + dy, c.z) < 25 ? WET_ROCK : ROCK);
                }
            }
        }
        else if (type < 50) {
            // Coral, long dead
            if (square(dx, dz) < 18 * 18 && roll < 9) {
                c.fill(ground + 1, ground + 1 + c.roll(8, c.x, c.z) % 5, DEAD_CORAL[roll % 3]);
            }
        }
        else if (type < 57) {
            // A buoy
            for (int dy = 1; dy <= 8; dy++) {
                if (square(dx, dz) + (dy - 4) * (dy - 4) <= 18) {
                    c.set(dy + ground, dy > 4 ? WHITE : VALVE);
                }
            }
            if (dx == 0 && dz == 0) {
                c.fill(ground + 9, ground + 11, HANGER);
                c.set(ground + 12, WARM_LAMP);
            }
        }
        else if (roll < 2 && patch <= 0.74) {
            c.set(ground + 1, DRY_KELP);
        }
    }

    private static void whale(Column c, int dx, int dz, int ground) {
        if (dx < -18 || dx > 17) {
            return;
        }
        int off = Math.abs(dz);
        if (dx >= 9) {
            // The skull
            int half = 4 - (dx - 9) / 3;
            if (off <= half) {
                c.fill(ground + 1, ground + 5 - (dx - 9) / 3, BONE);
                if (dx == 11 && off == half) {
                    c.set(ground + 3, BLACK);
                }
            }
            return;
        }
        int size = 9 - Math.max(0, -dx - 4) / 3;
        if (dz == 0) {
            c.set(Math.max(ground + 1, size), BONE);
        }
        if (Math.floorMod(dx, 4) == 0) {
            for (int dy = ground + 1; dy <= size; dy++) {
                int r = square(dz, dy);
                if (r <= size * size && r > (size - 1) * (size - 1)) {
                    c.set(dy, BONE);
                }
            }
        }
    }

    // On its keel, with a hole in one side
    private static void boat(Column c, int dx, int dz, int ground) {
        int half = 4 - Math.max(0, dx - 2) / 3;
        int off = Math.abs(dz);
        if (Math.abs(dx) > 11 || off > half) {
            return;
        }
        if (off < half && dx > -11) {
            c.set(ground, LEDGE);
            if (dz == 0 && dx == 0) {
                c.fill(ground + 1, ground + 14, SHELF_END);
            }
        }
        else if (dx < -7 || dx > -4 || dz < 0) {
            c.fill(ground + 1, ground + 4 + Math.max(0, dx - 5) / 3, c.roll(9, c.x, c.z) < 15 ? SHELF_END : LEDGE);
        }
    }
}

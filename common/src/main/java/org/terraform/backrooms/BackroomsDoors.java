package org.terraform.backrooms;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.main.config.TConfig;

/**
 * Where the doors between levels are. The world is divided into squares, each
 * with one door at the same x and z on every level. Pairs of levels lead to
 * each other, and which levels are paired alternates, so every level can be
 * reached. If exits are turned on, a few squares' doors lead out instead.
 */
public final class BackroomsDoors {
    /**
     * Doors are only ever on multiples of this, and every level keeps those
     * points open
     */
    public static final int GRID = 48;
    /**
     * Blocks around a door that a level leaves empty
     */
    static final int CLEARING = 5;

    private BackroomsDoors() {
    }

    public enum Kind {
        UP, DOWN, EXIT
    }

    /**
     * Hash of a position, the same for the same seed
     */
    static long mix(long seed, int a, int b) {
        long h = seed ^ a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
        h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }

    /**
     * Width of the squares
     */
    public static int cell() {
        return Math.max(1, TConfig.c.BACKROOMS_DOOR_SPACING / GRID) * GRID;
    }

    public static int doorX(long seed, int cellX, int cellZ) {
        int cell = cell();
        return cellX * cell + (int) Math.floorMod(mix(seed ^ 101, cellX, cellZ), (long) (cell / GRID)) * GRID;
    }

    public static int doorZ(long seed, int cellX, int cellZ) {
        int cell = cell();
        return cellZ * cell + (int) Math.floorMod(mix(seed ^ 103, cellX, cellZ), (long) (cell / GRID)) * GRID;
    }

    static boolean isDoor(long seed, int x, int z) {
        int cellX = Math.floorDiv(x, cell());
        int cellZ = Math.floorDiv(z, cell());
        return x == doorX(seed, cellX, cellZ) && z == doorZ(seed, cellX, cellZ);
    }

    /**
     * One in every five squares may have an exit, and of those one in
     * backrooms.exit-door-rarity does, or none if that is 0
     */
    public static boolean isExit(long seed, int cellX, int cellZ) {
        int rarity = TConfig.c.BACKROOMS_EXIT_DOOR_RARITY;
        return rarity > 0 && Math.floorMod(cellX + 2 * cellZ, 5) == 0
               && Math.floorMod(mix(seed ^ 107, cellX, cellZ), (long) rarity) == 0;
    }

    /**
     * The level this square's door on a level leads to, or null if it leads out
     */
    public static @Nullable BackroomsLevel target(@NotNull BackroomsLevel level, long seed, int cellX, int cellZ) {
        if (isExit(seed, cellX, cellZ)) {
            return null;
        }
        int kind = Math.floorMod(cellX + 2 * cellZ, 5);
        if (kind == 0) {
            // A square without its exit pairs the levels one of the two usual ways
            kind = (mix(seed ^ 109, cellX, cellZ) & 1) == 0 ? 1 : 2;
        }
        boolean up = (level.ordinal() & 1) == (kind & 1);
        int count = BackroomsLevel.VALUES.length;
        return BackroomsLevel.VALUES[Math.floorMod(level.ordinal() + (up ? 1 : -1), count)];
    }

    static @NotNull Kind kind(@NotNull BackroomsLevel level, long seed, int cellX, int cellZ) {
        BackroomsLevel target = target(level, seed, cellX, cellZ);
        return target == null ? Kind.EXIT : target.ordinal() > level.ordinal() ? Kind.UP : Kind.DOWN;
    }
}

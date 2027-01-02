package org.terraform.backrooms;

import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.jetbrains.annotations.NotNull;

/**
 * The column of blocks being built, seen from one level: heights are relative
 * to the level's floor block.
 */
final class Column {
    private final ChunkData chunk;
    final long seed;
    int x;
    int z;
    /**
     * Position in the 48 block grid the levels are laid out on, 0 to 47
     */
    int gx;
    int gz;
    /**
     * Distance from the nearest line of that grid, which is always open
     */
    int lineX;
    int lineZ;
    /**
     * Position relative to this square's door
     */
    int doorX;
    int doorZ;
    private int cellX;
    private int cellZ;
    /**
     * Too close to a door for anything else
     */
    boolean clear;
    static final int FREE = Integer.MAX_VALUE;
    /**
     * Blocks to the food room or landmark that shares this place, or FREE. With
     * one there, nothing else large fits.
     */
    int gap;
    private BackroomsLevel level;
    private int floor;
    int headroom;

    Column(@NotNull ChunkData chunk, long seed) {
        this.chunk = chunk;
        this.seed = seed;
    }

    void moveTo(int x, int z) {
        this.x = x;
        this.z = z;
        gx = Math.floorMod(x, BackroomsDoors.GRID);
        gz = Math.floorMod(z, BackroomsDoors.GRID);
        lineX = Math.min(gx, BackroomsDoors.GRID - gx);
        lineZ = Math.min(gz, BackroomsDoors.GRID - gz);
        // Doors sit on a square's edge, so the nearest may belong to the next one
        int cell = BackroomsDoors.cell();
        long best = Long.MAX_VALUE;
        for (int i = 0; i <= 1; i++) {
            for (int j = 0; j <= 1; j++) {
                int cx = Math.floorDiv(x, cell) + i;
                int cz = Math.floorDiv(z, cell) + j;
                int dx = x - BackroomsDoors.doorX(seed, cx, cz);
                int dz = z - BackroomsDoors.doorZ(seed, cx, cz);
                long distance = (long) dx * dx + (long) dz * dz;
                if (distance < best) {
                    best = distance;
                    cellX = cx;
                    cellZ = cz;
                    doorX = dx;
                    doorZ = dz;
                }
            }
        }
        clear = Math.abs(doorX) <= BackroomsDoors.CLEARING && Math.abs(doorZ) <= BackroomsDoors.CLEARING;
    }

    /**
     * Blocks to the nearest door, counting diagonals as one
     */
    int distanceToDoor(int x, int z) {
        int cell = BackroomsDoors.cell();
        int nearest = Integer.MAX_VALUE;
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                int cx = Math.floorDiv(x, cell) + i;
                int cz = Math.floorDiv(z, cell) + j;
                int dx = Math.abs(x - BackroomsDoors.doorX(seed, cx, cz));
                int dz = Math.abs(z - BackroomsDoors.doorZ(seed, cx, cz));
                nearest = Math.min(nearest, Math.max(dx, dz));
            }
        }
        return nearest;
    }

    void enter(@NotNull BackroomsLevel level) {
        this.level = level;
        this.floor = level.floor();
        this.headroom = level.headroom();
    }

    void set(int dy, @NotNull BlockData block) {
        chunk.setBlock(x & 15, floor + dy, z & 15, block);
    }

    /**
     * Both ends included
     */
    void fill(int from, int to, @NotNull BlockData block) {
        for (int dy = from; dy <= to; dy++) {
            set(dy, block);
        }
    }

    /**
     * Floor to ceiling
     */
    void wall(@NotNull BlockData block) {
        fill(1, headroom, block);
    }

    void ceiling(@NotNull BlockData block) {
        set(headroom + 1, block);
    }

    /**
     * 0 to 99, the same for everything that asks with the same numbers
     */
    int roll(int salt, int a, int b) {
        return (int) Math.floorMod(hash(salt, a, b), 100L);
    }

    /**
     * {@link #roll} for the 48 block square this is in
     */
    int rollSquare(int salt) {
        return roll(salt, Math.floorDiv(x, BackroomsDoors.GRID), Math.floorDiv(z, BackroomsDoors.GRID));
    }

    long hash(int salt, int a, int b) {
        return BackroomsDoors.mix(seed + salt * 7919L + level.ordinal() * 104729L, a, b);
    }

    /**
     * Smooth noise from 0 to 1 with bumps about this many blocks wide
     */
    double noise(int salt, double atX, double atZ, double size) {
        double px = atX / size;
        double pz = atZ / size;
        int ix = (int) Math.floor(px);
        int iz = (int) Math.floor(pz);
        double fx = smooth(px - ix);
        double fz = smooth(pz - iz);
        double near = corner(salt, ix, iz) * (1 - fx) + corner(salt, ix + 1, iz) * fx;
        double far = corner(salt, ix, iz + 1) * (1 - fx) + corner(salt, ix + 1, iz + 1) * fx;
        return near * (1 - fz) + far * fz;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    private double corner(int salt, int a, int b) {
        return (hash(salt, a, b) >>> 40) / (double) (1 << 24);
    }

    /**
     * Even light with no visible source, for the rooms too tall for ceiling
     * lights to reach the floor. Call it before building anything else, so
     * that blocks replace the lights and not the other way around.
     */
    void glow() {
        glow(Blocks.LIGHT);
    }

    void glow(@NotNull BlockData light) {
        int lx = Math.floorMod(x, 12);
        int lz = Math.floorMod(z, 12);
        if (lx == 3 && lz == 3 || lx == 9 && lz == 9) {
            for (int dy = 4; dy <= headroom; dy += 12) {
                set(dy, light);
            }
            set(headroom, light);
        }
    }

    boolean isTaken() {
        return gap != FREE;
    }

    /**
     * The door, if this column is part of one. Goes last, over anything in its way.
     */
    void door() {
        if (Math.abs(doorX) > 1 || Math.abs(doorZ) > 1) {
            return;
        }
        Blocks.Door style = Blocks.door(BackroomsDoors.kind(level, seed, cellX, cellZ));
        set(0, style.frame());
        if (doorZ != 0) {
            return;
        }
        if (doorX != 0) {
            fill(1, 3, style.frame());
            return;
        }
        set(1, style.lower());
        set(2, style.upper());
        set(3, style.light());
    }
}

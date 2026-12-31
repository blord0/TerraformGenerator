package org.terraformnether;

import org.jetbrains.annotations.NotNull;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

/**
 * Where the ground is in one world. It only depends on the seed and the settings, so a chunk
 * can look at the ground of its neighbours before they exist, and always gets the right answer.
 */
public final class NetherTerrain {

    // Per-biome shaping profiles indexed by NetherBiomeProvider.IDX_*
    // [WASTES, CRIMSON, WARPED, SOUL_SAND, BASALT]
    private static final double[] THRESHOLD_OFFSET = {0.00, -0.01, -0.01, 0.075, -0.035};
    private static final double[] VERTICAL_STRETCH = {1.00, 1.05, 1.05, 1.45, 0.95};
    private static final double[] SHELF_MULT = {1.00, 1.45, 1.45, 0.85, 1.15};
    private static final double[] DETAIL_MULT = {0.45, 0.40, 0.40, 0.35, 1.10};
    private static final double[] VAULT_OPENING = {0.00, 0.03, 0.03, 0.11, 0.00};
    private static final double[] TERRACE = {1.00, 0.00, 0.00, 0.00, 0.45};
    private static final double TERRACE_HEIGHT = 12.0;

    // Basalt columns: rough width in blocks, height of the steps they stand on, and headroom they leave
    private static final int CELL_SIZE = 5;
    private static final int CELL_STEP = 3;
    private static final int CELL_HEADROOM = 9;
    private static final long CELL_SALT = 0x3C6EF372FE94F82BL;

    private static final int CACHED_CHUNKS = 2048;

    private final NetherNoise.SeedNoise noise;
    private final NetherConfig cfg;
    private final int topY;
    private final ConcurrentLRUCache<Long, Shape> shapes =
            new ConcurrentLRUCache<>("nether-shapes", CACHED_CHUNKS, 32, this::createShape);

    public NetherTerrain(NetherNoise.@NotNull SeedNoise noise, @NotNull NetherConfig cfg, int topY) {
        this.noise = noise;
        this.cfg = cfg;
        this.topY = topY;
    }

    public NetherNoise.@NotNull SeedNoise noise() {
        return noise;
    }

    public @NotNull NetherConfig config() {
        return cfg;
    }

    public int topY() {
        return topY;
    }

    public @NotNull Shape shape(int chunkX, int chunkZ) {
        return shapes.get(key(chunkX, chunkZ));
    }

    public boolean isSolid(int x, int y, int z) {
        return y < 0 || y >= topY || shape(x >> 4, z >> 4).isSolid(x & 15, y, z & 15);
    }

    public int biome(int x, int z) {
        return shape(x >> 4, z >> 4).biome(x & 15, z & 15);
    }

    /**
     * @return the highest solid block at or below y. Lava counts as open.
     */
    public int floorBelow(int x, int y, int z) {
        Shape shape = shape(x >> 4, z >> 4);
        while (y > 0 && !shape.isSolid(x & 15, y, z & 15)) {
            y--;
        }
        return y;
    }

    /**
     * @return the lowest solid block at or above y
     */
    public int ceilingAbove(int x, int y, int z) {
        Shape shape = shape(x >> 4, z >> 4);
        while (y < topY - 1 && !shape.isSolid(x & 15, y, z & 15)) {
            y++;
        }
        return y;
    }

    static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    /**
     * @return a number from 0 to 1 for the basalt column this block is part of. Neighbouring
     * blocks of the same column get the same number.
     */
    public double basaltColumn(int x, int z) {
        long seed = noise.seed() ^ CELL_SALT;
        int cellX = Math.floorDiv(x, CELL_SIZE);
        int cellZ = Math.floorDiv(z, CELL_SIZE);
        double best = Double.MAX_VALUE;
        int bestX = cellX;
        int bestZ = cellZ;
        for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
            for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
                double dx = (cx + NetherNoise.SeedNoise.hash01(seed, cx, 1, cz)) * CELL_SIZE - x;
                double dz = (cz + NetherNoise.SeedNoise.hash01(seed, cx, 2, cz)) * CELL_SIZE - z;
                double distance = dx * dx + dz * dz;
                if (distance < best) {
                    best = distance;
                    bestX = cx;
                    bestZ = cz;
                }
            }
        }
        return NetherNoise.SeedNoise.hash01(seed, bestX, 3, bestZ);
    }

    private Shape createShape(long key) {
        int baseX = (int) (key >> 32) << 4;
        int baseZ = (int) key << 4;
        int yCells = (topY + 3) / 4;

        double[][][] grid = new double[5][5][];
        double[] climate = new double[2];
        double[] weights = new double[5];
        double[][] basalt = new double[5][5];
        for (int ix = 0; ix < 5; ix++) {
            for (int iz = 0; iz < 5; iz++) {
                int wx = baseX + (ix << 2);
                int wz = baseZ + (iz << 2);
                NetherBiomeProvider.computeBlendWeights(noise, cfg, wx, wz, climate, weights);
                grid[ix][iz] = densityColumn(wx, wz, yCells, weights);
                basalt[ix][iz] = weights[NetherBiomeProvider.IDX_BASALT];
            }
        }

        Shape shape = new Shape(topY);
        boolean columns = cfg.decoration().enabled() && cfg.decoration().basaltColumns() > 0;
        for (int x = 0; x < 16; x++) {
            int gx = x >> 2;
            double fx = (x & 3) * 0.25;
            for (int z = 0; z < 16; z++) {
                int gz = z >> 2;
                double fz = (z & 3) * 0.25;
                double[] d00 = grid[gx][gz];
                double[] d01 = grid[gx][gz + 1];
                double[] d10 = grid[gx + 1][gz];
                double[] d11 = grid[gx + 1][gz + 1];
                double below = bilerp(fx, fz, d00[0], d01[0], d10[0], d11[0]);
                for (int cell = 0; cell < yCells; cell++) {
                    double above = bilerp(fx, fz, d00[cell + 1], d01[cell + 1], d10[cell + 1], d11[cell + 1]);
                    for (int step = 0; step < 4; step++) {
                        int y = (cell << 2) + step;
                        if (y < topY && lerp(step * 0.25, below, above) > 0.0) {
                            shape.setSolid(x, y, z);
                        }
                    }
                    below = above;
                }

                int wx = baseX + x;
                int wz = baseZ + z;
                int biome = NetherBiomeProvider.selectBiomeIndex(noise, cfg, wx, wz, climate);
                shape.setBiome(x, z, biome);
                if (columns && biome == NetherBiomeProvider.IDX_BASALT) {
                    double weight = bilerp(fx, fz, basalt[gx][gz], basalt[gx][gz + 1],
                            basalt[gx + 1][gz], basalt[gx + 1][gz + 1]);
                    // Lower towards the edge of the biome, where it blends into the next one
                    double strength = Math.max(0.0, Math.min(1.0, (weight - 0.35) * 2.5));
                    raiseColumn(shape, x, z, basaltColumn(wx, wz), strength * cfg.decoration().basaltColumns());
                }
            }
        }
        return shape;
    }

    private void raiseColumn(Shape shape, int x, int z, double column, double strength) {
        // Most columns are low and a few stand out
        int up = (int) Math.round(Math.pow(column, 1.8) * 7.0 * strength);
        double other = (column * 7919.0) % 1.0;
        int down = (int) Math.round(Math.pow(other, 2.2) * 8.0 * strength);
        int y = 1;
        while (y < topY - 1) {
            if (shape.isSolid(x, y, z)) {
                y++;
                continue;
            }
            int floor = y - 1;
            while (y < topY - 1 && !shape.isSolid(x, y, z)) {
                y++;
            }
            int ceiling = y;
            int newFloor = floor;
            if (strength > 0.3) {
                newFloor = Math.floorDiv(floor + CELL_STEP - 1, CELL_STEP) * CELL_STEP;
            }
            newFloor = Math.min(newFloor + up, ceiling - 1 - CELL_HEADROOM);
            for (int fill = floor + 1; fill <= newFloor; fill++) {
                shape.setSolid(x, fill, z);
            }
            int newCeiling = Math.max(ceiling - down, Math.max(floor, newFloor) + 1 + CELL_HEADROOM);
            for (int fill = newCeiling; fill < ceiling; fill++) {
                shape.setSolid(x, fill, z);
            }
        }
    }

    private double[] densityColumn(int x, int z, int yCells, double[] weights) {
        double thresholdOff = blend(weights, THRESHOLD_OFFSET);
        double vStretch = blend(weights, VERTICAL_STRETCH);
        double shelfMult = blend(weights, SHELF_MULT);
        double detailMult = blend(weights, DETAIL_MULT);
        double vaultOpen = blend(weights, VAULT_OPENING);
        double terrace = blend(weights, TERRACE) * cfg.terraceStrength();
        double shelfNoise = noise.sampleShelf2D(x, z, cfg.shelfScale());
        double lowerShelfY = cfg.lavaLevel() + 5.0 + shelfNoise * 12.0;

        double[] column = new double[yCells + 1];
        for (int iy = 0; iy <= yCells; iy++) {
            column[iy] = density(x, iy << 2, z, thresholdOff, vStretch, shelfMult, detailMult, vaultOpen,
                    terrace, shelfNoise, lowerShelfY);
        }
        return column;
    }

    private double density(
            int x,
            int y,
            int z,
            double thresholdOff,
            double vStretch,
            double shelfMult,
            double detailMult,
            double vaultOpen,
            double terrace,
            double shelfNoise,
            double lowerShelfY) {
        double sampleY = y;
        if (terrace > 0.0) {
            // Squeezes the changes in height into short steps, with flat ground between them
            double offset = shelfNoise * 9.0;
            double steps = (y + offset) / TERRACE_HEIGHT;
            double whole = Math.floor(steps);
            double part = Math.max(0.0, Math.min(1.0, (steps - whole - 0.33) * 3.0));
            sampleY = lerp(terrace, y, (whole + part) * TERRACE_HEIGHT - offset);
        }
        double d = noise.sampleCavern3D(x, sampleY, z, cfg.horizontalScale(), cfg.verticalScale() * vStretch);

        if (cfg.detailStrength() > 0.0 && detailMult > 0.0) {
            d += noise.sampleDetail3D(x, y, z, cfg.detailScale()) * cfg.detailStrength() * detailMult;
        }

        // Walkable shelf modulation above lava level
        if (cfg.shelfBias() != 0.0) {
            double dy = (y - lowerShelfY) / 11.0;
            double lowerBand = Math.exp(-(dy * dy));
            d += cfg.shelfBias() * shelfMult * (lowerBand * (0.45 + 0.55 * shelfNoise) - 0.12);
        }

        // Extra openness halfway up, for tall vaults
        if (vaultOpen > 0.0 && y > cfg.lavaLevel() + 6 && y < cfg.roofBarrierY()) {
            double midY = (cfg.lavaLevel() + cfg.roofBarrierY()) * 0.5;
            double span = (cfg.roofBarrierY() - cfg.lavaLevel()) * 0.45;
            double norm = (y - midY) / Math.max(1.0, span);
            d -= vaultOpen * Math.max(0.0, 1.0 - norm * norm);
        }

        d -= (cfg.densityThreshold() + thresholdOff);

        // Smooth closed floor barrier
        int floorY = cfg.floorBarrierY();
        if (y < floorY) {
            double t = (floorY - y) / (double) floorY;
            d += t * t * cfg.floorBarrierStrength();
        }

        // Smooth closed roof barrier
        int roofY = cfg.roofBarrierY();
        if (y > roofY) {
            double t = (y - roofY) / (double) Math.max(1, topY - roofY);
            d += t * t * cfg.roofBarrierStrength();
        }
        return d;
    }

    private static double blend(double[] weights, double[] values) {
        double sum = 0.0;
        for (int i = 0; i < weights.length; i++) {
            sum += weights[i] * values[i];
        }
        return sum;
    }

    private static double bilerp(double fx, double fz, double d00, double d01, double d10, double d11) {
        return lerp(fx, lerp(fz, d00, d01), lerp(fz, d10, d11));
    }

    private static double lerp(double t, double a, double b) {
        return a + t * (b - a);
    }

    /**
     * The solid blocks and biomes of one chunk.
     */
    public static final class Shape {

        private final int words;
        private final long[] solid;
        private final byte[] biomes = new byte[256];

        private Shape(int topY) {
            this.words = (topY + 63) >> 6;
            this.solid = new long[256 * words];
        }

        public boolean isSolid(int x, int y, int z) {
            return (solid[(x << 4 | z) * words + (y >> 6)] >>> (y & 63) & 1L) != 0L;
        }

        private void setSolid(int x, int y, int z) {
            solid[(x << 4 | z) * words + (y >> 6)] |= 1L << (y & 63);
        }

        public int biome(int x, int z) {
            return biomes[x << 4 | z];
        }

        private void setBiome(int x, int z, int biome) {
            biomes[x << 4 | z] = (byte) biome;
        }
    }
}

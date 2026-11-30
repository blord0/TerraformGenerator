package org.terraform.biome.cavepopulators.noisecluster;

import org.jetbrains.annotations.NotNull;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.utils.noise.FastNoise;

import java.util.Arrays;
import java.util.HashMap;

/**
 * Decides which lush caves are Blueshroom Caves instead.
 * <br><br>
 * Lush caves are the places where the lush threshold noise is above
 * {@link TConfig#BIOME_CAVE_LUSH_THRESHOLD}. Every one of those blobs sits
 * around a peak of that noise, so a blob is identified by walking uphill
 * from any point inside it until the walk reaches the peak. The peak's
 * position, hashed with the world seed, picks whether that blob is a
 * blueshroom cave. Every point of the blob climbs to the same peak, so
 * the whole blob gets the same answer, and the answer only depends on the
 * seed and the position. That makes it safe to ask at carve time as well
 * as at decoration time.
 * <br><br>
 * A blob that has several peaks joined above the threshold is split at the
 * saddle between them, and each part is picked on its own.
 */
public final class BlueshroomSelector {

    /**
     * Lattice spacing of the uphill walk. Peaks of the lush noise are a few
     * dozen blocks apart, so a 4 block lattice still finds the right peak
     * while keeping the walk short.
     */
    private static final int STEP = 4;
    private static final int MAX_CLIMB_STEPS = 48;
    private static final int MEMO_LIMIT = 1 << 15;

    private static final ThreadLocal<Memo> MEMO = ThreadLocal.withInitial(Memo::new);

    private BlueshroomSelector() {}

    public static double getChance() {
        return TConfig.c.BIOME_CAVE_BLUESHROOM_LUSH_REPLACE_CHANCE;
    }

    public static boolean isEnabled() {
        return getChance() > 0;
    }

    /**
     * @return true if this block is inside a lush cave region that was
     * picked to be a blueshroom cave, or inside the cavern carved for one.
     */
    public static boolean isBlueshroom(@NotNull TerraformWorld tw, int x, int y, int z) {
        if (!isEnabled()) {
            return false;
        }
        FastNoise lush = LushNoiseClusterPopulator.getThresholdNoise(tw);
        if (lush.GetNoise(x, y, z) <= TConfig.c.BIOME_CAVE_LUSH_THRESHOLD
            && !isNearCavern(getCavernValue(tw, lush, x, y, z)))
        {
            return false;
        }
        return isPickedRegion(tw, lush, x, y, z);
    }

    // =========================
    // Cavern shape
    // =========================

    /**
     * How far above the lush threshold the cavern value has to be to carve.
     * Slightly below it, so the cavern hollows the whole lush region and a
     * little more, which makes it wider.
     */
    public static final float CAVERN_MARGIN = -0.03f;
    /**
     * Strength of the wall noise added to the cavern value when carving
     */
    public static final float CAVERN_DETAIL = 0.03f;
    /**
     * The cavern is the lush noise core stretched up and down by this many
     * blocks. It makes the cavern taller, and gives it steep walls instead of
     * floors that slope into the ceiling, so even the edges of the cavern
     * stay tall.
     */
    private static final int CAVERN_STRETCH = 5;
    private static final int SAMPLE_SPACING = 4;
    private static final ThreadLocal<ColumnSamples> COLUMN = ThreadLocal.withInitial(ColumnSamples::new);

    public static float getCavernThreshold() {
        return TConfig.c.BIOME_CAVE_LUSH_THRESHOLD + CAVERN_MARGIN;
    }

    /**
     * True if the cavern value is high enough that this block could be
     * part of the cavern, or its floor or ceiling, wherever the wall noise
     * puts the edge
     */
    public static boolean isNearCavern(float cavernValue) {
        return cavernValue > getCavernThreshold() - CAVERN_DETAIL;
    }

    /**
     * The highest lush noise value within {@link #CAVERN_STRETCH} blocks
     * above or below this block. The lush noise is sampled every few blocks
     * down the column and read between samples in straight lines, so this
     * is cheap to ask block by block down a column, and only depends on the
     * position.
     */
    public static float getCavernValue(@NotNull TerraformWorld tw, @NotNull FastNoise lush, int x, int y, int z) {
        ColumnSamples column = COLUMN.get();
        column.moveTo(tw, x, z);
        int low = y - CAVERN_STRETCH;
        int high = y + CAVERN_STRETCH;
        float best = Math.max(column.interpolate(lush, low), column.interpolate(lush, high));
        int sampleY = Math.floorDiv(low, SAMPLE_SPACING) * SAMPLE_SPACING + SAMPLE_SPACING;
        for (; sampleY < high; sampleY += SAMPLE_SPACING) {
            best = Math.max(best, column.get(lush, sampleY));
        }
        return best;
    }

    /**
     * Lush noise samples down one column, filled in as they're needed.
     * Carving and decorating both walk one column at a time, so one column
     * per thread is enough. The samples only depend on the position, so the
     * cache never changes an answer.
     */
    private static final class ColumnSamples {
        private static final int BASE_Y = -1024;
        private TerraformWorld tw;
        private int x;
        private int z;
        private final float[] values = new float[2048 / SAMPLE_SPACING];

        void moveTo(@NotNull TerraformWorld tw, int x, int z) {
            if (this.tw == tw && this.x == x && this.z == z) {
                return;
            }
            this.tw = tw;
            this.x = x;
            this.z = z;
            Arrays.fill(values, Float.NaN);
        }

        /**
         * @param sampleY a multiple of SAMPLE_SPACING
         */
        float get(@NotNull FastNoise lush, int sampleY) {
            int slot = (sampleY - BASE_Y) / SAMPLE_SPACING;
            if (slot < 0 || slot >= values.length) {
                return lush.GetNoise(x, sampleY, z);
            }
            float v = values[slot];
            if (Float.isNaN(v)) {
                v = lush.GetNoise(x, sampleY, z);
                values[slot] = v;
            }
            return v;
        }

        float interpolate(@NotNull FastNoise lush, int y) {
            int below = Math.floorDiv(y, SAMPLE_SPACING) * SAMPLE_SPACING;
            float v = get(lush, below);
            if (below == y) {
                return v;
            }
            float t = (y - below) / (float) SAMPLE_SPACING;
            return v + (get(lush, below + SAMPLE_SPACING) - v) * t;
        }
    }

    // =========================
    // Region picking
    // =========================

    /**
     * Whether the lush noise region around this block was picked. Doesn't
     * check that the block is inside the region itself.
     */
    public static boolean isPickedRegion(@NotNull TerraformWorld tw, @NotNull FastNoise lush, int x, int y, int z) {
        return getPickedPeakY(tw, lush, x, y, z) != NOT_PICKED;
    }

    public static final int NOT_PICKED = Integer.MIN_VALUE;

    /**
     * @return the height of the lush noise peak of the region around this
     * block if the region was picked, or {@link #NOT_PICKED}
     */
    public static int getPickedPeakY(@NotNull TerraformWorld tw, @NotNull FastNoise lush, int x, int y, int z) {
        int sx = Math.floorDiv(x + STEP / 2, STEP) * STEP;
        int sy = Math.floorDiv(y + STEP / 2, STEP) * STEP;
        int sz = Math.floorDiv(z + STEP / 2, STEP) * STEP;
        long key = pack(sx, sy, sz);

        Memo memo = MEMO.get();
        if (memo.tw != tw) {
            memo.tw = tw;
            memo.peaks.clear();
        }
        Long peak = memo.peaks.get(key);
        if (peak == null) {
            if (memo.peaks.size() >= MEMO_LIMIT) {
                memo.peaks.clear();
            }
            peak = climb(lush, sx, sy, sz);
            memo.peaks.put(key, peak);
        }

        if (hashToUnit(tw.getSeed(), peak, 0x2F6B1C3DL) >= getChance()) {
            return NOT_PICKED;
        }
        int peakX = (int) (peak >> 38);
        int peakY = (int) (peak << 26 >> 52);
        int peakZ = (int) (peak << 38 >> 38);
        // Only regions that hold a lush cave. Smaller bumps in the noise
        // that never reach the lush threshold are left alone.
        if (lush.GetNoise(peakX, peakY, peakZ) <= TConfig.c.BIOME_CAVE_LUSH_THRESHOLD) {
            return NOT_PICKED;
        }
        return peakY;
    }

    /**
     * Large caves don't follow the lush noise, so each one is picked from
     * its own centre.
     */
    public static boolean isPickedLargeCave(@NotNull TerraformWorld tw, int x, int z) {
        if (!isEnabled()) {
            return false;
        }
        return hashToUnit(tw.getSeed(), pack(x, 0, z), 0x6C8E9CF5L) < getChance();
    }

    /**
     * Steepest ascent over the lattice, starting from a lattice point.
     * The result only depends on the start point, so it's the same on
     * every thread and in every call order.
     */
    private static long climb(@NotNull FastNoise lush, int x, int y, int z) {
        float current = lush.GetNoise(x, y, z);
        for (int step = 0; step < MAX_CLIMB_STEPS; step++) {
            int bestX = x, bestY = y, bestZ = z;
            float best = current;
            for (int dx = -STEP; dx <= STEP; dx += STEP) {
                for (int dy = -STEP; dy <= STEP; dy += STEP) {
                    for (int dz = -STEP; dz <= STEP; dz += STEP) {
                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }
                        float v = lush.GetNoise(x + dx, y + dy, z + dz);
                        if (v > best) {
                            best = v;
                            bestX = x + dx;
                            bestY = y + dy;
                            bestZ = z + dz;
                        }
                    }
                }
            }
            if (bestX == x && bestY == y && bestZ == z) {
                break;
            }
            x = bestX;
            y = bestY;
            z = bestZ;
            current = best;
        }
        return pack(x, y, z);
    }

    private static long pack(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (y & 0xFFF) << 26) | (z & 0x3FFFFFF);
    }

    /**
     * @return a number in [0, 1) that only depends on the arguments
     */
    private static double hashToUnit(long seed, long value, long salt) {
        long h = seed ^ salt;
        h ^= value * 0x9E3779B97F4A7C15L;
        h ^= h >>> 30;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }

    private static final class Memo {
        private final HashMap<Long, Long> peaks = new HashMap<>();
        private TerraformWorld tw;
    }
}

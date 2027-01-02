package org.terraform.coregen;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeClimate;
import org.terraform.biome.BiomeType;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.TWCoordPair;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

import java.util.Arrays;
import java.util.Random;

/**
 * The course of the Yellow River, a single wide line that has nothing to do with
 * the normal rivers. The world is split into large cells, and a cell holds at
 * most one river that stays inside of it, so two of them can never meet.
 */
public final class YellowRiver {
    /**
     * How far from the water's edge the river still shapes the land
     */
    public static final int REACH = 160;
    /**
     * Blocks from the centre line to the water's edge, give or take a few
     */
    public static final double HALF_WIDTH = 30;

    private static final int CELL = 4096;
    private static final int STEP = 16;
    private static final int TAPER = 400;
    private static final int MIN_LENGTH = 1600;
    private static final int MAX_LENGTH = 3200;
    // Courses tried per cell, the one with the most land is used
    private static final int ATTEMPTS = 48;
    private static final int MAX_POINTS = MAX_LENGTH / STEP + 1;
    private static final int LAND_CHECK_EVERY = 4;

    private static final Course NONE = new Course(0, 0, new double[0], new double[0], new double[0]);
    private static final ConcurrentLRUCache<TWCoordPair, Course> COURSES =
            new ConcurrentLRUCache<>("YELLOW_RIVER_COURSES", 64, YellowRiver::findCourse);

    /**
     * A line of points, always moving forward along one direction, so it can't
     * cross or run back into itself.
     *
     * @param along how far each point is in that direction, always increasing
     * @param px across that direction
     * @param halfWidth of the water at each point
     */
    private record Course(double dirX, double dirZ, double[] along, double[] px, double[] halfWidth) {
        private double distanceToEdge(double x, double z) {
            if (along.length == 0) {
                return Double.POSITIVE_INFINITY;
            }
            double a = x * dirX + z * dirZ;
            double b = z * dirX - x * dirZ;
            double range = REACH + HALF_WIDTH * 2;
            int i = Arrays.binarySearch(along, a - range);
            i = Math.max(0, (i < 0 ? -i - 1 : i) - 1);
            double best = Double.POSITIVE_INFINITY;
            for (; i < along.length - 1 && along[i] <= a + range; i++) {
                double da = along[i + 1] - along[i];
                double db = px[i + 1] - px[i];
                double t = ((a - along[i]) * da + (b - px[i]) * db) / (da * da + db * db);
                t = Math.max(0, Math.min(1, t));
                double distance = Math.hypot(a - along[i] - t * da, b - px[i] - t * db);
                best = Math.min(best, distance - halfWidth[i] - t * (halfWidth[i + 1] - halfWidth[i]));
            }
            return best <= REACH ? best : Double.POSITIVE_INFINITY;
        }
    }

    private YellowRiver() {}

    /**
     * @return blocks to the water's edge, negative inside the channel.
     * Infinite if no Yellow River is within REACH
     */
    public static double getDistanceToEdge(@NotNull TerraformWorld tw, int x, int z) {
        if (!(TConfig.c.BIOME_CHINA_YELLOWRIVER_CHANCE > 0)
            || !TConfig.c.HEIGHT_MAP_RIVERS_ENABLED
            || !BiomeBank.hasChinaBiomes(tw)
            || BiomeBank.isHeavenWorld(tw))
        {
            return Double.POSITIVE_INFINITY;
        }
        return COURSES.get(new TWCoordPair(tw, Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)))
                      .distanceToEdge(x, z);
    }

    /**
     * Carves the channel, and slopes the land beside it down to the water
     *
     * @param height of the land without the river
     */
    static double carve(@NotNull TerraformWorld tw, int x, int z, double height) {
        double distance = getDistanceToEdge(tw, x, z);
        if (distance == Double.POSITIVE_INFINITY) {
            return height;
        }
        if (distance <= 0) {
            double t = Math.min(1, -distance / HALF_WIDTH);
            return Math.min(height, TerraformGenerator.seaLevel - 10 * t * (2 - t));
        }
        double rise = 0.15 * distance + 0.006 * distance * distance;
        // Rounds off the edge where the slope meets the land, but never so much
        // that the land goes under water
        double round = Math.min(6, rise);
        double above = height - TerraformGenerator.seaLevel;
        double blend = Math.max(0, round - Math.abs(above - rise)) / round;
        return TerraformGenerator.seaLevel + Math.min(above, rise) - blend * blend * round / 4;
    }

    private static @NotNull Course findCourse(@NotNull TWCoordPair cell) {
        TerraformWorld tw = cell.tw();
        // Seeds of cells next to each other are close, and so would be their first
        // numbers, so they are spread out first
        Random random = new Random(tw.getHashedRand(cell.x(), 7919, cell.z()).nextLong() * 0x9E3779B97F4A7C15L);
        // The chance counts rivers per 1000x1000 blocks
        double cellArea = CELL / 1000.0 * CELL / 1000.0;
        if (random.nextDouble() >= TConfig.c.BIOME_CHINA_YELLOWRIVER_CHANCE * cellArea) {
            return NONE;
        }

        Course best = NONE;
        double bestScore = 0;
        for (int i = 0; i < ATTEMPTS; i++) {
            double[][] line = createLine(cell, random);
            boolean[] wet = new boolean[MAX_POINTS];
            boolean[] land = new boolean[MAX_POINTS];
            for (int p = 0; p < MAX_POINTS; p += LAND_CHECK_EVERY) {
                checkLand(tw, line, p, land, wet);
            }
            // Use the longest part that stays on land
            int start = 0;
            for (int p = 0; p < MAX_POINTS; p += LAND_CHECK_EVERY) {
                if (!land[p]) {
                    start = p + LAND_CHECK_EVERY;
                    continue;
                }
                int length = (p - start) * STEP;
                if (length < MIN_LENGTH) {
                    continue;
                }
                double score = length;
                for (int q = start; q <= p; q += LAND_CHECK_EVERY) {
                    score -= wet[q] ? LAND_CHECK_EVERY * STEP : 0;
                }
                if (score > bestScore) {
                    bestScore = score;
                    best = createCourse(line, start, p + 1, random.nextDouble() * Math.PI * 2);
                }
            }
        }
        return best;
    }

    // x and z of each point, then the direction it runs in
    private static double[][] createLine(@NotNull TWCoordPair cell, @NotNull Random random) {
        double direction = random.nextDouble() * Math.PI * 2;
        double wave = 800 + random.nextInt(500);
        double smallWave = 380 + random.nextInt(150);
        double longWave = 1900 + random.nextInt(900);
        double phase = random.nextDouble() * Math.PI * 2;
        double longPhase = random.nextDouble() * Math.PI * 2;
        double smallPhase = random.nextDouble() * Math.PI * 2;
        double[] x = new double[MAX_POINTS];
        double[] z = new double[MAX_POINTS];
        double minX = 0, maxX = 0, minZ = 0, maxZ = 0;
        for (int i = 1; i < MAX_POINTS; i++) {
            double s = i * STEP;
            // Never turns more than 78 degrees away from the direction
            double angle = direction
                           + 0.3 * Math.sin(s / longWave * Math.PI * 2 + longPhase)
                           + 0.7 * Math.sin(s / wave * Math.PI * 2 + phase)
                           + 0.36 * Math.sin(s / smallWave * Math.PI * 2 + smallPhase);
            x[i] = x[i - 1] + STEP * Math.cos(angle);
            z[i] = z[i - 1] + STEP * Math.sin(angle);
            minX = Math.min(minX, x[i]);
            maxX = Math.max(maxX, x[i]);
            minZ = Math.min(minZ, z[i]);
            maxZ = Math.max(maxZ, z[i]);
        }
        // Somewhere in the cell, with room for the banks
        double margin = REACH + HALF_WIDTH * 2;
        double moveX = cell.x() * (double) CELL + margin - minX
                       + random.nextDouble() * (CELL - 2 * margin - (maxX - minX));
        double moveZ = cell.z() * (double) CELL + margin - minZ
                       + random.nextDouble() * (CELL - 2 * margin - (maxZ - minZ));
        for (int i = 0; i < MAX_POINTS; i++) {
            x[i] += moveX;
            z[i] += moveZ;
        }
        return new double[][] {x, z, {Math.cos(direction), Math.sin(direction)}};
    }

    // Looks at the centre line and both banks. Oceans, swamps and frozen land
    // would break up the yellow water, and mountains would need a canyon
    private static void checkLand(@NotNull TerraformWorld tw,
                                  double[][] line,
                                  int p,
                                  boolean[] land,
                                  boolean[] wet)
    {
        int next = Math.min(p + 1, MAX_POINTS - 1);
        int previous = Math.max(p - 1, 0);
        double length = Math.hypot(line[0][next] - line[0][previous], line[1][next] - line[1][previous]);
        double sideX = -(line[1][next] - line[1][previous]) / length;
        double sideZ = (line[0][next] - line[0][previous]) / length;
        land[p] = true;
        for (int side = -60; side <= 60; side += 60) {
            int x = (int) Math.round(line[0][p] + sideX * side);
            int z = (int) Math.round(line[1][p] + sideZ * side);
            BiomeBank biome = BiomeBank.calculateHeightIndependentBiome(tw, x, z);
            double spawnDistance = Math.hypot(x, z) - REACH - HALF_WIDTH * 2;
            if (biome.getType() != BiomeType.FLAT
                || biome.getClimate() == BiomeClimate.SNOWY
                || biome == BiomeBank.SWAMP
                || biome == BiomeBank.MANGROVE
                || spawnDistance <= 0 && HeightMap.spawnFlatRadiusSquared > 0
                || spawnDistance * spawnDistance < HeightMap.spawnFlatRadiusSquared)
            {
                land[p] = false;
                return;
            }
            // Other water beside it would make it look wider
            wet[p] |= side != 0
                      && HeightMap.CORE.getHeight(tw, x, z) - HeightMap.getNormalRiverDepth(tw, x, z)
                         < TerraformGenerator.seaLevel;
        }
    }

    private static @NotNull Course createCourse(double[][] line, int from, int to, double phase) {
        int count = to - from;
        double dirX = line[2][0];
        double dirZ = line[2][1];
        double[] along = new double[count];
        double[] px = new double[count];
        double[] halfWidth = new double[count];
        for (int i = 0; i < count; i++) {
            double x = line[0][from + i];
            double z = line[1][from + i];
            along[i] = x * dirX + z * dirZ;
            px[i] = z * dirX - x * dirZ;
            double s = i * STEP;
            double t = Math.min(1, Math.min(s, (count - 1) * STEP - s) / TAPER);
            halfWidth[i] = t * t * (3 - 2 * t) * (HALF_WIDTH
                                                  + 3 * Math.sin(s / 70 + phase)
                                                  + 1.5 * Math.sin(s / 31 + phase * 2));
        }
        return new Course(dirX, dirZ, along, px, halfWidth);
    }
}

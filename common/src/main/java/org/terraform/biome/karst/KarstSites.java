package org.terraform.biome.karst;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.TWCoordPair;
import org.terraform.data.TerraformWorld;
import org.terraform.structure.chinacity.ChinaCity;
import org.terraform.structure.japancity.JapanCity;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

import java.util.Random;

/**
 * Where the peaks and bridges of the Karst Bamboo Valley go. All of
 * it comes from the seed and the height map, so every chunk agrees on it in
 * any generation order.
 */
public final class KarstSites {
    static final int PILLAR_CELL = 18;
    static final int BRIDGE_CELL = 48;
    private static final int MAX_BRIDGE_HALF = 15;

    /**
     * Every cell has a position, as the paths run between them, but not every
     * cell has a peak standing on it
     */
    record Pillar(boolean exists, double x, double z, double radius, int height) {
    }

    /**
     * @param x middle of the bridge
     * @param before blocks from the middle to the bank on the negative side
     * @param after blocks from the middle to the bank on the positive side
     */
    record Bridge(boolean exists, int x, int z, boolean alongX, int before, int after, int startY, int endY) {
    }

    private static final ConcurrentLRUCache<TWCoordPair, Pillar> PILLARS =
            new ConcurrentLRUCache<>("KARST_PILLARS", 2048, KarstSites::findPillar);
    private static final ConcurrentLRUCache<TWCoordPair, Bridge> BRIDGES =
            new ConcurrentLRUCache<>("KARST_BRIDGES", 256, KarstSites::findBridge);

    private KarstSites() {
    }

    static @NotNull Pillar pillar(TerraformWorld tw, int cellX, int cellZ) {
        return PILLARS.get(new TWCoordPair(tw, cellX, cellZ));
    }

    static @NotNull Bridge bridge(TerraformWorld tw, int cellX, int cellZ) {
        return BRIDGES.get(new TWCoordPair(tw, cellX, cellZ));
    }

    private static int height(TerraformWorld tw, int x, int z) {
        return (int) HeightMap.getPreciseHeight(tw, x, z);
    }

    private static @NotNull BiomeBank biome(TerraformWorld tw, int x, int z) {
        return BiomeBank.calculateBiome(tw, x, height(tw, x, z), z);
    }

    // The column and eight points around it are all valley floor
    private static boolean isValley(TerraformWorld tw, int x, int z, int radius) {
        // Neither peaks nor bridges crowd up to a city
        if (ChinaCity.siteNear(tw, x, z, radius + 24) != null
            || org.terraform.structure.japancity.JapanCity.siteNear(tw, x, z, radius + 24) != null) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (biome(tw, x + dx * radius, z + dz * radius) != BiomeBank.KARST_BAMBOO_VALLEY) {
                    return false;
                }
            }
        }
        return true;
    }

    private static Pillar findPillar(@NotNull TWCoordPair cell) {
        TerraformWorld tw = cell.tw();
        Random random = tw.getHashedRand(cell.x(), 7193, cell.z());
        double x = cell.x() * PILLAR_CELL + 3 + random.nextInt(PILLAR_CELL - 5);
        double z = cell.z() * PILLAR_CELL + 3 + random.nextInt(PILLAR_CELL - 5);
        // Broad enough to crowd the paths on every side
        double radius = 6 + random.nextDouble() * 4;
        int height = 16 + (int) (radius * 2) + random.nextInt(22);
        // A few are left out, for clearings
        boolean exists = random.nextInt(100) < 90;
        // Kept back from rivers and other biomes, so that none gets sliced off
        if (exists && !isValley(tw, (int) x, (int) z, (int) radius + 5)) {
            // A smaller one may still fit
            radius = 4;
            exists = isValley(tw, (int) x, (int) z, 8);
        }
        return new Pillar(exists, x, z, radius, height);
    }

    private static Bridge findBridge(@NotNull TWCoordPair cell) {
        TerraformWorld tw = cell.tw();
        Random random = tw.getHashedRand(cell.x(), 9871, cell.z());
        int sea = TerraformGenerator.seaLevel;
        int attempts = random.nextInt(100) < 75 ? 60 : 0;
        for (int attempt = 0; attempt < attempts; attempt++) {
            int x = cell.x() * BRIDGE_CELL + random.nextInt(BRIDGE_CELL);
            int z = cell.z() * BRIDGE_CELL + random.nextInt(BRIDGE_CELL);
            if (height(tw, x, z) >= sea || biome(tw, x, z) != BiomeBank.KARST_BAMBOO_RIVER) {
                continue;
            }
            if (ChinaCity.siteNear(tw, x, z, MAX_BRIDGE_HALF + 24) != null
                || JapanCity.siteNear(tw, x, z, MAX_BRIDGE_HALF + 24) != null)
            {
                continue;
            }
            Bridge best = null;
            for (int axis = 0; axis < 2; axis++) {
                int ax = axis == 0 ? 1 : 0;
                int az = 1 - ax;
                int low = bankDistance(tw, x, z, -ax, -az);
                int high = bankDistance(tw, x, z, ax, az);
                if (low < 0 || high < 0 || low + high < 7 || low + high > MAX_BRIDGE_HALF * 2) {
                    continue;
                }
                if (best != null && best.before() + best.after() <= low + high) {
                    continue;
                }
                int middle = (high - low) / 2;
                int startY = height(tw, x - ax * low, z - az * low);
                int endY = height(tw, x + ax * high, z + az * high);
                if (startY > sea + 6 || endY > sea + 6) {
                    continue;
                }
                best = new Bridge(true, x + ax * middle, z + az * middle, axis == 0,
                        low + middle, high - middle, startY, endY);
            }
            if (best != null) {
                return best;
            }
        }
        return new Bridge(false, 0, 0, false, 0, 0, 0, 0);
    }

    // Steps to dry land in a direction, or -1 if it is too far
    private static int bankDistance(TerraformWorld tw, int x, int z, int dx, int dz) {
        for (int d = 1; d <= MAX_BRIDGE_HALF * 2 - 2; d++) {
            if (height(tw, x + dx * d, z + dz * d) >= TerraformGenerator.seaLevel) {
                return d;
            }
        }
        return -1;
    }
}

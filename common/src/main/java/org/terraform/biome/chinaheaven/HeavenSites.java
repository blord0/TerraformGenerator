package org.terraform.biome.chinaheaven;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.HeightMap;
import org.terraform.data.TWCoordPair;
import org.terraform.data.TerraformWorld;
import org.terraform.structure.chinacity.ChinaCity;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

import java.util.Random;

/**
 * The peaks and the bridges between them. All of it comes from the seed and the
 * height map, so every chunk agrees on it in any generation order.
 */
final class HeavenSites {
    static final int CELL = 72;
    static final int SKIRT = 38;

    /**
     * @param radius of the level summit
     * @param top y of the summit's surface block
     */
    record Peak(boolean exists, int x, int z, int radius, int top) {
    }

    /**
     * A bridge from the rim of one peak to the rim of another
     */
    record Link(Peak a, Peak b) {
        double length() {
            return Math.hypot(b.x() - a.x(), b.z() - a.z());
        }

        // How far along the line the column is, in blocks from a
        double along(int x, int z) {
            return ((x - a.x()) * (double) (b.x() - a.x()) + (z - a.z()) * (double) (b.z() - a.z())) / length();
        }

        double off(int x, int z) {
            return Math.abs((x - a.x()) * (double) (b.z() - a.z()) - (z - a.z()) * (double) (b.x() - a.x()))
                   / length();
        }

        // True between the two rims
        boolean spans(double along) {
            return along >= a.radius() - 1.5 && along <= length() - b.radius() + 1.5;
        }

        // Height of the walking surface, in half blocks
        double surface(double along) {
            double t = (along - a.radius()) / (length() - a.radius() - b.radius());
            t = Math.max(0, Math.min(1, t));
            return Math.round((a.top() + 1 + (b.top() - a.top()) * t) * 2) / 2.0;
        }
    }

    private static final ConcurrentLRUCache<TWCoordPair, Peak> PEAKS =
            new ConcurrentLRUCache<>("HEAVEN_PEAKS", 512, HeavenSites::findPeak);
    private static final ConcurrentLRUCache<TWCoordPair, Boolean> ISLANDS =
            new ConcurrentLRUCache<>("HEAVEN_ISLANDS", 512, HeavenSites::findIsland);

    private HeavenSites() {
    }

    static @NotNull Peak peak(TerraformWorld tw, int cellX, int cellZ) {
        return PEAKS.get(new TWCoordPair(tw, cellX, cellZ));
    }

    /**
     * @return the bridge from this cell towards the next one east or south, if any
     */
    static @Nullable Link link(TerraformWorld tw, int cellX, int cellZ, boolean east) {
        Peak a = peak(tw, cellX, cellZ);
        Peak b = peak(tw, cellX + (east ? 1 : 0), cellZ + (east ? 0 : 1));
        if (!a.exists() || !b.exists()) {
            return null;
        }
        Link link = new Link(a, b);
        double gap = link.length() - a.radius() - b.radius();
        // Never steeper than half a block a step, so it can simply be walked
        return gap >= 2 && Math.abs(a.top() - b.top()) <= gap * 0.45 ? link : null;
    }

    private static @NotNull Peak findPeak(@NotNull TWCoordPair cell) {
        TerraformWorld tw = cell.tw();
        Random random = tw.getHashedRand(cell.x(), 31847, cell.z());
        int x = cell.x() * CELL + 24 + random.nextInt(25);
        int z = cell.z() * CELL + 24 + random.nextInt(25);
        int radius = 19 + random.nextInt(3);
        int top = 146 + random.nextInt(22);
        // The foot may be cut by a river or a border, the summit and terrace never are
        int reach = radius + 12;
        // Whole or not at all, so nothing is sliced off at a border or a river
        boolean exists = random.nextInt(100) < 90 && ChinaCity.siteNear(tw, x, z, radius + SKIRT + 24) == null
                         && org.terraform.structure.japancity.JapanCity.siteNear(tw, x, z, radius + SKIRT + 24) == null;
        // Several rings, so no river or other biome bites into the top
        for (int i = 0; exists && i < 25; i++) {
                int out = (int) (reach * (i == 0 ? 0 : i <= 8 ? 0.4 : i <= 16 ? 0.7 : 1));
                int px = x + (int) Math.round(Math.cos(i * Math.PI / 4) * out);
                int pz = z + (int) Math.round(Math.sin(i * Math.PI / 4) * out);
                int height = (int) HeightMap.getPreciseHeight(tw, px, pz);
                exists = height < top - 40
                         && BiomeBank.calculateBiome(tw, px, height, pz) == BiomeBank.CHINA_HEAVEN;
        }
        return new Peak(exists, x, z, radius, top);
    }

    static boolean islandExists(TerraformWorld tw, int cx, int cz) {
        return Boolean.TRUE.equals(ISLANDS.get(new TWCoordPair(tw, cx, cz)));
    }

    private static @NotNull Boolean findIsland(@NotNull TWCoordPair cell) {
        TerraformWorld tw = cell.tw();
        if (!peak(tw, cell.x(), cell.z()).exists()) {
            return Boolean.FALSE;
        }
        int ix = HeavenTerrain.islandX(cell.x());
        int iz = HeavenTerrain.islandZ(cell.z());
        int r = HeavenTerrain.ISLAND + 1;
        return isHeavenColumn(tw, ix, iz)
               && isHeavenColumn(tw, ix + r, iz)
               && isHeavenColumn(tw, ix - r, iz)
               && isHeavenColumn(tw, ix, iz + r)
               && isHeavenColumn(tw, ix, iz - r);
    }

    private static boolean isHeavenColumn(TerraformWorld tw, int x, int z) {
        int height = (int) HeightMap.getPreciseHeight(tw, x, z);
        return BiomeBank.calculateBiome(tw, x, height, z) == BiomeBank.CHINA_HEAVEN;
    }
}

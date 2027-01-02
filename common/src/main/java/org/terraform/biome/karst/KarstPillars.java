package org.terraform.biome.karst;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.chunkdata.ITfgChunkData;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.noise.FastNoise;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The crowded stone peaks and the paths winding between them, built one column
 * at a time.
 * <br>
 * Each cell of a jittered grid owns the ground closer to its position than to
 * any other, and its peak never leaves it. The borders between cells are left
 * open, and as they all join up, so do the paths.
 */
final class KarstPillars {
    static final double PATH_HALF_WIDTH = 2;
    // How far the paths are bent, in blocks. Much more would pinch them shut.
    private static final float WINDING = 4;

    private static final Map<Long, FastNoise> WINDING_NOISE = new ConcurrentHashMap<>();
    private static final Map<Long, FastNoise> ROUGH_NOISE = new ConcurrentHashMap<>();

    interface Sites {
        KarstSites.Pillar at(int cellX, int cellZ);
    }

    /**
     * @param pillar the owner of the column
     * @param dist distance to the middle of the owner
     * @param edge distance to the middle of the nearest path
     */
    record Spot(KarstSites.Pillar pillar, double dist, double edge) {
    }

    private KarstPillars() {
    }

    static void build(@NotNull ChunkCache cache,
                      @NotNull TerraformWorld tw,
                      @NotNull ITfgChunkData chunk,
                      int x,
                      int z,
                      int rawX,
                      int rawZ)
    {
        Spot spot = spot(tw, rawX, rawZ);
        KarstSites.Pillar pillar = spot.pillar();
        // The widest the foot and the roughness can make it
        if (!pillar.exists() || spot.edge() < PATH_HALF_WIDTH || spot.dist() > pillar.radius() + 5.5) {
            return;
        }

        FastNoise rough = ROUGH_NOISE.computeIfAbsent(tw.getSeed(), seed -> {
            FastNoise n = new FastNoise((int) (long) seed + 5087);
            n.SetNoiseType(FastNoise.NoiseType.SimplexFractal);
            n.SetFractalOctaves(3);
            n.SetFrequency(0.09f);
            return n;
        });
        column(cache, tw, chunk, x, z, rawX, rawZ, cache.getTransformedHeight(x, z), spot, rough);
    }

    /**
     * @return distance from the column to the middle of the nearest path
     */
    static double pathDistance(@NotNull TerraformWorld tw, int rawX, int rawZ) {
        return spot(tw, rawX, rawZ).edge();
    }

    private static Spot spot(TerraformWorld tw, int rawX, int rawZ) {
        FastNoise winding = WINDING_NOISE.computeIfAbsent(tw.getSeed(), seed -> windingNoise((long) seed));
        return locate((cellX, cellZ) -> KarstSites.pillar(tw, cellX, cellZ), winding, rawX, rawZ);
    }

    static FastNoise windingNoise(long seed) {
        FastNoise n = new FastNoise((int) seed + 6143);
        n.SetNoiseType(FastNoise.NoiseType.Simplex);
        n.SetFrequency(0.03f);
        return n;
    }

    static @NotNull Spot locate(@NotNull Sites sites, @NotNull FastNoise winding, int rawX, int rawZ) {
        double px = rawX + winding.GetNoise(rawX, rawZ) * WINDING;
        double pz = rawZ + winding.GetNoise(rawX + 911, rawZ - 577) * WINDING;

        int cellX = Math.floorDiv((int) Math.floor(px), KarstSites.PILLAR_CELL);
        int cellZ = Math.floorDiv((int) Math.floor(pz), KarstSites.PILLAR_CELL);
        KarstSites.Pillar owner = null;
        double best = Double.MAX_VALUE;
        int ownerX = cellX;
        int ownerZ = cellZ;
        for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
            for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
                KarstSites.Pillar pillar = sites.at(cx, cz);
                double sqr = square(px - pillar.x()) + square(pz - pillar.z());
                if (sqr < best) {
                    best = sqr;
                    owner = pillar;
                    ownerX = cx;
                    ownerZ = cz;
                }
            }
        }

        double edge = Double.MAX_VALUE;
        for (int cx = ownerX - 1; cx <= ownerX + 1; cx++) {
            for (int cz = ownerZ - 1; cz <= ownerZ + 1; cz++) {
                if (cx == ownerX && cz == ownerZ) {
                    continue;
                }
                KarstSites.Pillar other = sites.at(cx, cz);
                double sqr = square(px - other.x()) + square(pz - other.z());
                double apart = Math.hypot(other.x() - owner.x(), other.z() - owner.z());
                edge = Math.min(edge, (sqr - best) / (2 * apart));
            }
        }
        return new Spot(owner, Math.sqrt(best), edge);
    }

    private static double square(double d) {
        return d * d;
    }

    private static void column(ChunkCache cache,
                               TerraformWorld tw,
                               ITfgChunkData chunk,
                               int x,
                               int z,
                               int rawX,
                               int rawZ,
                               int ground,
                               Spot spot,
                               FastNoise rough)
    {
        // Measured from the pillar's own base, so the top is level
        int top = Math.min(spot.pillar().height(), tw.maxY - ground - 16);
        boolean below = false;
        for (int y = 1; y <= top + 1; y++) {
            boolean solid = y <= top && isSolid(rawX, ground + y, rawZ, y, top, spot, rough);
            if (solid) {
                chunk.setBlock(x, ground + y, z, rock(rawX, ground + y, rawZ, rough));
                if (ground + y > cache.getTransformedHeight(x, z)) {
                    cache.writeTransformedHeight(x, z, (short) (ground + y));
                }
            }
            else if (below) {
                // Every ledge and summit grows over
                chunk.setBlock(x, ground + y - 1, z, Material.GRASS_BLOCK);
            }
            below = solid;
        }
    }

    static boolean isSolid(int rawX, int worldY, int rawZ, int y, int top, @NotNull Spot spot, @NotNull FastNoise rough) {
        double t = (double) y / top;
        // Slightly waisted, wider at the foot and rounded at the summit
        double radius = spot.pillar().radius() * (1 - 0.3 * Math.sin(Math.PI * Math.min(1, t * 1.1)) * 0.6);
        radius += Math.max(0, 5 - y) * 0.45;
        if (t > 0.85) {
            radius *= 1 - (t - 0.85) * 2.2;
        }
        // The gorges open out towards the top
        double wall = PATH_HALF_WIDTH + 2 * t * t;
        // Deep inside or well outside, the roughness can't change the answer
        if (spot.edge() < wall || spot.dist() > radius + 3) {
            return false;
        }
        if (spot.edge() >= wall + 1.5 && spot.dist() <= radius - 3) {
            return true;
        }
        // Squashed vertically for the layered, weathered faces
        double noise = rough.GetNoise(rawX, worldY * 2.2f, rawZ);
        return spot.edge() >= wall + Math.max(0, noise) * 1.5 && spot.dist() <= radius + noise * 3;
    }

    private static Material rock(int rawX, int y, int rawZ, FastNoise rough) {
        double moss = rough.GetNoise(rawX * 1.7f + 300, y * 0.7f, rawZ * 1.7f);
        if (moss > 0.34) {
            return Material.MOSS_BLOCK;
        }
        if (moss > 0.26) {
            return Material.MOSSY_COBBLESTONE;
        }
        double band = rough.GetNoise(rawX * 0.2f, y * 2.5f, rawZ * 0.2f);
        if (band > 0.2) {
            return Material.ANDESITE;
        }
        if (band < -0.3) {
            return Material.TUFF;
        }
        return Material.STONE;
    }
}

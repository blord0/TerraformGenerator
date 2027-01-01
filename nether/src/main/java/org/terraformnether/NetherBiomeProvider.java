package org.terraformnether;

import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Domain-warped 2D biome layout distributing all five vanilla Nether biomes.
 */
public final class NetherBiomeProvider extends BiomeProvider {

    public static final int IDX_WASTES = 0;
    public static final int IDX_CRIMSON = 1;
    public static final int IDX_WARPED = 2;
    public static final int IDX_SOUL_SAND = 3;
    public static final int IDX_BASALT = 4;
    /** Parts of both forests where they have grown into one. The terrain stays that of the forest around it. */
    public static final int IDX_MIXED = 5;

    private static final Biome[] BIOME_BY_INDEX = {
            Biome.NETHER_WASTES,
            Biome.CRIMSON_FOREST,
            Biome.WARPED_FOREST,
            Biome.SOUL_SAND_VALLEY,
            Biome.BASALT_DELTAS,
            // Its purple fog is halfway between both forests
            Biome.WARPED_FOREST
    };

    /** What each biome is called in commands. */
    static final List<String> NAMES = List.of("nether_wastes", "crimson_forest", "warped_forest",
            "soul_sand_valley", "basalt_deltas", "mixed_forest");

    private static final List<Biome> NETHER_BIOMES = List.of(BIOME_BY_INDEX).subList(0, 5);

    // Prototype centers in (temperature, moisture) climate space.
    // Wastes occupies the center; the other four occupy symmetric cardinal sectors.
    private static final double RING_RADIUS = 0.36;
    private static final double[] CENTER_T = {0.0, RING_RADIUS, -RING_RADIUS, 0.0, 0.0};
    private static final double[] CENTER_M = {0.0, 0.0, 0.0, -RING_RADIUS, RING_RADIUS};
    private static final double BLEND_SHARPNESS = 12.0;
    /** How far the weights move the borders between biomes. */
    private static final double WEIGHT_STRENGTH = 0.3;
    /** Just under 1. At 1, a biome with a very low weight would be gone. */
    private static final double LEAST_SHARE = 0.99;

    /** How much of the noise the edge of a mixed forest takes up, around 20 blocks. */
    private static final double MIXED_FOREST_EDGE = 0.12;

    /** How far apart the places are that a search looks at. */
    private static final int SEARCH_STEP = 16;

    private final TerraformNetherPlugin plugin;

    public NetherBiomeProvider(TerraformNetherPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull Biome getBiome(@NotNull WorldInfo worldInfo, int x, int y, int z) {
        NetherConfig cfg = plugin.getNetherConfig();
        NetherNoise.SeedNoise noise = plugin.getNetherNoise().forSeed(worldInfo.getSeed());
        return selectBiome(noise, cfg, x, z);
    }

    @Override
    public @NotNull List<Biome> getBiomes(@NotNull WorldInfo worldInfo) {
        return NETHER_BIOMES;
    }

    public static Biome selectBiome(NetherNoise.SeedNoise noise, NetherConfig cfg, int x, int z) {
        return BIOME_BY_INDEX[selectBiomeIndex(noise, cfg, x, z, new double[2])];
    }

    public static int selectBiomeIndex(NetherNoise.SeedNoise noise, NetherConfig cfg, int x, int z, double[] climateScratch) {
        noise.sampleBiomeClimate(x, z, cfg, climateScratch);
        int biome = selectBiomeIndex(climateScratch[0], climateScratch[1], cfg);
        if ((biome == IDX_CRIMSON || biome == IDX_WARPED)
                && noise.sampleMixedForest(x, z, cfg) > cfg.mixedForestLevel()) {
            return IDX_MIXED;
        }
        return biome;
    }

    /**
     * Looks for a biome in growing squares around a place. It only needs the seed, so it works for
     * chunks that don't exist yet.
     *
     * @return x and z of the nearest place that's a bit inside the biome, or null if there's none in reach
     */
    static int @Nullable [] findNearest(NetherNoise.SeedNoise noise, NetherConfig cfg, int biome,
                                        int x, int z, int reach) {
        double[] climate = new double[2];
        int[] nearest = null;
        double best = Double.POSITIVE_INFINITY;
        // The corners of a square are further away than its sides, so a later one can still be closer
        for (int ring = 0; ring <= reach && ring < best; ring += SEARCH_STEP) {
            for (int along = -ring; along <= ring; along += SEARCH_STEP) {
                for (int[] at : new int[][] {{along, -ring}, {along, ring}, {-ring, along}, {ring, along}}) {
                    double distance = Math.hypot(at[0], at[1]);
                    if (distance < best && isInside(noise, cfg, biome, x + at[0], z + at[1], climate)) {
                        best = distance;
                        nearest = new int[] {x + at[0], z + at[1]};
                    }
                }
            }
        }
        return nearest;
    }

    private static boolean isInside(NetherNoise.SeedNoise noise, NetherConfig cfg, int biome, int x, int z,
                                    double[] climate) {
        return selectBiomeIndex(noise, cfg, x, z, climate) == biome
                && selectBiomeIndex(noise, cfg, x + SEARCH_STEP, z, climate) == biome
                && selectBiomeIndex(noise, cfg, x - SEARCH_STEP, z, climate) == biome
                && selectBiomeIndex(noise, cfg, x, z + SEARCH_STEP, climate) == biome
                && selectBiomeIndex(noise, cfg, x, z - SEARCH_STEP, climate) == biome;
    }

    /**
     * How close the edge of a mixed forest is, and to what.
     *
     * @return from 0 in the middle to 1 next to a crimson forest or -1 next to a warped one
     */
    static double mixedForestEdge(NetherNoise.SeedNoise noise, NetherConfig cfg, int x, int z) {
        double inside = (noise.sampleMixedForest(x, z, cfg) - cfg.mixedForestLevel()) / MIXED_FOREST_EDGE;
        if (inside >= 1.0) {
            return 0.0;
        }
        double[] climate = new double[2];
        noise.sampleBiomeClimate(x, z, cfg, climate);
        double edge = 1.0 - Math.max(0.0, inside);
        return selectBiomeIndex(climate[0], climate[1], cfg) == IDX_CRIMSON ? edge : -edge;
    }

    private static int selectBiomeIndex(double t, double m, NetherConfig cfg) {
        double bestScore = Double.POSITIVE_INFINITY;
        int bestIdx = IDX_WASTES;
        for (int i = 0; i < 5; i++) {
            double score = score(t, m, cfg, i);
            if (score < bestScore) {
                bestScore = score;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    /**
     * Computes smooth normalized biome blend weights into outWeights[0..4] for terrain shaping.
     */
    public static void computeBlendWeights(
            NetherNoise.SeedNoise noise,
            NetherConfig cfg,
            int x,
            int z,
            double[] climateScratch,
            double[] outWeights) {
        noise.sampleBiomeClimate(x, z, cfg, climateScratch);
        double t = climateScratch[0];
        double m = climateScratch[1];

        double minScore = Double.POSITIVE_INFINITY;
        double[] scores = new double[5];
        for (int i = 0; i < 5; i++) {
            double s = score(t, m, cfg, i);
            scores[i] = s;
            if (s < minScore) {
                minScore = s;
            }
        }

        double sum = 0.0;
        for (int i = 0; i < 5; i++) {
            double w = Math.exp(-BLEND_SHARPNESS * (scores[i] - minScore));
            outWeights[i] = w;
            sum += w;
        }
        double inv = 1.0 / sum;
        for (int i = 0; i < 5; i++) {
            outWeights[i] *= inv;
        }
    }

    /**
     * The biome with the lowest score wins. The weight is a fixed distance on top. Dividing by it
     * would let a heavy biome win again beyond the center of a light one, as a hole in its middle.
     */
    private static double score(double t, double m, NetherConfig cfg, int idx) {
        return Math.hypot(t - CENTER_T[idx], m - CENTER_M[idx]) - cfg.biomeAdvantage(idx);
    }

    /**
     * Turns the weights into how much closer each biome counts as. Every biome keeps at least the area
     * around its own center, so a low weight makes it rare but never removes it.
     */
    static double[] advantages(double wastes, double crimson, double warped, double soulSand, double basalt) {
        double[] weights = new double[5];
        weights[IDX_WASTES] = wastes;
        weights[IDX_CRIMSON] = crimson;
        weights[IDX_WARPED] = warped;
        weights[IDX_SOUL_SAND] = soulSand;
        weights[IDX_BASALT] = basalt;
        double[] advantages = new double[5];
        for (int i = 0; i < 5; i++) {
            advantages[i] = Double.NEGATIVE_INFINITY;
            for (int j = 0; j < 5; j++) {
                double apart = Math.hypot(CENTER_T[i] - CENTER_T[j], CENTER_M[i] - CENTER_M[j]);
                advantages[i] = Math.max(advantages[i], WEIGHT_STRENGTH * Math.log(weights[j]) - LEAST_SHARE * apart);
            }
        }
        return advantages;
    }
}

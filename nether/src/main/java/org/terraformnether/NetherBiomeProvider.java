package org.terraformnether;

import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.WorldInfo;
import org.jetbrains.annotations.NotNull;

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

    private static final Biome[] BIOME_BY_INDEX = {
            Biome.NETHER_WASTES,
            Biome.CRIMSON_FOREST,
            Biome.WARPED_FOREST,
            Biome.SOUL_SAND_VALLEY,
            Biome.BASALT_DELTAS
    };

    private static final List<Biome> NETHER_BIOMES = List.of(BIOME_BY_INDEX);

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
        double[] climate = new double[2];
        noise.sampleBiomeClimate(x, z, cfg, climate);
        return BIOME_BY_INDEX[selectBiomeIndex(climate[0], climate[1], cfg)];
    }

    public static int selectBiomeIndex(NetherNoise.SeedNoise noise, NetherConfig cfg, int x, int z, double[] climateScratch) {
        noise.sampleBiomeClimate(x, z, cfg, climateScratch);
        return selectBiomeIndex(climateScratch[0], climateScratch[1], cfg);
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

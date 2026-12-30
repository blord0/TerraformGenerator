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
            double dt = t - CENTER_T[i];
            double dm = m - CENTER_M[i];
            double score = Math.hypot(dt, dm) / biomeWeight(cfg, i);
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
            double dt = t - CENTER_T[i];
            double dm = m - CENTER_M[i];
            double s = Math.hypot(dt, dm) / biomeWeight(cfg, i);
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

    private static double biomeWeight(NetherConfig cfg, int idx) {
        return switch (idx) {
            case IDX_WASTES -> cfg.weightNetherWastes();
            case IDX_CRIMSON -> cfg.weightCrimsonForest();
            case IDX_WARPED -> cfg.weightWarpedForest();
            case IDX_SOUL_SAND -> cfg.weightSoulSandValley();
            case IDX_BASALT -> cfg.weightBasaltDeltas();
            default -> 1.0;
        };
    }
}

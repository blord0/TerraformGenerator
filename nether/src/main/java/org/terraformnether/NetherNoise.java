package org.terraformnether;

import org.terraform.utils.noise.FastNoise;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe, bounded per-seed noise holders backed by TerraformGenerator's FastNoise.
 * All FastNoise instances are configured before publication and used read-only thereafter.
 */
public final class NetherNoise {

    private static final int MAX_CACHED_SEEDS = 32;

    private final ConcurrentHashMap<Long, SeedNoise> cache = new ConcurrentHashMap<>();

    public SeedNoise forSeed(long seed) {
        SeedNoise existing = cache.get(seed);
        if (existing != null) {
            return existing;
        }
        if (cache.size() >= MAX_CACHED_SEEDS) {
            cache.clear();
        }
        return cache.computeIfAbsent(seed, SeedNoise::new);
    }

    public void evict(long seed) {
        cache.remove(seed);
    }

    public void clear() {
        cache.clear();
    }

    /**
     * Immutable set of noise generators derived from a single world seed.
     */
    public static final class SeedNoise {

        /** Size of the mixed parts of a forest, compared with a whole biome. */
        private static final double MIXED_FOREST_SIZE = 0.35;

        private final long seed;
        private final FastNoise cavern3D;
        private final FastNoise detail3D;
        private final FastNoise shelf2D;
        private final FastNoise surface2D;
        private final FastNoise biomeWarpX;
        private final FastNoise biomeWarpZ;
        private final FastNoise biomeTemp;
        private final FastNoise biomeMoisture;
        private final FastNoise mixedForest;

        SeedNoise(long seed) {
            this.seed = seed;
            this.cavern3D = createSimplexFbm(mixSeed(seed, 0x9E3779B97F4A7C15L), 4, 2.0f, 0.5f);
            this.detail3D = createSimplexRigid(mixSeed(seed, 0xBF58476D1CE4E5B9L), 2, 2.1f, 0.5f);
            this.shelf2D = createSimplexFbm(mixSeed(seed, 0x94D049BB133111EBL), 3, 2.0f, 0.5f);
            this.surface2D = createSimplexFbm(mixSeed(seed, 0xD6E8FEB86659FD93L), 2, 2.0f, 0.5f);
            this.biomeWarpX = createSimplexFbm(mixSeed(seed, 0xA0761D6478BD642FL), 2, 2.0f, 0.5f);
            this.biomeWarpZ = createSimplexFbm(mixSeed(seed, 0xE7037ED1A0B428DBL), 2, 2.0f, 0.5f);
            this.biomeTemp = createSimplexFbm(mixSeed(seed, 0x8EBC6AF09C88C6E3L), 2, 2.0f, 0.5f);
            this.biomeMoisture = createSimplexFbm(mixSeed(seed, 0x589965CC75374CC3L), 2, 2.0f, 0.5f);
            this.mixedForest = createSimplexFbm(mixSeed(seed, 0x2545F4914F6CDD1DL), 2, 2.0f, 0.5f);
        }

        private static FastNoise createSimplexFbm(int seed, int octaves, float lacunarity, float gain) {
            FastNoise fn = new FastNoise(seed);
            fn.SetNoiseType(FastNoise.NoiseType.SimplexFractal);
            fn.SetFractalType(FastNoise.FractalType.FBM);
            fn.SetFrequency(1.0f);
            fn.SetFractalOctaves(octaves);
            fn.SetFractalLacunarity(lacunarity);
            fn.SetFractalGain(gain);
            return fn;
        }

        private static FastNoise createSimplexRigid(int seed, int octaves, float lacunarity, float gain) {
            FastNoise fn = new FastNoise(seed);
            fn.SetNoiseType(FastNoise.NoiseType.SimplexFractal);
            fn.SetFractalType(FastNoise.FractalType.RigidMulti);
            fn.SetFrequency(1.0f);
            fn.SetFractalOctaves(octaves);
            fn.SetFractalLacunarity(lacunarity);
            fn.SetFractalGain(gain);
            return fn;
        }

        private static int mixSeed(long seed, long salt) {
            long z = seed ^ salt;
            z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
            z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
            z = z ^ (z >>> 31);
            return (int) (z ^ (z >>> 32));
        }

        public long seed() {
            return seed;
        }

        public double sampleCavern3D(double x, double y, double z, double horizontalScale, double verticalScale) {
            return cavern3D.GetNoise(
                    (float) (x / horizontalScale),
                    (float) (y / verticalScale),
                    (float) (z / horizontalScale));
        }

        /**
         * Centered ridged 3D detail noise (roughly in [-0.7, +0.65], centered near 0).
         */
        public double sampleDetail3D(double x, double y, double z, double scale) {
            return detail3D.GetNoise(
                    (float) (x / scale),
                    (float) (y / scale),
                    (float) (z / scale)) - 0.35;
        }

        public double sampleShelf2D(double x, double z, double scale) {
            return shelf2D.GetNoise((float) (x / scale), (float) (z / scale));
        }

        public double sampleSurface2D(double x, double z, double scale) {
            return surface2D.GetNoise((float) (x / scale), (float) (z / scale));
        }

        public double sampleBiomeTemp(double x, double z, NetherConfig cfg) {
            double warpScale = cfg.biomeWarpScale();
            double warpAmp = cfg.biomeWarpAmplitude();
            double wx = x + biomeWarpX.GetNoise((float) (x / warpScale), (float) (z / warpScale)) * warpAmp;
            double wz = z + biomeWarpZ.GetNoise((float) (x / warpScale), (float) (z / warpScale)) * warpAmp;
            double regionScale = cfg.biomeRegionScale();
            return biomeTemp.GetNoise((float) (wx / regionScale), (float) (wz / regionScale));
        }

        public double sampleBiomeMoisture(double x, double z, NetherConfig cfg) {
            double warpScale = cfg.biomeWarpScale();
            double warpAmp = cfg.biomeWarpAmplitude();
            double wx = x + biomeWarpX.GetNoise((float) (x / warpScale), (float) (z / warpScale)) * warpAmp;
            double wz = z + biomeWarpZ.GetNoise((float) (x / warpScale), (float) (z / warpScale)) * warpAmp;
            double regionScale = cfg.biomeRegionScale();
            return biomeMoisture.GetNoise((float) (wx / regionScale), (float) (wz / regionScale));
        }

        /**
         * Samples both domain-warped temperature and moisture in one pass into out[0] and out[1].
         */
        public void sampleBiomeClimate(double x, double z, NetherConfig cfg, double[] out) {
            double warpScale = cfg.biomeWarpScale();
            double warpAmp = cfg.biomeWarpAmplitude();
            float wxf = (float) (x / warpScale);
            float wzf = (float) (z / warpScale);
            double wx = x + biomeWarpX.GetNoise(wxf, wzf) * warpAmp;
            double wz = z + biomeWarpZ.GetNoise(wxf, wzf) * warpAmp;
            double regionScale = cfg.biomeRegionScale();
            float rxf = (float) (wx / regionScale);
            float rzf = (float) (wz / regionScale);
            out[0] = biomeTemp.GetNoise(rxf, rzf);
            out[1] = biomeMoisture.GetNoise(rxf, rzf);
        }

        /**
         * Where the forests mix. Its borders wind like the ones between biomes.
         */
        public double sampleMixedForest(double x, double z, NetherConfig cfg) {
            double warpScale = cfg.biomeWarpScale();
            double warpAmp = cfg.biomeWarpAmplitude();
            float wxf = (float) (x / warpScale);
            float wzf = (float) (z / warpScale);
            double wx = x + biomeWarpX.GetNoise(wxf, wzf) * warpAmp;
            double wz = z + biomeWarpZ.GetNoise(wxf, wzf) * warpAmp;
            double scale = cfg.biomeRegionScale() * MIXED_FOREST_SIZE;
            return mixedForest.GetNoise((float) (wx / scale), (float) (wz / scale));
        }

        /**
         * Deterministic coordinate hash in [0, 1).
         */
        public static double hash01(long seed, int x, int y, int z) {
            long h = seed;
            h ^= x * 0x9E3779B97F4A7C15L;
            h ^= y * 0xBF58476D1CE4E5B9L;
            h ^= z * 0x94D049BB133111EBL;
            h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
            h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
            h = h ^ (h >>> 31);
            return ((h >>> 11) & 0x1FFFFFFFFFFFFFL) * (1.0 / (1L << 53));
        }
    }
}

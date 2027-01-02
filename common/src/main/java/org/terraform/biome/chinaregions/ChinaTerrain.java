package org.terraform.biome.chinaregions;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeBlender;
import org.terraform.coregen.HeightMap;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.noise.FastNoise;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Noise and edge blending shared by the regional Chinese biomes
 */
final class ChinaTerrain {

    private record Key(TerraformWorld tw, int salt, float frequency) {
    }

    private static final Map<Key, FastNoise> NOISE = new ConcurrentHashMap<>();

    private ChinaTerrain() {
    }

    static @NotNull FastNoise noise(@NotNull TerraformWorld tw, int salt, float frequency) {
        return NOISE.computeIfAbsent(new Key(tw, salt, frequency), key -> {
            FastNoise n = new FastNoise((int) key.tw().getSeed() + key.salt());
            n.SetNoiseType(FastNoise.NoiseType.SimplexFractal);
            n.SetFractalOctaves(3);
            n.SetFrequency(key.frequency());
            return n;
        });
    }

    /**
     * 0 on the biome's border and in rivers, 1 well inside the biome, so that
     * raised terrain neither walls off neighbours nor buries rivers. Safe to
     * call while heights are being calculated.
     *
     * @param steepness lower values give a longer slope at the border
     */
    static double edge(@NotNull TerraformWorld tw, @NotNull BiomeBank bank, int x, int z, double steepness) {
        double land = new BiomeBlender(tw, true, false).setGridBlendingFactor(steepness)
                                                       .getGridEdgeFactor(bank, tw, x, z);
        double river = Math.max(0, Math.min(1, -HeightMap.RIVER.getHeight(tw, x, z) / 8.0));
        double factor = Math.min(land, river);
        return factor * factor * (3 - 2 * factor);
    }

    /**
     * @return the core height moved towards a level, for flat country
     */
    static double flattened(@NotNull TerraformWorld tw,
                            @NotNull BiomeBank bank,
                            int x,
                            int z,
                            double level,
                            double strength)
    {
        double base = HeightMap.CORE.getHeight(tw, x, z);
        return base + (level - base) * strength * edge(tw, bank, x, z, 1);
    }
}

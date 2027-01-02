package org.terraform.biome.chinaheaven;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeSection;
import org.terraform.main.config.TConfig;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.version.Version;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the celestial realm goes: a few large patches, each inside a China region
 */
public final class ChinaHeaven {
    private static final Map<Long, FastNoise> CELLS = new ConcurrentHashMap<>();

    private ChinaHeaven() {
    }

    public static boolean isEnabled() {
        return Version.VERSION.isAtLeast(Version.v1_20)
               && TConfig.c.BIOME_CHINAHEAVEN_ENABLED
               && TConfig.c.BIOME_CHINAHEAVEN_CHANCE > 0
               && TConfig.c.BIOME_CHINA_REGION_SIZE > 0
               && TConfig.c.BIOME_CHINA_REGION_FREQUENCY > 0;
    }

    /**
     * @return true if the flat land of this section belongs to the realm
     */
    public static boolean covers(@NotNull BiomeSection section) {
        if (!isEnabled() || !BiomeBank.hasChinaBiomes(section.getTw()) || !section.isInChinaRegion()) {
            return false;
        }
        long seed = section.getTw().getSeed();
        float cell = CELLS.computeIfAbsent(seed, s -> {
            FastNoise n = new FastNoise((int) (s ^ 0x6C8E9CF5L));
            n.SetNoiseType(FastNoise.NoiseType.Cellular);
            n.SetCellularReturnType(FastNoise.CellularReturnType.CellValue);
            n.SetFrequency(1f / Math.max(1f, TConfig.c.BIOME_CHINAHEAVEN_SIZE));
            return n;
        }).GetNoise(section.getX(), section.getZ());
        long h = (Float.floatToIntBits(cell) * 0x9E3779B97F4A7C15L + seed) * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h >>> 11) * 0x1.0p-53 < TConfig.c.BIOME_CHINAHEAVEN_CHANCE;
    }
}

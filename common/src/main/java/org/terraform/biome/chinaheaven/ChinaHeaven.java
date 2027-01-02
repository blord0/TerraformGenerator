package org.terraform.biome.chinaheaven;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeSection;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.version.Version;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the celestial realm goes: large celestial massifs in dedicated worlds
 * listed in biome.china-heaven.worlds, surrounded by Empty Ocean.
 */
public final class ChinaHeaven {
    private static final Map<Long, FastNoise> CELLS = new ConcurrentHashMap<>();

    private ChinaHeaven() {
    }

    public static boolean isEnabled() {
        return Version.VERSION.isAtLeast(Version.v1_20)
               && TConfig.c.BIOME_CHINAHEAVEN_ENABLED
               && TConfig.c.BIOME_CHINAHEAVEN_CHANCE > 0
               && TConfig.c.BIOME_CHINA_HEAVEN_WORLDS != null
               && !TConfig.c.BIOME_CHINA_HEAVEN_WORLDS.isEmpty();
    }

    public static boolean isHeavenWorld(@NotNull TerraformWorld tw) {
        return BiomeBank.isHeavenWorld(tw);
    }

    /**
     * @return true if this section belongs to the celestial realm
     */
    public static boolean covers(@NotNull BiomeSection section) {
        return isEnabled() && isHeavenWorld(section.getTw());
    }
}

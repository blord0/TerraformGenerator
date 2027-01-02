package org.terraform.structure.chinacity;

import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.utils.version.V_1_19;
import org.terraform.utils.version.V_26_2;
import org.terraform.utils.version.Version;

import java.util.Random;

/**
 * Cavern biome and architectural theme for an underground Chinese cave city.
 */
public enum CaveCityVariant {
    CLASSIC(20),
    LUSH(18),
    DRIPSTONE(16),
    DEEP_DARK(14),
    BLUESHROOM(14),
    CRYSTALLINE(14),
    SULFUR(14);

    private final int weight;

    CaveCityVariant(int weight) {
        this.weight = weight;
    }

    public boolean isAvailable() {
        return switch (this) {
            case DEEP_DARK -> Version.VERSION.isAtLeast(Version.v1_19_4);
            case SULFUR -> Version.VERSION.isAtLeast(Version.v26_2);
            default -> true;
        };
    }

    public int weight() {
        return isAvailable() ? weight : 0;
    }

    public static @NotNull CaveCityVariant roll(@NotNull Random rand) {
        int total = 0;
        for (CaveCityVariant v : values()) {
            total += v.weight();
        }
        if (total <= 0) {
            return CLASSIC;
        }
        int pick = rand.nextInt(total);
        for (CaveCityVariant v : values()) {
            int w = v.weight();
            if (w <= 0) {
                continue;
            }
            if (pick < w) {
                return v;
            }
            pick -= w;
        }
        return CLASSIC;
    }

    public void applyBiome(@NotNull PopulatorDataICABiomeWriterAbstract data, int x, int floorY, int ceilY, int z) {
        switch (this) {
            case CLASSIC -> {
                // Keep the underlying cave biome
            }
            case LUSH -> {
                for (int y = floorY; y <= ceilY; y++) {
                    data.setBiome(x, y, z, Biome.LUSH_CAVES);
                }
            }
            case DRIPSTONE -> {
                for (int y = floorY; y <= ceilY; y++) {
                    data.setBiome(x, y, z, Biome.DRIPSTONE_CAVES);
                }
            }
            case DEEP_DARK -> {
                for (int y = floorY; y <= ceilY; y++) {
                    data.setBiome(x, y, z, V_1_19.DEEP_DARK);
                }
            }
            case BLUESHROOM -> {
                for (int y = floorY; y <= ceilY; y++) {
                    data.setBiome(x, y, z, CustomBiomeType.BLUESHROOM_CAVES, Biome.MUSHROOM_FIELDS);
                }
            }
            case CRYSTALLINE -> {
                for (int y = floorY; y <= ceilY; y++) {
                    data.setBiome(x, y, z, CustomBiomeType.CRYSTALLINE_CLUSTER, Biome.DRIPSTONE_CAVES);
                }
            }
            case SULFUR -> {
                for (int y = floorY; y <= ceilY; y++) {
                    data.setBiome(x, y, z, V_26_2.SULFUR_CAVES);
                }
            }
        }
    }
}

package org.terraform.structure.chinacity;

import org.jetbrains.annotations.NotNull;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Subterranean city layout and chunk-indexed plots for a {@link ChinaCaveCity.CaveSite}.
 */
final class CaveCityPlan {
    final CityLayout layout;
    private final Map<Long, List<CityLayout.Plot>> plotsByChunk = new HashMap<>();
    private final Map<CityLayout.Plot, Integer> households = new HashMap<>();

    CaveCityPlan(@NotNull TerraformWorld tw, ChinaCaveCity.@NotNull CaveSite cave) {
        this.layout = layoutOf(tw, cave);
        List<CityLayout.Plot> gone = cave.surface.plan(tw).elevators.caveGone();
        settle(tw, cave, gone);
        for (CityLayout.Plot p : layout.plots) {
            if (gone.contains(p)) {
                continue;
            }
            int minX = cave.x + p.minU();
            int minZ = cave.z + p.minV();
            for (int cx = minX >> 4; cx <= (minX + p.sizeU() - 1) >> 4; cx++) {
                for (int cz = minZ >> 4; cz <= (minZ + p.sizeV() - 1) >> 4; cz++) {
                    plotsByChunk.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(p);
                }
            }
        }
    }

    static @NotNull CityLayout layoutOf(@NotNull TerraformWorld tw, ChinaCaveCity.@NotNull CaveSite cave) {
        return new CityLayout(cave.shape, ChinaCity.mix(tw.getSeed() ^ 0x43415645L, cave.x, cave.z), null);
    }

    private void settle(@NotNull TerraformWorld tw, ChinaCaveCity.@NotNull CaveSite cave, List<CityLayout.Plot> gone) {
        List<CityLayout.Plot> order = new ArrayList<>(layout.plots);
        order.sort(Comparator.comparingLong(p -> ChinaCity.mix(tw.getSeed() ^ 0x43484F4DL,
                cave.x + p.minU(), cave.z + p.minV())));
        int percent = Math.max(0, Math.min(100, TConfig.c.BIOME_CHINACITY_CAVE_VILLAGER_PERCENT));
        int left = Math.max(0, TConfig.c.BIOME_CHINACITY_MAXVILLAGERS) * percent / 100;
        order.sort(Comparator.comparingInt(p -> p.district().ordinal() <= District.PALACE.ordinal() ? 0 : 1));
        for (CityLayout.Plot p : order) {
            if (left <= 0) {
                return;
            }
            if (p.square() || gone.contains(p)) {
                continue;
            }
            int villagers = switch (p.district()) {
                case INNER_PALACE -> 6;
                case PALACE -> 2;
                case RICH, MIDDLE -> 2;
                case SLUM, OUTSKIRTS -> 1;
            };
            villagers = Math.min(villagers, left);
            households.put(p, villagers);
            left -= villagers;
        }
    }

    int villagers(CityLayout.Plot plot) {
        return households.getOrDefault(plot, 0);
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    List<CityLayout.Plot> plots(int chunkX, int chunkZ) {
        return plotsByChunk.getOrDefault(key(chunkX, chunkZ), List.of());
    }
}

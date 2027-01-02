package org.terraform.structure.japancity;

import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.YellowRiver;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * One city's layout, with its plots indexed by the chunks they touch
 */
final class CityPlan {
    final CityLayout layout;
    private final Map<Long, List<CityLayout.Plot>> plotsByChunk = new HashMap<>();
    // Villagers living on each plot that has any
    private final Map<CityLayout.Plot, Integer> households = new HashMap<>();

    CityPlan(@NotNull TerraformWorld tw, JapanCity.@NotNull Site site) {
        this.layout = new CityLayout(site.shape, JapanCity.mix(tw.getSeed(), site.x, site.z),
                site.river ? (u, v) -> YellowRiver.getDistanceToEdge(tw, site.x + u, site.z + v) : null);
        settle(tw, site);
        for (CityLayout.Plot p : layout.plots) {
            int minX = site.x + p.minU();
            int minZ = site.z + p.minV();
            for (int cx = minX >> 4; cx <= (minX + p.sizeU() - 1) >> 4; cx++) {
                for (int cz = minZ >> 4; cz <= (minZ + p.sizeV() - 1) >> 4; cz++) {
                    plotsByChunk.computeIfAbsent(key(cx, cz), k -> new ArrayList<>()).add(p);
                }
            }
        }
    }

    // Homes are handed out across the whole city, in an order that follows from
    // the seed, until it has as many villagers as it is allowed
    private void settle(@NotNull TerraformWorld tw, JapanCity.@NotNull Site site) {
        List<CityLayout.Plot> order = new ArrayList<>(layout.plots);
        order.sort(Comparator.comparingLong(p -> JapanCity.mix(tw.getSeed() ^ 0x484F4D45L,
                site.x + p.minU(), site.z + p.minV())));
        int percent = Math.max(0, Math.min(100, TConfig.c.BIOME_JAPANCITY_VILLAGER_PERCENT));
        int left = Math.max(0, TConfig.c.BIOME_JAPANCITY_MAXVILLAGERS) * percent / 100;
        // The castle is staffed first
        order.sort(Comparator.comparingInt(p -> p.district() == District.CASTLE ? 0 : 1));
        for (CityLayout.Plot p : order) {
            if (left <= 0) {
                return;
            }
            if (p.square()) {
                continue;
            }
            int villagers = switch (p.district()) {
                case CASTLE -> 4;
                case SAMURAI -> 3;
                case MERCHANT -> 2;
                case COMMONER, SLUM, OUTSKIRTS -> 1;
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

package org.terraform.structure.chinacity;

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
    // Shafts down to the cave city, and what was cleared to make room for them
    final CityElevators.Plan elevators;
    private final Map<Long, List<CityLayout.Plot>> plotsByChunk = new HashMap<>();
    // Villagers living on each plot that has any
    private final Map<CityLayout.Plot, Integer> households = new HashMap<>();

    CityPlan(@NotNull TerraformWorld tw, ChinaCity.@NotNull Site site) {
        this.layout = new CityLayout(site.shape, ChinaCity.mix(tw.getSeed(), site.x, site.z),
                site.river ? (u, v) -> YellowRiver.getDistanceToEdge(tw, site.x + u, site.z + v) : null, true);
        ChinaCaveCity.CaveSite cave = ChinaCaveCity.forSite(tw, site);
        this.elevators = cave == null ? CityElevators.Plan.NONE
                : CityElevators.plan(tw, site, cave, layout, CaveCityPlan.layoutOf(tw, cave));
        settle(tw, site);
        for (CityLayout.Plot p : layout.plots) {
            if (elevators.surfaceGone().contains(p)) {
                continue;
            }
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
    private void settle(@NotNull TerraformWorld tw, ChinaCity.@NotNull Site site) {
        List<CityLayout.Plot> order = new ArrayList<>(layout.plots);
        order.sort(Comparator.comparingLong(p -> ChinaCity.mix(tw.getSeed() ^ 0x484F4D45L,
                site.x + p.minU(), site.z + p.minV())));
        int percent = Math.max(0, Math.min(100, TConfig.c.BIOME_CHINACITY_VILLAGER_PERCENT));
        int left = Math.max(0, TConfig.c.BIOME_CHINACITY_MAXVILLAGERS) * percent / 100;
        // The palaces are staffed first
        order.sort(Comparator.comparingInt(p -> p.district().ordinal() <= District.PALACE.ordinal() ? 0 : 1));
        for (CityLayout.Plot p : order) {
            if (left <= 0) {
                return;
            }
            // Nobody stays in a house that is on fire
            if (p.square() || p.ward() != null || elevators.surfaceGone().contains(p) || site.onFire(tw, p.minU() + p.sizeU() / 2, p.minV() + p.sizeV() / 2)) {
                continue;
            }
            int villagers = switch (p.district()) {
                case INNER_PALACE -> 8;
                case PALACE -> 3;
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

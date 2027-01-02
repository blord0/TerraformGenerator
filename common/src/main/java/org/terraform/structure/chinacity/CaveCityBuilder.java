package org.terraform.structure.chinacity;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.structure.chinacity.buildings.InnerPalacePlots;
import org.terraform.structure.chinacity.buildings.MiddlePlots;
import org.terraform.structure.chinacity.buildings.PalacePlots;
import org.terraform.structure.chinacity.buildings.RichPlots;
import org.terraform.structure.chinacity.buildings.SlumPlots;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

import java.util.Random;

/**
 * Builds the chunk slice of an underground Chinese cave city, clamping all plot
 * roofs safely below the vaulted cavern ceiling.
 */
public final class CaveCityBuilder {
    private static final int STAGE = 0x43415645;

    private record PlotKey(TerraformWorld tw, ChinaCaveCity.CaveSite cave, CityLayout.Plot plot) {
    }

    private static final ConcurrentLRUCache<PlotKey, PlotRecorder> PLOTS =
            new ConcurrentLRUCache<>("CHINA_CAVE_CITY_PLOTS", 256, CaveCityBuilder::buildPlot);

    private CaveCityBuilder() {
    }

    public static void build(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data) {
        int chunkX = data.getChunkX();
        int chunkZ = data.getChunkZ();
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        ChinaCaveCity.CaveSite cave = ChinaCaveCity.caveSiteNear(tw, startX + 8, startZ + 8, 8);
        if (cave == null) {
            return;
        }
        CaveCityPlan plan = cave.plan(tw);
        CaveCityStreets streets = new CaveCityStreets(tw, data, cave, plan.layout, startX, startZ);
        streets.ground();
        for (CityLayout.Plot plot : plan.plots(chunkX, chunkZ)) {
            if (!plot.square()) {
                PlotRecorder recorder = PLOTS.get(new PlotKey(tw, cave, plot));
                if (recorder != null) {
                    recorder.replay(data, chunkX, chunkZ);
                }
            }
        }
        streets.furnish(plan.plots(chunkX, chunkZ));
        streets.caveFeatures();
    }

    private static PlotRecorder buildPlot(@NotNull PlotKey key) {
        TerraformWorld tw = key.tw();
        ChinaCaveCity.CaveSite cave = key.cave();
        CityLayout.Plot plot = key.plot();
        int minX = cave.x + plot.minU();
        int minZ = cave.z + plot.minV();
        int maxX = minX + plot.sizeU() - 1;
        int maxZ = minZ + plot.sizeV() - 1;
        int ground = cave.floorY + plot.raise();
        long hash = ChinaCity.mix(tw.getSeed() ^ STAGE, minX, minZ);

        // Sample corners, edge midpoints, and center so no roof clips the cavern dome
        int midX = (minX + maxX) / 2;
        int midZ = (minZ + maxZ) / 2;
        int minCeil = Math.min(
                Math.min(cave.ceilY(tw, minX, minZ), cave.ceilY(tw, maxX, minZ)),
                Math.min(cave.ceilY(tw, minX, maxZ), cave.ceilY(tw, maxX, maxZ))
        );
        minCeil = Math.min(minCeil, Math.min(
                Math.min(cave.ceilY(tw, midX, minZ), cave.ceilY(tw, midX, maxZ)),
                Math.min(cave.ceilY(tw, minX, midZ), cave.ceilY(tw, maxX, midZ))
        ));
        minCeil = Math.min(minCeil, cave.ceilY(tw, midX, midZ));
        int maxY = minCeil - 2;
        if (maxY < ground + 5) {
            return null;
        }

        int oneIn = switch (plot.district()) {
            case SLUM, OUTSKIRTS -> 20;
            case MIDDLE -> 10;
            case RICH -> 3;
            case PALACE, INNER_PALACE -> 1;
        };
        boolean loot = Math.floorMod(hash >>> 40, (long) oneIn) == 0;

        PlotRecorder recorder = new PlotRecorder(tw, minX, minZ, plot.sizeU(), plot.sizeV(), ground,
                cave.plan(tw).villagers(plot), loot, cave.mandateLost(tw), maxY);
        if (plot.raise() > 0) {
            plinth(recorder, plot.district(), cave.variant, minX, minZ, plot.sizeU(), plot.sizeV(), ground);
        }
        Random previous = GenerationRandom.enter(tw, GenerationRandom.DECORATION, minX, STAGE, minZ);
        try {
            Random rand = new Random(hash);
            BlockFace front = plot.front();
            switch (plot.district()) {
                case SLUM, OUTSKIRTS -> SlumPlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground, front);
                case MIDDLE -> MiddlePlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground, front);
                case RICH -> RichPlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground, front);
                case INNER_PALACE -> InnerPalacePlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground, front,
                        false, cave.surface.hasPortal(tw), true);
                case PALACE -> PalacePlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground, front);
            }
        }
        finally {
            GenerationRandom.exit(previous);
        }
        recorder.finish();
        return recorder;
    }

    private static void plinth(PlotRecorder recorder,
                               District district,
                               CaveCityVariant variant,
                               int minX,
                               int minZ,
                               int sizeX,
                               int sizeZ,
                               int y)
    {
        Material edge = switch (district) {
            case SLUM, OUTSKIRTS -> Material.DEEPSLATE_BRICKS;
            case MIDDLE -> Material.COBBLED_DEEPSLATE;
            case RICH -> Material.STONE_BRICKS;
            case INNER_PALACE, PALACE -> Material.POLISHED_DEEPSLATE;
        };
        Material earth = switch (variant) {
            case LUSH -> Material.MOSS_BLOCK;
            case DEEP_DARK -> Material.DEEPSLATE;
            case DRIPSTONE -> Material.DRIPSTONE_BLOCK;
            case BLUESHROOM -> Material.GRASS_BLOCK;
            case CRYSTALLINE -> Material.CALCITE;
            case SULFUR -> Material.TUFF;
            case CLASSIC -> district == District.SLUM ? Material.COARSE_DIRT : Material.STONE;
        };
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {
                boolean rim = x == 0 || z == 0 || x == sizeX - 1 || z == sizeZ - 1;
                recorder.setType(minX + x, y, minZ + z, rim ? edge : earth);
            }
        }
    }
}

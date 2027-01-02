package org.terraform.structure.chinacity;

import org.bukkit.entity.EntityType;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.structure.chinacity.buildings.CanalMarketPlots;
import org.terraform.structure.chinacity.buildings.GardenPlots;
import org.terraform.structure.chinacity.buildings.GarrisonPlots;
import org.terraform.structure.chinacity.buildings.SanctumPlot;
import org.terraform.structure.chinacity.buildings.InnerPalacePlots;
import org.terraform.structure.chinacity.buildings.MiddlePlots;
import org.terraform.structure.chinacity.buildings.PalacePlots;
import org.terraform.structure.chinacity.buildings.RichPlots;
import org.terraform.structure.chinacity.buildings.SlumPlots;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

import java.util.Random;

/**
 * Builds the part of a city that lies in one chunk, and writes nothing outside it
 */
public final class CityBuilder {
    private static final int STAGE = 0x43495459;

    private record PlotKey(TerraformWorld tw, ChinaCity.Site site, CityLayout.Plot plot) {
    }

    // Each plot is built once, then copied out chunk by chunk
    private static final ConcurrentLRUCache<PlotKey, PlotRecorder> PLOTS =
            new ConcurrentLRUCache<>("CHINA_CITY_PLOTS", 256, CityBuilder::buildPlot);

    private CityBuilder() {
    }

    public static void build(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data) {
        int chunkX = data.getChunkX();
        int chunkZ = data.getChunkZ();
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        // A city is far wider than a chunk, but may only clip a corner of this one
        ChinaCity.Site site = ChinaCity.siteNear(tw, startX + 8, startZ + 8, 8);
        if (site == null) {
            return;
        }
        CityPlan plan = site.plan(tw);
        CityStreets streets = new CityStreets(tw, data, site, plan.layout, startX, startZ);
        streets.ground();
        for (CityLayout.Plot plot : plan.plots(chunkX, chunkZ)) {
            if (!plot.square()) {
                if (site.hilly()) {
                    terracePlot(tw, data, site, plot, startX, startZ, site.plotBase(tw, plot) + plot.raise());
                }
                PLOTS.get(new PlotKey(tw, site, plot)).replay(data, chunkX, chunkZ);
            }
        }
        streets.furnish(plan.plots(chunkX, chunkZ));
    }

    private static PlotRecorder buildPlot(@NotNull PlotKey key) {
        TerraformWorld tw = key.tw();
        CityLayout.Plot plot = key.plot();
        int minX = key.site().x + plot.minU();
        int minZ = key.site().z + plot.minV();
        // Some stand a step above the street
        int ground = key.site().plotBase(tw, plot) + plot.raise();
        long hash = ChinaCity.mix(tw.getSeed() ^ STAGE, minX, minZ);

        // Only some chests are filled, so that a city doesn't shower people in loot
        int oneIn = switch (plot.district()) {
            case SLUM, OUTSKIRTS -> 20;
            case MIDDLE -> 10;
            case RICH -> 3;
            case PALACE, INNER_PALACE -> 1;
        };
        boolean loot = Math.floorMod(hash >>> 40, (long) oneIn) == 0;

        PlotRecorder recorder = new PlotRecorder(tw, minX, minZ, plot.sizeU(), plot.sizeV(), ground,
                key.site().plan(tw).villagers(plot), loot,
                key.site().mandateLost(tw));
        if (plot.raise() > 0) {
            plinth(recorder, plot.district(), minX, minZ, plot.sizeU(), plot.sizeV(), ground);
        }
        Random previous = GenerationRandom.enter(tw, GenerationRandom.DECORATION, minX, STAGE, minZ);
        try {
            Random rand = new Random(hash);
            BlockFace front = plot.front();
            if (plot.ward() != null) {
                boolean lost = key.site().mandateLost(tw);
                switch (plot.ward()) {
                    case GARDEN -> GardenPlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground,
                            front, lost);
                    case SANCTUM -> SanctumPlot.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground,
                            front);
                    case MARKET -> CanalMarketPlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(),
                            ground, front);
                    case GARRISON -> GarrisonPlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(),
                            ground, front);
                }
            }
            else switch (plot.district()) {
                case SLUM, OUTSKIRTS -> SlumPlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground, front);
                case MIDDLE -> MiddlePlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground, front);
                case RICH -> RichPlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground, front);
                case INNER_PALACE -> {
                    boolean goldPortal = key.site().hasPortal(tw);
                    // The heaven portal is down in the cave city, and only stays up
                    // here where the ground has no room for one
                    boolean cave = ChinaCaveCity.hasCaveCity(tw, key.site());
                    boolean heavenPortal = goldPortal && !cave;
                    InnerPalacePlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(),
                            ground, front, goldPortal, heavenPortal, cave);
                }
                case PALACE -> PalacePlots.build(recorder, rand, minX, minZ, plot.sizeU(), plot.sizeV(), ground,
                        front);
            }
        }
        finally {
            GenerationRandom.exit(previous);
        }
        boolean burned = key.site().onFire(tw, plot.minU() + plot.sizeU() / 2, plot.minV() + plot.sizeV() / 2);
        if (burned) {
            recorder.burn(hash);
        }
        // One slum house in twenty hides a zombie spawner once the mandate is lost
        if (!burned && plot.ward() == null && plot.district() == District.SLUM && key.site().mandateLost(tw)
            && plot.sizeU() >= 5 && plot.sizeV() >= 5
            && Math.floorMod(hash >>> 20, 20L) == 0)
        {
            int cx = minX + plot.sizeU() / 2;
            int cz = minZ + plot.sizeV() / 2;
            outer:
            for (int r = 0; r <= 2; r++) {
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.abs(dx) != r && Math.abs(dz) != r) {
                            continue;
                        }
                        int sx = cx + dx;
                        int sz = cz + dz;
                        if (sx > minX + 1 && sx < minX + plot.sizeU() - 2
                            && sz > minZ + 1 && sz < minZ + plot.sizeV() - 2
                            && recorder.getType(sx, ground + 1, sz) == Material.AIR
                            && recorder.getType(sx, ground + 2, sz) == Material.AIR
                            && recorder.getType(sx, ground, sz).isSolid())
                        {
                            recorder.setSpawner(sx, ground + 1, sz, EntityType.ZOMBIE);
                            break outer;
                        }
                    }
                }
            }
        }
        recorder.finish();
        return recorder;
    }

    // Cuts uphill ground and builds a retaining foundation on downhill ground
    // so a plot sits level on a hillside without floating or being buried
    private static void terracePlot(TerraformWorld tw, PopulatorDataAbstract data, ChinaCity.Site site,
                                    CityLayout.Plot plot, int startX, int startZ, int ground)
    {
        int minX = site.x + plot.minU();
        int minZ = site.z + plot.minV();
        int maxX = minX + plot.sizeU() - 1;
        int maxZ = minZ + plot.sizeV() - 1;
        int x0 = Math.max(startX, minX);
        int x1 = Math.min(startX + 15, maxX);
        int z0 = Math.max(startZ, minZ);
        int z1 = Math.min(startZ + 15, maxZ);
        Material edge = plinthEdge(plot.district());
        Material earth = plot.district() == District.SLUM ? Material.COARSE_DIRT : Material.GRASS_BLOCK;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int localY = site.groundAt(tw, x, z);
                boolean rim = x == minX || z == minZ || x == maxX || z == maxZ;
                if (localY > ground) {
                    for (int h = ground + 1; h <= localY; h++) {
                        data.setType(x, h, z, Material.AIR);
                    }
                    data.setType(x, ground - 1, z, Material.DIRT);
                    data.setType(x, ground, z, rim && plot.raise() > 0 ? edge : earth);
                }
                else if (localY < ground) {
                    Material fill = rim ? edge : Material.DIRT;
                    int bottom = rim ? localY - 1 : localY;
                    for (int h = bottom; h < ground; h++) {
                        data.setType(x, h, z, fill);
                    }
                    data.setType(x, ground, z, rim ? edge : earth);
                }
            }
        }
    }

    private static Material plinthEdge(District district) {
        return switch (district) {
            case SLUM, OUTSKIRTS -> Material.PACKED_MUD;
            case MIDDLE -> Material.COBBLESTONE;
            case RICH -> Material.STONE_BRICKS;
            case INNER_PALACE, PALACE -> Material.POLISHED_ANDESITE;
        };
    }

    // What the builder stands on: a stone edge around earth
    private static void plinth(PlotRecorder recorder, District district, int minX, int minZ, int sizeX, int sizeZ,
                               int y)
    {
        Material edge = plinthEdge(district);
        Material earth = district == District.SLUM ? Material.COARSE_DIRT : Material.GRASS_BLOCK;
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {
                boolean rim = x == 0 || z == 0 || x == sizeX - 1 || z == sizeZ - 1;
                recorder.setType(minX + x, y, minZ + z, rim ? edge : earth);
            }
        }
    }
}

package org.terraform.structure.japancity;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.structure.japancity.buildings.CastleKeep;
import org.terraform.structure.japancity.buildings.Farmhouse;
import org.terraform.structure.japancity.buildings.Nagaya;
import org.terraform.structure.japancity.buildings.Residence;
import org.terraform.structure.japancity.buildings.RicePaddy;
import org.terraform.structure.japancity.buildings.Shrine;
import org.terraform.structure.japancity.buildings.SlumShack;
import org.terraform.structure.japancity.buildings.TownHouse;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

import java.util.Random;

/**
 * Builds the part of a town that lies in one chunk, and writes nothing outside it
 */
public final class CityBuilder {
    private static final int STAGE = 0x4A41504E;

    private record PlotKey(TerraformWorld tw, JapanCity.Site site, CityLayout.Plot plot) {
    }

    // Each plot is built once, then copied out chunk by chunk
    private static final ConcurrentLRUCache<PlotKey, PlotRecorder> PLOTS =
            new ConcurrentLRUCache<>("JAPAN_CITY_PLOTS", 256, CityBuilder::buildPlot);

    private CityBuilder() {
    }

    public static void build(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data) {
        int chunkX = data.getChunkX();
        int chunkZ = data.getChunkZ();
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        // A city is far wider than a chunk, but may only clip a corner of this one
        JapanCity.Site site = JapanCity.siteNear(tw, startX + 8, startZ + 8, 8);
        if (site == null) {
            return;
        }
        CityPlan plan = site.plan(tw);
        CityStreets streets = new CityStreets(tw, data, site, plan.layout, startX, startZ);
        streets.ground();
        for (CityLayout.Plot plot : plan.plots(chunkX, chunkZ)) {
            if (!plot.square()) {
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
        int ground = key.site().ground + plot.raise();
        long hash = JapanCity.mix(tw.getSeed() ^ STAGE, minX, minZ);

        // Only some chests are filled, so that a city doesn't shower people in loot
        int oneIn = switch (plot.district()) {
            case COMMONER, SLUM, OUTSKIRTS -> 20;
            case MERCHANT -> 10;
            case SAMURAI -> 3;
            case CASTLE -> 1;
        };
        boolean loot = Math.floorMod(hash >>> 40, (long) oneIn) == 0;

        PlotRecorder recorder = new PlotRecorder(tw, minX, minZ, plot.sizeU(), plot.sizeV(), ground,
                key.site().plan(tw).villagers(plot), loot);
        if (plot.raise() > 0) {
            plinth(recorder, plot.district(), minX, minZ, plot.sizeU(), plot.sizeV(), ground);
        }
        Random previous = GenerationRandom.enter(tw, GenerationRandom.DECORATION, minX, STAGE, minZ);
        try {
            Random rand = new Random(hash);
            BlockFace front = plot.front();
            int sx = plot.sizeU(), sz = plot.sizeV();
            switch (plot.district()) {
                case CASTLE -> {
                    if (plot.minU() == -CityLayout.KEEP_HALF && plot.minV() == -CityLayout.KEEP_HALF) {
                        CastleKeep.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                    }
                    else {
                        Residence.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                    }
                }
                case SAMURAI -> Residence.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                case MERCHANT -> TownHouse.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                case COMMONER -> Nagaya.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                case SLUM -> SlumShack.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                case OUTSKIRTS -> {
                    int roll = rand.nextInt(20);
                    if (roll < 11) {
                        RicePaddy.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                    }
                    else if (roll < 17) {
                        Farmhouse.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                    }
                    else {
                        Shrine.build(recorder, rand, minX, minZ, sx, sz, ground, front);
                    }
                }
            }
        }
        finally {
            GenerationRandom.exit(previous);
        }
        recorder.finish();
        return recorder;
    }

    // What the builder stands on: a stone edge around earth
    private static void plinth(PlotRecorder recorder, District district, int minX, int minZ, int sizeX, int sizeZ,
                               int y)
    {
        Material edge = switch (district) {
            case COMMONER, SLUM, OUTSKIRTS -> Material.PACKED_MUD;
            case MERCHANT -> Material.COBBLESTONE;
            case SAMURAI, CASTLE -> Material.STONE_BRICKS;
        };
        Material earth = district == District.COMMONER || district == District.SLUM
                ? Material.COARSE_DIRT : Material.GRASS_BLOCK;
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {
                boolean rim = x == 0 || z == 0 || x == sizeX - 1 || z == sizeZ - 1;
                recorder.setType(minX + x, y, minZ + z, rim ? edge : earth);
            }
        }
    }
}

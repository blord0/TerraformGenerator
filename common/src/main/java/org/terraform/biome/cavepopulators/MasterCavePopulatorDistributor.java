package org.terraform.biome.cavepopulators;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.cavepopulators.cluster.AbstractCaveClusterPopulator;
import org.terraform.biome.cavepopulators.cluster.AbstractCaveClusterPopulator.RegionColumn;
import org.terraform.biome.cavepopulators.cluster.CaveClusterRegistry;
import org.terraform.biome.cavepopulators.noisecluster.AbstractNoiseClusterPopulator;
import org.terraform.biome.cavepopulators.noisecluster.CaveNoiseClusterRegistry;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.data.CoordPair;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TWCoordPair;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.structure.StructureBufferDistanceHandler;
import org.terraform.structure.chinacity.ChinaCaveCity;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * This class will distribute ALL cave post-population to the right populators,
 * as well as handle placements for special small clusters like dripzone, lush and
 * deep zones.
 */
public class MasterCavePopulatorDistributor {

    private final ThreadLocal<Collection<AbstractNoiseClusterPopulator>> noiseClusterPopulators = ThreadLocal.withInitial(
            CaveNoiseClusterRegistry::initiateNoiseClusterPopulators
    );
    // Written from several generation threads at once
    private static final Set<Class<?>> populatedBefore = ConcurrentHashMap.newKeySet();

    /**
     * Cluster spawns per chunk. Worked out from the seed and terrain alone, so
     * every chunk that asks gets the same answer: the chunk that decorates the
     * cluster, and the chunks around it that set its cave biome.
     */
    private static final ConcurrentLRUCache<TWCoordPair, List<ClusterSpawn>> CLUSTER_SPAWNS = new ConcurrentLRUCache<>(
            "caveClusterSpawns",
            256,
            key -> {
                // Its own scope, so nothing drawn while working this out can
                // come from (or shift) the numbers of whichever chunk asked first
                Random previous = GenerationRandom.enter(key.tw(), GenerationRandom.CAVE_CLUSTER, key.x(), 2, key.z());
                try {
                    return calculateClusterSpawns(key.tw(), key.x(), key.z());
                }
                finally {
                    GenerationRandom.exit(previous);
                }
            }
    );

    /**
     * A cave cluster centred on one cave in one column.
     *
     * @param pair the cave (first air below the ceiling, floor) the cluster spawns in
     * @param popSeed seeds the populator, so its size is the same every time
     * @param biomePop used for the biome only, never populated
     * @param region the columns the cluster spreads into, in spread order. Only
     *               worked out for clusters that set a biome, empty otherwise.
     * @param regionByColumn the same columns by (x, z)
     */
    private record ClusterSpawn(int x, int z, @NotNull CoordPair pair, @NotNull CaveClusterRegistry type,
                                long popSeed, @NotNull AbstractCaveClusterPopulator biomePop,
                                @NotNull List<RegionColumn> region,
                                @NotNull Map<CoordPair, RegionColumn> regionByColumn)
    {
        int centerY() {
            return centerY(pair);
        }

        static int centerY(@NotNull CoordPair pair) {
            return (pair.x() + pair.z()) / 2;
        }

        @NotNull AbstractCaveClusterPopulator newPopulator() {
            return type.getPopulator(new Random(popSeed));
        }
    }

    public void populate(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data, boolean generateClusters) {
        int chunkX = data.getChunkX();
        int chunkZ = data.getChunkZ();
        ChunkCache cache = TerraformGenerator.getCache(tw, chunkX, chunkZ);
        // The entry may have been dropped and made again since this chunk's
        // terrain generated, so make sure the heights and cave map are there
        if (!cache.areTransformedHeightsFilled()) {
            TerraformGenerator.buildFilledCache(tw, chunkX, chunkZ, cache);
        }
        TerraformGenerator.ensureCaveSolids(tw, chunkX, chunkZ, cache);

        Map<CoordPair, ClusterSpawn> clusters = new HashMap<>();
        if (generateClusters) {
            for (ClusterSpawn spawn : CLUSTER_SPAWNS.get(new TWCoordPair(tw, chunkX, chunkZ))) {
                clusters.put(new CoordPair(spawn.x(), spawn.z()), spawn);
            }
        }
        PopulatorDataICABiomeWriterAbstract biomeWriter =
                TerraformGeneratorPlugin.injector.getICAData(data) instanceof PopulatorDataICABiomeWriterAbstract writer
                ? writer
                : null;
        List<ClusterSpawn> biomeClusters = biomeWriter == null ? List.of() : nearbyBiomeClusters(tw, chunkX, chunkZ);

        for (int x = chunkX * 16; x < chunkX * 16 + 16; x++) {
            for (int z = chunkZ * 16; z < chunkZ * 16 + 16; z++) {
                // Each column gets its own numbers. Which cave surfaces a column
                // has can depend on what neighbouring chunks already decorated,
                // and with one shared sequence that would shift every column after it.
                Random previous = GenerationRandom.enter(tw, GenerationRandom.CAVE_COLUMN, x, z);
                try {
                    populateColumn(tw,
                            GenerationRandom.explicitRandom(tw, GenerationRandom.CAVE_COLUMN, x, 0, z),
                            data,
                            clusters.get(new CoordPair(x, z)),
                            cache,
                            biomeWriter,
                            x,
                            z
                    );
                }
                finally {
                    GenerationRandom.exit(previous);
                }
                if (biomeWriter != null) {
                    applyClusterBiome(biomeWriter, biomeClusters, x, z);
                }
            }
        }
    }

    private void populateColumn(@NotNull TerraformWorld tw,
                                @NotNull Random random,
                                @NotNull PopulatorDataAbstract data,
                                @Nullable ClusterSpawn cluster,
                                @NotNull ChunkCache cache,
                                @Nullable PopulatorDataICABiomeWriterAbstract biomeWriter,
                                int x,
                                int z)
    {
        BiomeBank bank = tw.getBiomeBank(x, z);
        int maxHeightForCaves = bank.getHandler().getMaxHeightForCaves(tw, x, z);

        Collection<CoordPair> pairs = getCaveCeilFloors(data, x, z, 4, cache);

        for (CoordPair pair : pairs) {

            // Biome disallows caves above this height
            if (pair.x() > maxHeightForCaves) {
                continue;
            }

            // The cluster's own cave is decorated by the cluster, below
            if (cluster != null && cluster.pair().equals(pair)) {
                continue;
            }

            SimpleBlock ceil = new SimpleBlock(data, x, pair.x(), z); // non-solid
            SimpleBlock floor = new SimpleBlock(data, x, pair.z(), z); // solid

            AbstractCavePopulator pop = null;

            /*
             * Deep cave floors will use the deep cave populator.
             * This has to happen, as most surfaces
             * too low down will be lava. Hard to decorate.
             */
            if (floor.getY() < TerraformGeneratorPlugin.injector.getMinY() + 32) {
                pop = new DeepCavePopulator();
            }
            else {
                /*
                 * Cluster Populators won't just decorate one block, they
                 * will populate the surrounding surfaces in a fuzzy
                 * radius.
                 */
                // Try noise clusters
                for(var noiseCluster:noiseClusterPopulators.get()){
                    if(noiseCluster.canSpawnCluster(tw,ceil.getX(),ceil.getY(),ceil.getZ())
                       || noiseCluster.canSpawnCluster(tw,floor.getX(),floor.getY(),floor.getZ())){
                        pop = noiseCluster;
                        break;
                    }
                }
                //If not, use biome caves
                if(pop == null) pop = bank.getCavePop();

            }

            if(!(pop instanceof AbstractCaveClusterPopulator)
                && !TConfig.c.FEATURE_CAVEDECORATORS_ENABLED)
                pop = new EmptyCavePopulator();

            if (biomeWriter != null && pop instanceof AbstractNoiseClusterPopulator noiseCluster) {
                noiseCluster.applyBiome(biomeWriter, x, pair.z(), pair.x(), z);
            }

            // If this is wet, don't touch it.
            // Don't populate inside amethysts
            if (isWetOrAmethyst(ceil, floor)) {
                continue;
            }

            pop.populate(tw, random, ceil, floor);

            logFirstSpawn(pop, floor);
        }

        // The cluster's cave and spread were worked out from the terrain alone
        // (the same answer nearby chunks used for its biome), so it isn't tied
        // to the caves this chunk's cache found above
        if (cluster != null) {
            SimpleBlock ceil = new SimpleBlock(data, x, cluster.pair().x(), z);
            SimpleBlock floor = new SimpleBlock(data, x, cluster.pair().z(), z);
            // Clusters with a biome always spawn, as nearby chunks set that biome
            // without seeing this chunk's blocks. Fluid clusters have no biome,
            // so they keep skipping wet caves and geodes like before.
            if (cluster.type() == CaveClusterRegistry.FLUID && isWetOrAmethyst(ceil, floor)) {
                return;
            }
            AbstractCaveClusterPopulator pop = cluster.newPopulator();
            if (cluster.region().isEmpty()) {
                pop.populate(tw, random, ceil, floor);
            }
            else {
                pop.populateRegion(tw, data, x, cluster.centerY(), z, cluster.region());
            }
            logFirstSpawn(pop, floor);
        }
    }

    private static boolean isWetOrAmethyst(@NotNull SimpleBlock ceil, @NotNull SimpleBlock floor) {
        return BlockUtils.amethysts.contains(floor.getType())
               || BlockUtils.fluids.contains(floor.getUp().getType())
               || BlockUtils.amethysts.contains(ceil.getDown().getType());
    }

    // Locating and debug print
    private static void logFirstSpawn(@NotNull AbstractCavePopulator pop, @NotNull SimpleBlock floor) {
        if (populatedBefore.add(pop.getClass())) {
            TerraformGeneratorPlugin.logger.info("Spawning "
                                                 + pop.getClass().getSimpleName()
                                                 + " at "
                                                 + floor);
        }
    }

    /**
     * Sets the cave biome of the nearest cluster that spreads into this
     * column, over the same cave the cluster decorates there. Only ever writes
     * this chunk's own columns, and the clusters' spread only depends on the
     * seed and terrain, so cave biomes come out the same whatever order chunks
     * generate in, and match the cluster's blocks.
     */
    private static void applyClusterBiome(@NotNull PopulatorDataICABiomeWriterAbstract biomeWriter,
                                          @NotNull List<ClusterSpawn> biomeClusters,
                                          int x,
                                          int z)
    {
        CoordPair column = new CoordPair(x, z);
        ClusterSpawn nearest = null;
        RegionColumn nearestColumn = null;
        double nearestDistSq = Double.MAX_VALUE;
        for (ClusterSpawn spawn : biomeClusters) {
            RegionColumn regionColumn = spawn.regionByColumn().get(column);
            if (regionColumn == null) {
                continue;
            }
            double distSq = Math.pow(x - spawn.x(), 2) + Math.pow(z - spawn.z(), 2);
            if (distSq < nearestDistSq) {
                nearest = spawn;
                nearestColumn = regionColumn;
                nearestDistSq = distSq;
            }
        }
        if (nearest != null) {
            if (!ChinaCaveCity.isInCavern(biomeWriter.getTerraformWorld(), x, (nearestColumn.floorY() + nearestColumn.ceilY()) / 2, z)) {
                nearest.biomePop().applyBiome(biomeWriter, x, nearestColumn.floorY(), nearestColumn.ceilY(), z);
            }
        }
    }

    /**
     * Clusters that set a biome and are close enough for their circle to reach
     * into this chunk
     */
    private static @NotNull List<ClusterSpawn> nearbyBiomeClusters(@NotNull TerraformWorld tw, int chunkX, int chunkZ) {
        int maxRadius = Math.max(TConfig.c.BIOME_CAVE_DRIPSTONECLUSTER_MAXSIZE,
                TConfig.c.BIOME_CAVE_CRYSTALLINECLUSTER_MAXSIZE);
        // The circle check allows (distance/radius)^2 up to 1.7, so the rough
        // edge reaches at most sqrt(1.7), about 1.3x, the radius
        int chunkRange = (int) Math.ceil(maxRadius * Math.sqrt(1.7) / 16.0);
        List<ClusterSpawn> nearby = new ArrayList<>();
        for (int nx = chunkX - chunkRange; nx <= chunkX + chunkRange; nx++) {
            for (int nz = chunkZ - chunkRange; nz <= chunkZ + chunkRange; nz++) {
                for (ClusterSpawn spawn : CLUSTER_SPAWNS.get(new TWCoordPair(tw, nx, nz))) {
                    if (spawn.type() != CaveClusterRegistry.FLUID) {
                        nearby.add(spawn);
                    }
                }
            }
        }
        return nearby;
    }

    /**
     * Where this chunk's clusters spawn, which cave they spawn in and how big
     * they are. Only uses the seed and the terrain's caves (not blocks other
     * chunks may already have placed), so it's the same whichever chunk asks.
     */
    private static @NotNull List<ClusterSpawn> calculateClusterSpawns(@NotNull TerraformWorld tw, int chunkX, int chunkZ) {
        if (!TConfig.areCavesEnabled()
            || !TConfig.c.FEATURE_CAVECLUSTERS_ENABLED
            || !StructureBufferDistanceHandler.canDecorateChunk(tw, chunkX, chunkZ)[1])
        {
            return List.of();
        }
        int deepFloor = TerraformGeneratorPlugin.injector.getMinY() + 32;
        List<ClusterSpawn> spawns = new ArrayList<>();
        for (Map.Entry<CoordPair, CaveClusterRegistry> entry : calculateClusterLocations(tw, chunkX, chunkZ).entrySet()) {
            int x = entry.getKey().x();
            int z = entry.getKey().z();
            List<CoordPair> pairs = getTerrainCaveCeilFloors(tw, x, z, 4);
            if (pairs.isEmpty()) {
                continue;
            }
            int maxHeightForCaves = tw.getBiomeBank(x, z).getHandler().getMaxHeightForCaves(tw, x, z);
            Random rand = new Random(GenerationRandom.seedFor(tw, GenerationRandom.CAVE_CLUSTER, x, 0, z));

            // Close to the old odds: pick a number up to the column's cave count,
            // then count down through the caves the biome allows. The old
            // countdown also skipped wet caves and geodes, but those depend on
            // what other chunks placed, so they aren't counted out here.
            int countdown = rand.nextInt(pairs.size());
            CoordPair chosen = null;
            for (CoordPair pair : pairs) {
                if (pair.x() > maxHeightForCaves) {
                    continue;
                }
                if (countdown == 0) {
                    // Deep floors are always decorated by the deep cave populator
                    if (pair.z() >= deepFloor) {
                        chosen = pair;
                    }
                    break;
                }
                countdown--;
            }
            if (chosen == null) {
                continue;
            }
            if (ChinaCaveCity.isInCavern(tw, x, ClusterSpawn.centerY(chosen), z)) {
                continue;
            }
            long popSeed = rand.nextLong();
            CaveClusterRegistry type = entry.getValue();
            AbstractCaveClusterPopulator biomePop = type.getPopulator(new Random(popSeed));
            // Fluid clusters have no biome, so their spread is only worked out
            // when the cluster is decorated
            List<RegionColumn> region = type == CaveClusterRegistry.FLUID
                                        ? List.of()
                                        : AbstractCaveClusterPopulator.computeRegion(tw,
                                                x,
                                                ClusterSpawn.centerY(chosen),
                                                z,
                                                biomePop.getRadius()
                                        );
            Map<CoordPair, RegionColumn> regionByColumn = new HashMap<>();
            for (RegionColumn column : region) {
                regionByColumn.put(new CoordPair(column.x(), column.z()), column);
            }
            spawns.add(new ClusterSpawn(x, z, chosen, type, popSeed, biomePop, region, regionByColumn));
        }
        return spawns;
    }

    private static @NotNull HashMap<CoordPair, CaveClusterRegistry> calculateClusterLocations(@NotNull TerraformWorld tw,
                                                                                              int chunkX,
                                                                                              int chunkZ)
    {
        HashMap<CoordPair, CaveClusterRegistry> locs = new LinkedHashMap<>();
        //Don't waste compute if caves don't exist
        if(!TConfig.areCavesEnabled()) return locs;

        // Decides which cluster wins when two land on the same spot
        Random rand = new Random(GenerationRandom.seedFor(tw, GenerationRandom.CAVE_CLUSTER, chunkX, 1, chunkZ));
        for (CaveClusterRegistry type : CaveClusterRegistry.values()) {
            CoordPair[] positions = getClusterPositions(tw, type, chunkX, chunkZ);
            for (CoordPair pos : positions) {
                if (locs.containsKey(pos))
                // give a chance to replace the old one
                {
                    if (rand.nextBoolean()) {
                        continue;
                    }
                }

                locs.put(pos, type);
            }

        }

        return locs;
    }

    /**
     * Like getCaveCeilFloors, but works the caves out from the terrain's carve
     * checks instead of a chunk's cached cave map, so it works for any column
     * whether its chunk is cached or not.
     */
    public static @NotNull List<CoordPair> getTerrainCaveCeilFloors(@NotNull TerraformWorld tw, int x, int z, int minimumHeight) {
        ChunkCache cache = TerraformGenerator.getCache(tw, x >> 4, z >> 4);
        double height = HeightMap.getPreciseHeight(tw, x, z);
        float seaFilter = TerraformGenerator.caveSeaFilter(tw, x, z, height, cache);
        // Lowered through any cave open to the sky, like generateNoise does to
        // the transformed height. Worked out here instead of read from the
        // cache, which another thread may still be filling in.
        int top = (int) height;
        while (top > TerraformGeneratorPlugin.injector.getMinY()
               && !TerraformGenerator.isCaveSolid(tw, x, top, z, height, seaFilter, cache))
        {
            top--;
        }
        final int INVAL = TerraformGeneratorPlugin.injector.getMinY() - 1;
        int[] pair = {INVAL, INVAL};
        List<CoordPair> list = new ArrayList<>();
        for (int ny = top - 1; ny > TerraformGeneratorPlugin.injector.getMinY(); ny--) {
            if (TerraformGenerator.isCaveSolid(tw, x, ny, z, height, seaFilter, cache)) {
                pair[1] = ny;
                if (pair[0] - pair[1] >= minimumHeight) {
                    list.add(new CoordPair(pair[0], pair[1]));
                }
                pair[0] = INVAL;
                pair[1] = INVAL;
            }
            else if (pair[0] == INVAL) {
                pair[0] = ny;
            }
        }
        return list;
    }

    /**
     * Uses the ChunkCache's optimised boolean holder
     */
    public static @NotNull Collection<CoordPair> getCaveCeilFloors(PopulatorDataAbstract data,
                                                                   int x,
                                                                   int z,
                                                                   int minimumHeight,
                                                                   ChunkCache cache)
    {
        int y = cache.getTransformedHeight(x&0xF, z&0xF);
        final int INVAL = TerraformGeneratorPlugin.injector.getMinY() - 1;
        int[] pair = {INVAL, INVAL};
        List<CoordPair> list = new ArrayList<>();
        // Subtract one as the first cave floor cannot be the surface
        for (int ny = y - 1; ny > TerraformGeneratorPlugin.injector.getMinY(); ny--) {
            //Material type = data.getType(x, ny, z); //maybe the rocks are the friends we make along the way
            if (cache.isSolid(x&0xf,ny,z&0xf)) {
                pair[1] = ny;
                if (pair[0] - pair[1] >= minimumHeight) {
                    list.add(new CoordPair(pair[0],pair[1]));
                }
                pair[0] = INVAL;
                pair[1] = INVAL;
            }
            else if (pair[0] == INVAL) {
                pair[0] = ny;
            }
        }

        return list;
    }

    /**
     * @return where clusters of this type can be in this chunk
     */
    public static CoordPair @NotNull [] getClusterPositions(@NotNull TerraformWorld tw,
                                                            @NotNull CaveClusterRegistry type,
                                                            int chunkX,
                                                            int chunkZ)
    {
        // The seed must be the same in every chunk, or chunks would disagree
        // on where a cluster is moved to
        return GenUtils.vectorRandomObjectPositions(tw.getHashedRand(0, type.getHashSeed(), 0).nextInt(9999999),
                chunkX,
                chunkZ,
                type.getSeparation(),
                type.getPertub() * type.getSeparation()
        );
    }
}

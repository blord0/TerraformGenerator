package org.terraform.utils.noise;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.data.TerraformWorld;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * To help handle noise object caching throughout the entire plugin.
 * No more stupid hashmap caches all over the place.
 */
public class NoiseCacheHandler {

    // Removed google's cache from this as it was a bottleneck in rapid reads
    // in the noise generation phase. Since FastNoise is small, and the
    // set of storable things is bounded by this enum, there's
    // no reason to use a complex cache that frees things lazily - just store
    // everything and leave it there until the world is unloaded.
    // Each thread keeps its own noise objects, in arrays indexed by entry, so a
    // lookup is a thread local read and an array index instead of a hash lookup.
    private static final ThreadLocal<ThreadNoiseCache> NOISE_CACHE = ThreadLocal.withInitial(ThreadNoiseCache::new);
    private static final int ENTRY_COUNT = NoiseCacheEntry.values().length;

    // Flushes have to reach every thread's cache, but those caches are not
    // thread safe, so a flush only records the world and bumps the epoch.
    // Each thread drops flushed worlds itself on its next lookup.
    private static final AtomicInteger FLUSH_EPOCH = new AtomicInteger();
    private static final ConcurrentHashMap<TerraformWorld, Integer> FLUSHED_AT = new ConcurrentHashMap<>();

    public static void flushNoiseCaches(TerraformWorld tw){
        FLUSHED_AT.put(tw, FLUSH_EPOCH.incrementAndGet());
        NOISE_CACHE.get().remove(tw);
    }

    public static @NotNull FastNoise getNoise(TerraformWorld world,
                                              NoiseCacheEntry entry,
                                              @NotNull Function<TerraformWorld, FastNoise> noiseFunction)
    {
        FastNoise[] noises = NOISE_CACHE.get().forWorld(world);
        FastNoise noise = noises[entry.ordinal()];
        if (noise == null) {
            noise = noiseFunction.apply(world);
            noises[entry.ordinal()] = noise;
        }
        return noise;

    }

    /**
     * One thread's noise objects. Worlds are told apart by identity, the same
     * way the old (world, entry) record keys compared them.
     */
    private static final class ThreadNoiseCache {
        private final IdentityHashMap<TerraformWorld, FastNoise[]> byWorld = new IdentityHashMap<>();
        private @Nullable TerraformWorld lastWorld;
        private FastNoise @Nullable [] lastNoises;
        private int seenEpoch;

        FastNoise[] forWorld(TerraformWorld world) {
            int epoch = FLUSH_EPOCH.get();
            if (epoch != seenEpoch) {
                dropFlushedWorlds(epoch);
            }
            if (world == lastWorld && lastNoises != null) {
                return lastNoises;
            }
            FastNoise[] noises = byWorld.computeIfAbsent(world, w -> new FastNoise[ENTRY_COUNT]);
            lastWorld = world;
            lastNoises = noises;
            return noises;
        }

        /** Drops every world flushed since this thread last looked. */
        private void dropFlushedWorlds(int epoch) {
            for (Map.Entry<TerraformWorld, Integer> flushed : FLUSHED_AT.entrySet()) {
                if (flushed.getValue() > seenEpoch) {
                    remove(flushed.getKey());
                }
            }
            seenEpoch = epoch;
        }

        void remove(TerraformWorld world) {
            byWorld.remove(world);
            if (world == lastWorld) {
                lastWorld = null;
                lastNoises = null;
            }
        }
    }

    public enum NoiseCacheEntry {
        TW_TEMPERATURE,
        TW_MOISTURE,
        TW_OCEANIC,
        TW_MOUNTAINOUS,

        CARVER_STANDARD,

        HEIGHTMAP_CORE,
        HEIGHTMAP_RIVER,
        // HEIGHTMAP_MOUNTAINOUS,
        HEIGHTMAP_ATTRITION,

        BIOME_BEACH_HEIGHT,

        BIOME_MUDDYBOG_HEIGHTMAP,
        BIOME_BOGRIVER_NOISE,

        BIOME_BADLANDS_PLATEAU_DISTORTEDCIRCLE,
        BIOME_BADLANDS_PLATEAUNOISE,
        BIOME_BADLANDS_WALLNOISE,
        BIOME_BADLANDS_PLATEAUDETAILS,

        BIOME_PAINTEDHILLS_NOISE,
        BIOME_PAINTEDHILLS_ROCKS_NOISE,

        BIOME_DESERT_LUSH_RIVER,

        BIOME_BAMBOOFOREST_PATHNOISE,

        BIOME_GORGE_CLIFFNOISE,
        BIOME_GORGE_DETAILS,

        BIOME_ARCHEDCLIFFS_PLATFORMNOISE,
        BIOME_ARCHEDCLIFFS_PILLARNOISE,

        BIOME_ERODEDPLAINS_CLIFFNOISE,
        BIOME_ERODEDPLAINS_DETAILS,

        BIOME_PETRIFIEDCLIFFS_CLIFFNOISE,
        BIOME_PETRIFIEDCLIFFS_INNERNOISE,

        BIOME_MUSHROOMISLAND_CIRCLE,
        BIOME_LAKE_CIRCLE,

        BIOME_FOREST_PATHNOISE,

        BIOME_TAIGA_BERRY_BUSHNOISE,

        BIOME_JUNGLE_GROUNDWOOD,
        BIOME_JUNGLE_GROUNDLEAVES,
        BIOME_JUNGLE_LILYPADS,

        BIOME_DESERT_DUNENOISE,

        BIOME_BADLANDS_CANYON_NOISE,

        BIOME_SWAMP_MUDNOISE,

        BIOME_CAVE_LUSH_THRESHNOISE,
        BIOME_CAVE_SULFUR_THRESHNOISE,
        BIOME_CAVE_BLUESHROOM_DETAILNOISE,
        BIOME_CAVE_BLUESHROOM_PATCHNOISE,
        BIOME_CAVECLUSTER_CIRCLENOISE,
        BIOME_SULFURCAVE_BLOCKNOISE,
        BIOME_SULFURCAVE_POOLNOISE,

        BIOME_JAGGED_PEAKSNOISE,

        BIOME_SHATTERED_SAVANNANOISE,
        BIOME_SHATTERED_Y_SAVANNANOISE,

        CAVE_FLUID_NOISE,
        CAVE_CHEESE_NOISE,
        CAVE_SPAGHETTI_NOISE,
        CAVE_SPAGHETTI_NOISE_2,
        CAVE_XRAVINE_NOISE,
        CAVE_XRAVINE_DETAILS,
        CAVE_YBARRIER_NOISE,
        CHINA_CAVE_CITY_DOME_NOISE,

        STRUCTURE_LARGECAVE_CARVER,

        STRUCTURE_LARGECAVE_RAISEDGROUNDNOISE,

        STRUCTURE_PYRAMID_BASEELEVATOR,
        STRUCTURE_PYRAMID_BASEFUZZER,

        STRUCTURE_ANCIENTCITY_RUINS,
        STRUCTURE_ANCIENTCITY_HOLE,

        STRUCTURE_ANIMALFARM_FIELDNOISE,
        STRUCTURE_ANIMALFARM_RADIUSNOISE,

        STRUCTURE_RUINEDPORTAL_FISSURES,

        GENUTILS_RANDOMOBJ_NOISE,

        FRACTALTREES_LEAVES_NOISE,
        FRACTALTREES_BASE_NOISE,
        NEWFRACTALTREES_BASE_NOISE
    }



}

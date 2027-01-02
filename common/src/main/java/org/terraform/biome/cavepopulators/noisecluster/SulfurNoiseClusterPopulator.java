package org.terraform.biome.cavepopulators.noisecluster;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.data.CoordPair;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.NoiseCacheHandler;
import org.terraform.utils.version.V_26_2;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class SulfurNoiseClusterPopulator extends AbstractNoiseClusterPopulator{

    private static final Material[] BLOCKS = new Material[]{
            V_26_2.SULFUR,
            Material.GRANITE, //Boundary block
            V_26_2.CINNABAR
    };
    // Blocks between the heights canSpawnBetween checks
    private static final int CHECK_STEP = 8;
    // Simplex noise can't change faster than this per unit of distance
    private static final float MAX_NOISE_SLOPE = 30f;
    // Smaller pools than this look like puddles
    private static final int MIN_POOL_SIZE = 5;
    // Higher means fewer and smaller pools
    private static final float POOL_THRESHOLD = -0.3f;

    @Override
    public boolean canSpawnCluster(TerraformWorld tw, int x, int y, int z) {
        return isSulfur(tw, x, y, z);
    }

    public static boolean isSulfur(@NotNull TerraformWorld tw, int x, int y, int z) {
        return getThresholdNoise(tw).GetNoise(x, y, z) > TConfig.c.BIOME_CAVE_SULFUR_THRESHOLD;
    }

    /**
     * A quick check that skips most of the heights in between
     *
     * @return false if {@link #canSpawnCluster} is false for every height in
     * this range. True only means that it could be true for some.
     */
    static boolean canSpawnBetween(@NotNull TerraformWorld tw, int x, int z, int minY, int maxY) {
        FastNoise noise = getThresholdNoise(tw);
        // How much higher the noise can get between the heights that are checked
        float margin = CHECK_STEP / 2f * TConfig.c.BIOME_CAVE_SULFUR_FREQUENCY * MAX_NOISE_SLOPE + 0.02f;
        for (int y = minY; y < maxY + CHECK_STEP; y += CHECK_STEP) {
            if (noise.GetNoise(x, y, z) > TConfig.c.BIOME_CAVE_SULFUR_THRESHOLD - margin) {
                return true;
            }
        }
        return false;
    }

    private static @NotNull FastNoise getThresholdNoise(@NotNull TerraformWorld tw) {
        return NoiseCacheHandler.getNoise(tw, NoiseCacheHandler.NoiseCacheEntry.BIOME_CAVE_SULFUR_THRESHNOISE, world -> {
            FastNoise n = new FastNoise((int) (tw.getSeed() ^ 183127902));
            n.SetNoiseType(FastNoise.NoiseType.Simplex);
            n.SetFrequency(TConfig.c.BIOME_CAVE_SULFUR_FREQUENCY);

            return n;
        });
    }

    @Override
    public void populate(@NotNull TerraformWorld tw,
                        @NotNull Random random,
                        @NotNull SimpleBlock ceil,
                        @NotNull SimpleBlock floor)
    {

        // =========================
        // Upper decorations
        // =========================

        int caveHeight = ceil.getY() - floor.getY();

        //Cheap out and do 2D noise. We will see if that's noticeable in-game
        var noiseGen = NoiseCacheHandler.getNoise(tw,
                NoiseCacheHandler.NoiseCacheEntry.BIOME_SULFURCAVE_BLOCKNOISE,
                (world)->{
                    FastNoise n = new FastNoise((int) (world.getSeed() ^ 718904164));
                    n.SetNoiseType(FastNoise.NoiseType.Simplex);
                    n.SetFrequency(0.06f);
                    return n;
                });
        int blockIdx = clampNoise(noiseGen.GetNoise(floor.getX(),floor.getY(),floor.getZ())); //cinnabar


        // All ceiling is sulfur
        ceil.setType(BLOCKS[blockIdx]);

        // Stalactites
        if (blockIdx == 0 //Only when base block is sulfur
            && GenUtils.chance(random, 1, 7)) {
            int h = Math.clamp(caveHeight / 4,1,4);
            V_26_2.downLPointedSulfurSpike(GenUtils.randInt(1, h), ceil.getDown());
        }

        // =========================
        // Lower decorations
        // =========================

        // Floor is sulfur
        floor.setType(BLOCKS[blockIdx]);

        // Stalagmites
        if (blockIdx == 0 //Only when base block is sulfur
            && GenUtils.chance(random, 1, 7)) {
            int h = Math.clamp(caveHeight / 4,1,4);
            V_26_2.upLPointedSulfurSpike(GenUtils.randInt(1, h), floor.getUp());
        }else
            placePool(tw, random, floor); //sulfur pools



        //=========================
        // Wall Decorations
        //=========================
        SimpleBlock target = floor.getUp();
        while (target.getY() != ceil.getY()) {
            // Line the walls with the decoration block
            for (BlockFace face : BlockUtils.directBlockFaces) {
                SimpleBlock rel = target.getRelative(face);

                if (BlockUtils.isStoneLike(rel.getType())) {
                    rel.setType(BLOCKS[clampNoise(noiseGen.GetNoise(rel.getX(),rel.getY(),rel.getZ()))]);
                }
            }
            target = target.getUp();
        }
    }

    /**
     *
     * @return 0 for +ve noise, 1 for noise close to 0, 2 for negative noise
     */
    private int clampNoise(float noise){
        int blockIdx = 1;
        if(noise >= 0.07) blockIdx = 0; //sulfur
        else if(noise <= -0.07) blockIdx = 2; //cinnabar
        return blockIdx;
    }

    /**
     * Turns the floor of this column into water if it's part of a pool.
     * <br>
     * Where pools go only depends on the seed and the terrain, and a column
     * never changes its neighbours, so pools fit together across chunk borders
     * whichever chunk is decorated first.
     */
    private void placePool(@NotNull TerraformWorld tw, @NotNull Random random, @NotNull SimpleBlock floor) {
        if (!isPool(tw, floor.getX(), floor.getY(), floor.getZ())) {
            return;
        }
        // Something other than terrain, like a structure, could be here by now.
        // Neighbouring columns may be part of the same pool already.
        if (!floor.getDown().isSolid() || !floor.getUp().isAir()) {
            return;
        }
        for (BlockFace face : BlockUtils.directBlockFaces) {
            SimpleBlock rel = floor.getRelative(face);
            if (!rel.isSolid() && rel.getType() != Material.WATER) {
                return;
            }
        }
        if (GenUtils.chance(random, 1, 5)) {
            floor.getDown().setBlockData(V_26_2.WET_POTENT_SULFUR);
        }
        else {
            floor.getDown().setType(V_26_2.SULFUR);
        }
        floor.setType(Material.WATER);
    }

    /**
     * @return whether this block is in a big enough group of connected blocks
     * that can all be water
     */
    private static boolean isPool(@NotNull TerraformWorld tw, int x, int y, int z) {
        CaveMap caves = new CaveMap(tw);
        FastNoise noise = NoiseCacheHandler.getNoise(tw,
                NoiseCacheHandler.NoiseCacheEntry.BIOME_SULFURCAVE_POOLNOISE,
                world -> {
                    FastNoise n = new FastNoise((int) (world.getSeed() ^ 420915733));
                    n.SetNoiseType(FastNoise.NoiseType.Simplex);
                    n.SetFrequency(0.1f);
                    return n;
                });
        if (!canBePool(caves, noise, x, y, z)) {
            return false;
        }
        Set<CoordPair> seen = new HashSet<>();
        Deque<CoordPair> queue = new ArrayDeque<>();
        CoordPair start = new CoordPair(x, z);
        seen.add(start);
        queue.add(start);
        int size = 0;
        while (!queue.isEmpty()) {
            CoordPair column = queue.poll();
            if (++size >= MIN_POOL_SIZE) {
                return true;
            }
            for (BlockFace face : BlockUtils.directBlockFaces) {
                CoordPair next = new CoordPair(column.x() + face.getModX(), column.z() + face.getModZ());
                if (seen.add(next) && canBePool(caves, noise, next.x(), y, next.z())) {
                    queue.add(next);
                }
            }
        }
        return false;
    }

    /**
     * @return whether the terrain here is a cave floor that would hold water,
     * and the noise wants a pool
     */
    private static boolean canBePool(@NotNull CaveMap caves, @NotNull FastNoise noise, int x, int y, int z) {
        return noise.GetNoise(x, y, z) > POOL_THRESHOLD
               && caves.isSolid(x, y, z)
               && !caves.isSolid(x, y + 1, z)
               && caves.isSolid(x, y - 1, z)
               && caves.isSolid(x + 1, y, z)
               && caves.isSolid(x - 1, y, z)
               && caves.isSolid(x, y, z + 1)
               && caves.isSolid(x, y, z - 1);
    }

    /**
     * The terrain's caves around one column, without anything placed later.
     * Remembers the last chunk, as most checks are for the same one.
     */
    private static final class CaveMap {
        private final @NotNull TerraformWorld tw;
        private int chunkX;
        private int chunkZ;
        private @Nullable ChunkCache cache;

        private CaveMap(@NotNull TerraformWorld tw) {
            this.tw = tw;
        }

        boolean isSolid(int x, int y, int z) {
            if (cache == null || x >> 4 != chunkX || z >> 4 != chunkZ) {
                chunkX = x >> 4;
                chunkZ = z >> 4;
                cache = TerraformGenerator.getCache(tw, chunkX, chunkZ);
                TerraformGenerator.ensureCaveSolids(tw, chunkX, chunkZ, cache);
            }
            return cache.isSolid(x & 0xF, y, z & 0xF);
        }
    }

    @Override
    public void applyBiome(@NotNull PopulatorDataICABiomeWriterAbstract data, int x, int floorY, int ceilY, int z) {
        for (int y = floorY; y < ceilY; y++) {
            data.setBiome(x, y, z, V_26_2.SULFUR_CAVES);
        }
    }
}

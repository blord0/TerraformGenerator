package org.terraform.biome.cavepopulators.cluster;

import org.jetbrains.annotations.NotNull;
import org.terraform.main.config.TConfig;
import org.terraform.utils.GenUtils;

import java.util.Random;

public enum CaveClusterRegistry {
    DRIPSTONE(5902907,
            TConfig.c.BIOME_CAVE_DRIPSTONECLUSTER_SEPARATION,
            (float)TConfig.c.BIOME_CAVE_DRIPSTONECLUSTER_MAXPERTUB
    ),
    CRYSTALLINE(4427781,
            TConfig.c.BIOME_CAVE_CRYSTALLINECLUSTER_SEPARATION,
            (float)TConfig.c.BIOME_CAVE_CRYSTALLINECLUSTER_MAXPERTUB
    ),
//    SULFUR(8927342,
//            TConfig.c.BIOME_CAVE_SULFURCLUSTER_SEPARATION,
//            (float)TConfig.c.BIOME_CAVE_SULFURCLUSTER_MAXPERTUB
//    ),
    FLUID(79183628, 40, 0.2f),
    ;

    final int hashSeed;
    final int separation;
    final float pertub;

    CaveClusterRegistry(int hashSeed, int separation, float pertub) {
        this.hashSeed = hashSeed;
        this.separation = separation;
        this.pertub = pertub;
    }

    public @NotNull AbstractCaveClusterPopulator getPopulator(@NotNull Random random) {
        return switch (this) {
            case DRIPSTONE -> {
                int size = GenUtils.randInt(random,
                        TConfig.c.BIOME_CAVE_DRIPSTONECLUSTER_MINSIZE,
                        TConfig.c.BIOME_CAVE_DRIPSTONECLUSTER_MAXSIZE
                );
                yield rollVariant(random, TConfig.c.BIOME_CAVE_SCULK_DRIPSTONE_REPLACE_CHANCE)
                      ? new SculkDripstoneCavePopulator(size)
                      : new DripstoneClusterCavePopulator(size);
            }
            case CRYSTALLINE -> {
                int size = GenUtils.randInt(random,
                        TConfig.c.BIOME_CAVE_CRYSTALLINECLUSTER_MINSIZE,
                        TConfig.c.BIOME_CAVE_CRYSTALLINECLUSTER_MAXSIZE
                );
                yield rollVariant(random, TConfig.c.BIOME_CAVE_AMETHYST_REPLACE_CHANCE)
                      ? new AmethystGeodeCavePopulator(size)
                      : new CrystallineClusterCavePopulator(size);
            }
            case FLUID -> new CaveFluidClusterPopulator(GenUtils.randInt(random,
                    TConfig.c.BIOME_CAVE_FLUIDCLUSTER_MINSIZE,
                    TConfig.c.BIOME_CAVE_FLUIDCLUSTER_MAXSIZE
            ));
        };

    }

    /**
     * Rolls for a rare variant of a cluster. The random is this cluster's own
     * and nothing reads it after the size, so this draw can't move anything
     * else. With the chance at 0 nothing is drawn at all.
     */
    private static boolean rollVariant(@NotNull Random random, double chance) {
        return chance > 0 && random.nextDouble() < chance;
    }

        public int getHashSeed() {
        return hashSeed;
    }

    public int getSeparation() {
        return separation;
    }

    public float getPertub() {
        return pertub;
    }
}

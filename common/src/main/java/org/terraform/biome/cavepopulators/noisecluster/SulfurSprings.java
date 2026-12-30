package org.terraform.biome.cavepopulators.noisecluster;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.cavepopulators.MasterCavePopulatorDistributor;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.CoordPair;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.structure.StructureBufferDistanceHandler;
import org.terraform.utils.GenUtils;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.version.V_26_2;
import org.terraform.utils.version.Version;

import java.util.Random;

/**
 * Sulfur springs on the surface above sulfur caves.
 * <br><br>
 * These are part of the terrain, not the decorations. A spring often crosses
 * chunk borders, and as a decoration it would mix with trees and plants
 * differently depending on which chunk was decorated first. Every chunk carves
 * its own share of all springs that reach it, using only the seed and the
 * terrain, so the shares always fit together.
 */
public final class SulfurSprings {

    // How far a spring reaches from its centre, in blocks along x and z
    private static final int RADIUS = 7;

    // Steeper ground than this gets no spring
    private static final int MAX_HEIGHT_DIFFERENCE = 13;

    private SulfurSprings() {
    }

    /**
     * Carves the parts of nearby springs that are inside this chunk. Call it
     * when the rest of the chunk's terrain is done.
     */
    public static void carve(@NotNull TerraformWorld tw, int chunkX, int chunkZ, @NotNull ChunkData chunkData) {
        if (!Version.VERSION.isAtLeast(Version.v26_2)
            || !TConfig.areCavesEnabled()
            || !TConfig.c.FEATURE_CAVEDECORATORS_ENABLED)
        {
            return;
        }
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        for (int x = startX - RADIUS; x < startX + 16 + RADIUS; x++) {
            for (int z = startZ - RADIUS; z < startZ + 16 + RADIUS; z++) {
                // The rolls are by far the cheapest checks, so they go first
                if (roll(tw, x, z) < TConfig.c.BIOME_CAVE_SULFUR_SPRING_CHANCE
                    && isLowestRollNearby(tw, x, z)
                    && canSpawn(tw, x, z))
                {
                    carveSpring(tw, x, z, chunkX, chunkZ, chunkData);
                }
            }
        }
    }

    /**
     * @return a number from 0 to 1 for this column, the same whichever chunk asks
     */
    private static double roll(@NotNull TerraformWorld tw, int x, int z) {
        long seed = GenerationRandom.seedFor(tw, GenerationRandom.SULFUR_SPRING, x, 0, z);
        return (seed >>> 11) * 0x1.0p-53;
    }

    /**
     * Keeps springs from overlapping. Out of all columns close enough for their
     * springs to touch, only the one with the lowest roll can have one.
     */
    private static boolean isLowestRollNearby(@NotNull TerraformWorld tw, int x, int z) {
        double own = roll(tw, x, z);
        for (int nx = x - RADIUS * 2; nx <= x + RADIUS * 2; nx++) {
            for (int nz = z - RADIUS * 2; nz <= z + RADIUS * 2; nz++) {
                if ((nx != x || nz != z) && roll(tw, nx, nz) <= own) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean canSpawn(@NotNull TerraformWorld tw, int x, int z) {
        // Checked first, as heights can take a whole chunk's worth of work.
        // The ground also has to be dry.
        if (!isAboveSulfurCave(tw, x, z) || GenUtils.getTransformedHeight(tw, x, z) < TerraformGenerator.seaLevel) {
            return false;
        }
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        for (int nx = x - RADIUS; nx <= x + RADIUS; nx++) {
            for (int nz = z - RADIUS; nz <= z + RADIUS; nz++) {
                int y = GenUtils.getTransformedHeight(tw, nx, nz);
                lowest = Math.min(lowest, y);
                highest = Math.max(highest, y);
            }
        }
        return highest - lowest <= MAX_HEIGHT_DIFFERENCE
               // Leave room for structures, like trees do
               && StructureBufferDistanceHandler.canDecorateChunk(tw, x >> 4, z >> 4)[0];
    }

    /**
     * Picks caves the same way as {@link MasterCavePopulatorDistributor}
     */
    private static boolean isAboveSulfurCave(@NotNull TerraformWorld tw, int x, int z) {
        int maxHeightForCaves = tw.getBiomeBank(x, z).getHandler().getMaxHeightForCaves(tw, x, z);
        int deepFloor = TerraformGeneratorPlugin.injector.getMinY() + 32;
        for (CoordPair pair : MasterCavePopulatorDistributor.getTerrainCaveCeilFloors(tw, x, z, 4)) {
            if (pair.x() > maxHeightForCaves || pair.z() < deepFloor) {
                continue;
            }
            for (AbstractNoiseClusterPopulator pop : CaveNoiseClusterRegistry.initiateNoiseClusterPopulators()) {
                if (pop.canSpawnCluster(tw, x, pair.x(), z) || pop.canSpawnCluster(tw, x, pair.z(), z)) {
                    if (pop instanceof SulfurNoiseClusterPopulator) {
                        return true;
                    }
                    break;
                }
            }
        }
        return false;
    }

    /**
     * Goes over the whole spring in every chunk it touches, so they all draw
     * the same numbers, but only writes the blocks inside this chunk.
     */
    private static void carveSpring(@NotNull TerraformWorld tw,
                                    int coreX,
                                    int coreZ,
                                    int chunkX,
                                    int chunkZ,
                                    @NotNull ChunkData chunkData)
    {
        Random rand = new Random(GenerationRandom.seedFor(tw, GenerationRandom.SULFUR_SPRING, coreX, 1, coreZ));
        FastNoise noise = new FastNoise(rand.nextInt(89430234));
        noise.SetNoiseType(FastNoise.NoiseType.Simplex);
        noise.SetFrequency(0.09f);
        int waterDepth = 1 + rand.nextInt(2);
        int coreY = GenUtils.getTransformedHeight(tw, coreX, coreZ);

        int lowest = coreY;
        for (int nx = -RADIUS; nx <= RADIUS; nx++) {
            for (int nz = -RADIUS; nz <= RADIUS; nz++) {
                if (isInPatch(noise, coreX, coreZ, nx, nz)) {
                    lowest = Math.min(lowest, GenUtils.getTransformedHeight(tw, coreX + nx, coreZ + nz));
                }
            }
        }
        int waterY = lowest - 1;

        for (int nx = -RADIUS; nx <= RADIUS; nx++) {
            for (int nz = -RADIUS; nz <= RADIUS; nz++) {
                // Drawn for every column, used or not, to keep chunks in step
                int extraHeight = rand.nextInt(3);
                boolean isPotent = rand.nextInt(5) == 0;
                boolean hasSpike = rand.nextBoolean();
                int x = coreX + nx;
                int z = coreZ + nz;
                if (x >> 4 != chunkX || z >> 4 != chunkZ || !isInPatch(noise, coreX, coreZ, nx, nz)) {
                    continue;
                }
                int y = GenUtils.getTransformedHeight(tw, x, z);
                Column column = new Column(chunkData, x & 0xF, z & 0xF);
                double distSq = nx * nx + nz * nz + (y - coreY) * (y - coreY);
                if (distSq <= 9) { // The pool, open to the sky
                    // Two blocks above the ground too, to clear away the crust's plants
                    column.fill(waterY + waterDepth + 1, y + waterDepth + 1, Material.AIR);
                    column.fill(waterY, waterY + waterDepth, Material.WATER);
                    column.set(waterY - 1, isPotent ? V_26_2.WET_POTENT_SULFUR : V_26_2.SULFUR.createBlockData());
                }
                else if (distSq <= 18) { // The rim
                    int top = y + waterDepth + extraHeight;
                    column.fill(waterY, top, V_26_2.SULFUR);
                    if (hasSpike && TConfig.areDecorationsEnabled()) {
                        column.set(top + 1, V_26_2.sulfurSpikeTip());
                    }
                }
                else if (distSq <= 20) {
                    column.fill(waterY, y + waterDepth + extraHeight % 2, V_26_2.SULFUR);
                }
                else if (distSq <= 25) {
                    for (int by = waterY + 1; by <= y; by++) {
                        long pick = GenerationRandom.seedFor(tw, GenerationRandom.BLOCK_PICK, x, by, z);
                        column.fill(by, by, (pick & 1) == 0 ? Material.GRANITE : V_26_2.CINNABAR);
                    }
                }
                else {
                    column.fill(waterY + 1, y, Material.TUFF);
                }
            }
        }
    }

    private static boolean isInPatch(@NotNull FastNoise noise, int coreX, int coreZ, int nx, int nz) {
        return (nx * nx + nz * nz) / (double) (RADIUS * RADIUS) <= 1 + 0.7 * noise.GetNoise(coreX + nx, coreZ + nz);
    }

    private record Column(@NotNull ChunkData chunkData, int x, int z) {
        void set(int y, @NotNull BlockData data) {
            if (y > chunkData.getMinHeight() && y < chunkData.getMaxHeight()) {
                chunkData.setBlock(x, y, z, data);
            }
        }

        void fill(int fromY, int toY, @NotNull Material type) {
            BlockData data = type.createBlockData();
            for (int y = fromY; y <= toY; y++) {
                set(y, data);
            }
        }
    }
}

package org.terraform.biome.cavepopulators.noisecluster;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.cavepopulators.MasterCavePopulatorDistributor;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.chunkdata.ITfgChunkData;
import org.terraform.data.CoordPair;
import org.terraform.data.TWCoordPair;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.structure.StructureBufferDistanceHandler;
import org.terraform.utils.GenUtils;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.datastructs.ConcurrentLRUCache;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.version.V_26_2;
import org.terraform.utils.version.Version;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Sulfur springs on the surface above sulfur caves.
 * <br><br>
 * These are part of the terrain, not the decorations. A spring often crosses
 * chunk borders, and as a decoration it would mix with trees and plants
 * differently depending on which chunk was decorated first. Every chunk carves
 * its own share of all springs that reach it, using only the seed and the
 * terrain, so the shares always fit together.
 * <br><br>
 * Decorations go by the height the ground had before the spring, so they're
 * kept off it with {@link #getGuard}. Otherwise snowy biomes put snow in the air
 * above the pool.
 */
public final class SulfurSprings {

    // How far a spring reaches from its centre, in blocks along x and z
    private static final int RADIUS = 7;

    // Springs closer together than this would cut into each other
    private static final int SPACING = 13;

    // Steeper ground than this gets no spring
    private static final int MAX_HEIGHT_DIFFERENCE = 13;

    // Pool and rim, as a squared distance from the centre
    private static final int RIM_DISTANCE_SQUARED = 20;

    // Blocks above the old ground to keep clear over the pool and rim. The
    // rim's tallest spikes end 5 above it.
    private static final int CLEARANCE = 6;

    private static final ChunkSprings NO_SPRINGS = new ChunkSprings(List.of(), new int[0], new int[0]);

    /**
     * Worked out from the seed and terrain alone, so the chunk that carves a
     * spring and the chunks that decorate around it agree on where it is
     */
    private static final ConcurrentLRUCache<TWCoordPair, ChunkSprings> CHUNK_SPRINGS = new ConcurrentLRUCache<>(
            "sulfurSprings",
            512,
            9,
            key -> findSprings(key.tw(), key.x(), key.z())
    );

    /**
     * Every place in a chunk that's right for a spring, before
     * {@link #isAccepted} drops the ones too close to another. Kept because
     * all chunks around it need them too.
     */
    private static final ConcurrentLRUCache<TWCoordPair, List<Spring>> PLANNED_SPRINGS = new ConcurrentLRUCache<>(
            "plannedSulfurSprings",
            512,
            9,
            key -> planSprings(key.tw(), key.x(), key.z())
    );

    private SulfurSprings() {
    }

    private record Spring(double roll, int x, int y, int z, int waterY, int waterDepth, @NotNull FastNoise noise) {
        private boolean covers(int blockX, int blockZ) {
            int nx = blockX - x;
            int nz = blockZ - z;
            return Math.abs(nx) <= RADIUS
                   && Math.abs(nz) <= RADIUS
                   && (nx * nx + nz * nz) / (double) (RADIUS * RADIUS) <= 1 + 0.7 * noise.GetNoise(blockX, blockZ);
        }

        private int distanceSquared(int blockX, int blockY, int blockZ) {
            int nx = blockX - x;
            int ny = blockY - y;
            int nz = blockZ - z;
            return nx * nx + ny * ny + nz * nz;
        }
    }

    /**
     * The springs that reach into a chunk, and for each of its columns the
     * lowest and highest block that belongs to one. Lowest is above highest for
     * columns without a spring.
     */
    private record ChunkSprings(@NotNull List<Spring> springs, int @NotNull [] lowest, int @NotNull [] highest) {
    }

    /**
     * Tells which blocks belong to a spring
     */
    @FunctionalInterface
    public interface Guard {
        boolean isSpring(int x, int y, int z);
    }

    /**
     * @return a guard for all springs a chunk's decorations can reach, or null
     * if there are none
     */
    public static @Nullable Guard getGuard(@NotNull TerraformWorld tw, int chunkX, int chunkZ) {
        if (!isEnabled()) {
            return null;
        }
        ChunkSprings[] nearby = new ChunkSprings[9];
        boolean hasSpring = false;
        for (int nx = -1; nx <= 1; nx++) {
            for (int nz = -1; nz <= 1; nz++) {
                ChunkSprings chunk = CHUNK_SPRINGS.get(new TWCoordPair(tw, chunkX + nx, chunkZ + nz));
                nearby[(nx + 1) * 3 + nz + 1] = chunk;
                hasSpring |= !chunk.springs().isEmpty();
            }
        }
        if (!hasSpring) {
            return null;
        }
        return (x, y, z) -> {
            int nx = (x >> 4) - chunkX + 1;
            int nz = (z >> 4) - chunkZ + 1;
            if (nx < 0 || nx > 2 || nz < 0 || nz > 2) {
                return false;
            }
            ChunkSprings chunk = nearby[nx * 3 + nz];
            if (chunk.springs().isEmpty()) {
                return false;
            }
            int column = columnIndex(x, z);
            return y >= chunk.lowest()[column] && y <= chunk.highest()[column];
        };
    }

    /**
     * Carves the parts of nearby springs that are inside this chunk. Call it
     * when the rest of the chunk's terrain is done.
     */
    public static void carve(@NotNull TerraformWorld tw, int chunkX, int chunkZ, @NotNull ITfgChunkData chunkData) {
        if (!isEnabled()) {
            return;
        }
        for (Spring spring : CHUNK_SPRINGS.get(new TWCoordPair(tw, chunkX, chunkZ)).springs()) {
            carveSpring(tw, spring, chunkX, chunkZ, chunkData);
        }
    }

    private static boolean isEnabled() {
        return Version.VERSION.isAtLeast(Version.v26_2)
               && TConfig.areCavesEnabled()
               && TConfig.c.FEATURE_CAVEDECORATORS_ENABLED;
    }

    private static int columnIndex(int x, int z) {
        return (x & 0xF) + 16 * (z & 0xF);
    }

    private static @NotNull ChunkSprings findSprings(@NotNull TerraformWorld tw, int chunkX, int chunkZ) {
        int startX = chunkX << 4;
        int startZ = chunkZ << 4;
        List<Spring> springs = new ArrayList<>();
        Map<CoordPair, Boolean> known = new HashMap<>();
        for (Spring spring : plannedAround(tw, startX - RADIUS, startZ - RADIUS, startX + 15 + RADIUS, startZ + 15 + RADIUS)) {
            if (isAccepted(tw, spring, known)) {
                springs.add(spring);
            }
        }
        if (springs.isEmpty()) {
            return NO_SPRINGS;
        }
        // Every chunk has to carve them in the same order
        springs.sort(Comparator.comparingInt(Spring::x).thenComparingInt(Spring::z));

        int[] lowest = new int[256];
        int[] highest = new int[256];
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int column = columnIndex(x, z);
                lowest[column] = Integer.MAX_VALUE;
                highest[column] = Integer.MIN_VALUE;
                for (Spring spring : springs) {
                    if (!spring.covers(x, z)) {
                        continue;
                    }
                    int y = GenUtils.getTransformedHeight(tw, x, z);
                    // Snow and rocks are fine on the ground around the rim
                    int top = spring.distanceSquared(x, y, z) <= RIM_DISTANCE_SQUARED ? y + CLEARANCE : y;
                    lowest[column] = Math.min(lowest[column], spring.waterY() - 1);
                    highest[column] = Math.max(highest[column], top);
                }
            }
        }
        return new ChunkSprings(List.copyOf(springs), lowest, highest);
    }

    /**
     * @return a number from 0 to 1 for this column, the same whichever chunk asks
     */
    private static double roll(@NotNull TerraformWorld tw, int x, int z) {
        long seed = GenerationRandom.seedFor(tw, GenerationRandom.SULFUR_SPRING, x, 0, z);
        return (seed >>> 11) * 0x1.0p-53;
    }

    /**
     * Where springs would be too close together, the one with the lowest roll
     * wins. The others only lose to springs that are accepted themselves, so
     * this has to look at those the same way. Rolls only get lower, so that
     * always ends.
     *
     * @param known results so far, as nearby springs keep asking for the same ones
     */
    private static boolean isAccepted(@NotNull TerraformWorld tw,
                                      @NotNull Spring spring,
                                      @NotNull Map<CoordPair, Boolean> known)
    {
        CoordPair pos = new CoordPair(spring.x(), spring.z());
        Boolean result = known.get(pos);
        if (result != null) {
            return result;
        }
        List<Spring> rivals = new ArrayList<>();
        for (Spring other : plannedAround(tw, spring.x() - SPACING, spring.z() - SPACING, spring.x() + SPACING, spring.z() + SPACING)) {
            int nx = other.x() - spring.x();
            int nz = other.z() - spring.z();
            if (other.roll() < spring.roll() && nx * nx + nz * nz < SPACING * SPACING) {
                rivals.add(other);
            }
        }
        // Lowest first, as those are the most likely to be accepted
        rivals.sort(Comparator.comparingDouble(Spring::roll));
        result = true;
        for (Spring rival : rivals) {
            if (isAccepted(tw, rival, known)) {
                result = false;
                break;
            }
        }
        known.put(pos, result);
        return result;
    }

    /**
     * @return all planned springs centred in this area, including its edges
     */
    private static @NotNull List<Spring> plannedAround(@NotNull TerraformWorld tw, int minX, int minZ, int maxX, int maxZ) {
        List<Spring> found = new ArrayList<>();
        for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
            for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
                for (Spring spring : PLANNED_SPRINGS.get(new TWCoordPair(tw, chunkX, chunkZ))) {
                    if (spring.x() >= minX && spring.x() <= maxX && spring.z() >= minZ && spring.z() <= maxZ) {
                        found.add(spring);
                    }
                }
            }
        }
        return found;
    }

    private static @NotNull List<Spring> planSprings(@NotNull TerraformWorld tw, int chunkX, int chunkZ) {
        List<Spring> springs = new ArrayList<>();
        for (int x = chunkX << 4; x < (chunkX << 4) + 16; x++) {
            for (int z = chunkZ << 4; z < (chunkZ << 4) + 16; z++) {
                // The roll is by far the cheapest check, so it goes first
                double roll = roll(tw, x, z);
                if (roll < TConfig.c.BIOME_CAVE_SULFUR_SPRING_CHANCE) {
                    Spring spring = planSpring(tw, x, z, roll);
                    if (spring != null) {
                        springs.add(spring);
                    }
                }
            }
        }
        return List.copyOf(springs);
    }

    /**
     * @return the spring centred on this column, or null if the place isn't
     * right for one
     */
    private static @Nullable Spring planSpring(@NotNull TerraformWorld tw, int x, int z, double roll) {
        // Checked first, as heights can take a whole chunk's worth of work
        if (!isAboveSulfurCave(tw, x, z)) {
            return null;
        }
        int groundY = GenUtils.getTransformedHeight(tw, x, z);
        // The ground has to be dry, and leave room for structures, like trees do
        if (groundY < TerraformGenerator.seaLevel
            || !StructureBufferDistanceHandler.canDecorateChunk(tw, x >> 4, z >> 4)[0])
        {
            return null;
        }

        Random rand = new Random(GenerationRandom.seedFor(tw, GenerationRandom.SULFUR_SPRING, x, 1, z));
        FastNoise noise = new FastNoise(rand.nextInt(89430234));
        noise.SetNoiseType(FastNoise.NoiseType.Simplex);
        noise.SetFrequency(0.09f);
        int waterDepth = 1 + rand.nextInt(2);

        Spring shape = new Spring(roll, x, groundY, z, groundY, waterDepth, noise);
        int lowest = groundY;
        int highest = groundY;
        for (int nx = x - RADIUS; nx <= x + RADIUS; nx++) {
            for (int nz = z - RADIUS; nz <= z + RADIUS; nz++) {
                if (shape.covers(nx, nz)) {
                    int y = GenUtils.getTransformedHeight(tw, nx, nz);
                    lowest = Math.min(lowest, y);
                    highest = Math.max(highest, y);
                }
            }
        }
        if (highest - lowest > MAX_HEIGHT_DIFFERENCE) {
            return null;
        }
        return new Spring(roll, x, groundY, z, lowest - 1, waterDepth, noise);
    }

    /**
     * Picks caves the same way as {@link MasterCavePopulatorDistributor}
     */
    private static boolean isAboveSulfurCave(@NotNull TerraformWorld tw, int x, int z) {
        int maxHeightForCaves = tw.getBiomeBank(x, z).getHandler().getMaxHeightForCaves(tw, x, z);
        int deepFloor = TerraformGeneratorPlugin.injector.getMinY() + 32;
        // Finding the caves is slow, and most places have no sulfur at any height
        int highestCave = Math.min(maxHeightForCaves, (int) HeightMap.getPreciseHeight(tw, x, z));
        if (!SulfurNoiseClusterPopulator.canSpawnBetween(tw, x, z, deepFloor, highestCave)) {
            return false;
        }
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
                                    @NotNull Spring spring,
                                    int chunkX,
                                    int chunkZ,
                                    @NotNull ITfgChunkData chunkData)
    {
        Random rand = new Random(GenerationRandom.seedFor(tw, GenerationRandom.SULFUR_SPRING, spring.x(), 2, spring.z()));
        int waterY = spring.waterY();
        int waterDepth = spring.waterDepth();

        for (int nx = -RADIUS; nx <= RADIUS; nx++) {
            for (int nz = -RADIUS; nz <= RADIUS; nz++) {
                // Drawn for every column, used or not, to keep chunks in step
                int extraHeight = rand.nextInt(3);
                boolean isPotent = rand.nextInt(5) == 0;
                boolean hasSpike = rand.nextBoolean();
                int x = spring.x() + nx;
                int z = spring.z() + nz;
                if (x >> 4 != chunkX || z >> 4 != chunkZ || !spring.covers(x, z)) {
                    continue;
                }
                int y = GenUtils.getTransformedHeight(tw, x, z);
                Column column = new Column(chunkData, x & 0xF, z & 0xF);
                int distSq = spring.distanceSquared(x, y, z);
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
                else if (distSq <= RIM_DISTANCE_SQUARED) {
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

    private record Column(@NotNull ITfgChunkData chunkData, int x, int z) {
        void set(int y, @NotNull BlockData data) {
            if (y > TerraformGeneratorPlugin.injector.getMinY() && y < TerraformGeneratorPlugin.injector.getMaxY()) {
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

package org.terraform.biome.cavepopulators.cluster;

import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.cavepopulators.AbstractCavePopulator;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.data.CoordPair;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.NoiseCacheHandler;
import org.terraform.utils.noise.NoiseCacheHandler.NoiseCacheEntry;

import java.util.*;

public abstract class AbstractCaveClusterPopulator extends AbstractCavePopulator {

    private final float radius;
    // Starts null, but will be populated by the time oneUnit is called.
    protected SimpleBlock center;
    protected SimpleBlock lowestYCenter;

    public AbstractCaveClusterPopulator(float radius) {
        this.radius = radius;
    }

    /**
     * The noise that roughens the edge of every cluster's circle
     */
    public static @NotNull FastNoise getCircleNoise(@NotNull TerraformWorld tw) {
        return NoiseCacheHandler.getNoise(tw, NoiseCacheEntry.BIOME_CAVECLUSTER_CIRCLENOISE, world -> {
            FastNoise n = new FastNoise((int) (world.getSeed() * 11));
            n.SetNoiseType(FastNoise.NoiseType.Simplex);
            n.SetFrequency(0.09f);

            return n;
        });
    }

    /**
     * Whether a column is inside a cluster's rough circle. The same check the
     * cluster's spread uses.
     */
    public static boolean isInCircle(@NotNull FastNoise circleNoise, int centerX, int centerZ, float radius, int x, int z) {
        double equationResult = Math.pow(x - centerX, 2) / Math.pow(radius, 2)
                                + Math.pow(z - centerZ, 2) / Math.pow(radius, 2);
        return equationResult <= 1 + 0.7 * circleNoise.GetNoise(x, z);
    }

    public float getRadius() {
        return radius;
    }

    /**
     * Sets this cluster's cave biome in one column, from the solid floorY up
     * to (not including) the solid ceilY. Called by MasterCavePopulatorDistributor for the
     * populating chunk's own columns only, instead of from oneUnit, so a
     * cluster spreading into a neighbouring chunk doesn't write biomes there.
     * Clusters without a biome of their own leave this empty.
     */
    public void applyBiome(@NotNull PopulatorDataICABiomeWriterAbstract data, int x, int floorY, int ceilY, int z) {
    }

    /**
     *
     * @param ceil representing the ceiling
     * @param floor representing the floor
     * @param isBoundary is true when this x/z position is the edge of the cluster
     */
    protected abstract void oneUnit(TerraformWorld tw,
                                    Random random,
                                    SimpleBlock ceil,
                                    SimpleBlock floor,
                                    boolean isBoundary);

    /**
     * One column a cluster spreads into
     *
     * @param ceilY the solid ceiling above the cave
     * @param floorY the solid floor below it
     * @param boundary true when the column is on the edge of the cluster
     */
    public record RegionColumn(int x, int z, int ceilY, int floorY, boolean boundary) {}

    /**
     * Which columns a cluster centred here spreads into: a breadth-first
     * search from the centre through neighbouring columns that are inside the
     * cluster's rough circle and have a cave at the centre's height. It only
     * looks at the terrain's caves (not blocks other chunks may already have
     * placed), so it's the same whatever order chunks generate in, and the
     * cluster's blocks and biome cover exactly the same columns.
     *
     * @param centerY a y inside the centre column's cave
     */
    public static @NotNull List<RegionColumn> computeRegion(@NotNull TerraformWorld tw,
                                                            int centerX,
                                                            int centerY,
                                                            int centerZ,
                                                            float radius)
    {
        List<RegionColumn> region = new ArrayList<>();
        if (radius <= 0) {
            return region;
        }
        int[] centerCave = caveAround(tw, centerX, centerY, centerZ);
        if (centerCave == null) {
            return region;
        }
        FastNoise circleNoise = getCircleNoise(tw);

        Map<CoordPair, int[]> seen = new HashMap<>();
        Queue<CoordPair> queue = new ArrayDeque<>();
        CoordPair start = new CoordPair(centerX, centerZ);
        seen.put(start, centerCave);
        queue.add(start);
        while (!queue.isEmpty()) {
            CoordPair v = queue.remove();
            int[] cave = seen.get(v);
            boolean sawFailCondition = false;
            for (BlockFace face : BlockUtils.directBlockFaces) {
                CoordPair neighbour = new CoordPair(v.x() + face.getModX(), v.z() + face.getModZ());
                if (seen.containsKey(neighbour)) {
                    continue;
                }
                // Columns outside the circle make this one part of the edge
                if (!isInCircle(circleNoise, centerX, centerZ, radius, neighbour.x(), neighbour.z())) {
                    sawFailCondition = true;
                    continue;
                }
                int[] neighbourCave = caveAround(tw, neighbour.x(), centerY, neighbour.z());
                if (neighbourCave == null) {
                    continue;
                }
                seen.put(neighbour, neighbourCave);
                queue.add(neighbour);
            }
            region.add(new RegionColumn(v.x(), v.z(), cave[0], cave[1], sawFailCondition));
        }
        return region;
    }

    /**
     * The terrain cave a block is in, as {solid ceiling y, solid floor y},
     * looking up to 60 blocks each way. Null if the block is solid, or there
     * is no ceiling or floor within reach.
     */
    private static int @Nullable [] caveAround(@NotNull TerraformWorld tw, int x, int y, int z) {
        ChunkCache cache = TerraformGenerator.getCache(tw, x >> 4, z >> 4);
        double height = HeightMap.getPreciseHeight(tw, x, z);
        float seaFilter = TerraformGenerator.caveSeaFilter(tw, x, z, height, cache);
        if (TerraformGenerator.isCaveSolid(tw, x, y, z, height, seaFilter, cache)) {
            return null;
        }
        int minY = TerraformGeneratorPlugin.injector.getMinY();
        Integer floorY = null;
        for (int ny = y - 1; ny >= Math.max(minY, y - 60); ny--) {
            if (TerraformGenerator.isCaveSolid(tw, x, ny, z, height, seaFilter, cache)) {
                floorY = ny;
                break;
            }
        }
        Integer ceilY = null;
        for (int ny = y + 1; ny <= y + 60; ny++) {
            if (TerraformGenerator.isCaveSolid(tw, x, ny, z, height, seaFilter, cache)) {
                ceilY = ny;
                break;
            }
        }
        if (floorY == null || ceilY == null) {
            return null;
        }
        return new int[] {ceilY, floorY};
    }

    /**
     * @param random unused, every column gets its own seeded Random instead
     */
    @Override
    public void populate(TerraformWorld tw, Random random, @NotNull SimpleBlock ceil, @NotNull SimpleBlock floor) {
        if (this.radius <= 0) {
            return;
        }
        int centerY = (ceil.getY() + floor.getY()) / 2;
        populateRegion(tw,
                ceil.getPopData(),
                ceil.getX(),
                centerY,
                ceil.getZ(),
                computeRegion(tw, ceil.getX(), centerY, ceil.getZ(), radius)
        );
    }

    /**
     * Decorates a region already worked out by {@link #computeRegion} with
     * this cluster's radius and centre, so it isn't worked out twice
     */
    public void populateRegion(@NotNull TerraformWorld tw,
                               @NotNull PopulatorDataAbstract data,
                               int centerX,
                               int centerY,
                               int centerZ,
                               @NotNull List<RegionColumn> region)
    {
        if (this.radius <= 0) {
            return;
        }
        center = new SimpleBlock(data, centerX, centerY, centerZ);

        int lowest = center.getY();
        for (RegionColumn column : region) {
            lowest = Math.min(column.floorY(), lowest);
        }
        lowestYCenter = center.getAtY(lowest);

        for (RegionColumn column : region) {
            SimpleBlock unitCeil = new SimpleBlock(data, column.x(), column.ceilY(), column.z());
            SimpleBlock unitFloor = new SimpleBlock(data, column.x(), column.floorY(), column.z());

            // Late fluid checks
            if (BlockUtils.fluids.contains(unitFloor.getAtY(lowest + 1).getType())) {
                continue;
            }
            // Each column gets its own numbers, so a column that is skipped or
            // decorated differently doesn't change the ones after it
            Random previous = GenerationRandom.enter(tw,
                    GenerationRandom.CLUSTER_UNIT,
                    column.x(),
                    center.getY(),
                    column.z()
            );
            try {
                oneUnit(tw,
                        GenerationRandom.explicitRandom(tw,
                                GenerationRandom.CLUSTER_UNIT,
                                column.x(),
                                center.getY(),
                                column.z()
                        ),
                        unitCeil,
                        unitFloor,
                        column.boundary()
                );
            }
            finally {
                GenerationRandom.exit(previous);
            }
        }
    }
}

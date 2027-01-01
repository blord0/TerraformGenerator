package org.terraformnether.decor;

import org.bukkit.block.data.BlockData;
import org.bukkit.generator.ChunkGenerator.ChunkData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.datastructs.ConcurrentLRUCache;
import org.terraformnether.NetherConfig;
import org.terraformnether.NetherTerrain;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Random;

/**
 * Decides which large features start in each chunk. A chunk places its share of everything that
 * starts nearby, so features fit together no matter which chunk is generated first.
 */
public final class FeaturePlanner {

    /** How far features can reach from where they start. */
    public static final int REACH = 32;

    private static final int CHUNKS_AROUND = REACH >> 4;
    private static final int ATTEMPTS = 7;
    private static final int CACHED_CHUNKS = 512;
    /** Giant fungi with floors at least this far apart can't touch, even right above each other. */
    private static final int GIANT_HEIGHT = 26;
    /** How far from a giant fungus its twins stand, from stem to stem. Their caps overlap. */
    private static final int GIANT_TWIN_MIN = 13;
    private static final int GIANT_TWIN_MAX = 18;
    /** The same for fossils. */
    private static final int FOSSIL_TWIN_MIN = 4;
    private static final int FOSSIL_TWIN_MAX = 8;
    /** Only a safety limit. Each twin more is rarer than the last. */
    private static final int MOST_TWINS = 8;

    /** Fossils with floors at least this far apart can't touch. */
    private static final int FOSSIL_HEIGHT = 14;
    /** Only the longest fossils, 22 blocks, can still touch at this distance. */
    private static final int FOSSIL_DISTANCE = 20;

    private static final int PLANNED_MARGIN = 8;
    private static final int PLANNED_SIZE = 16 + 2 * PLANNED_MARGIN;

    /** A place where a giant fungus or a fossil could be. */
    private record SpacedSpot(Spot spot, double roll, boolean fungus) {
    }

    private final NetherTerrain terrain;
    private final TerraformWorld tw;
    private final ConcurrentLRUCache<Long, List<Stamp.Finished>> plans =
            new ConcurrentLRUCache<>("nether-features", CACHED_CHUNKS, 32, this::plan);
    private final ConcurrentLRUCache<Long, List<SpacedSpot>> spacedSpots =
            new ConcurrentLRUCache<>("nether-spaced-spots", CACHED_CHUNKS * 2, 64, this::findSpacedSpots);
    private final ConcurrentLRUCache<Long, List<Stamp.Finished>> lavaFalls =
            new ConcurrentLRUCache<>("nether-lava-falls", CACHED_CHUNKS, 32, this::findLavaFalls);

    public FeaturePlanner(@NotNull NetherTerrain terrain, @NotNull String worldName) {
        this.terrain = terrain;
        // Not TerraformWorld.get, which would make the nether one of the main plugin's own worlds
        this.tw = new TerraformWorld(worldName, terrain.noise().seed());
    }

    @NotNull NetherTerrain terrain() {
        return terrain;
    }

    @NotNull TerraformWorld terraformWorld() {
        return tw;
    }

    @NotNull NetherConfig.Decoration settings() {
        return terrain.config().decoration();
    }

    public void place(@NotNull ChunkData chunk, int chunkX, int chunkZ) {
        List<Stamp.Finished> nearby = startingNear(chunkX, chunkZ, CHUNKS_AROUND);
        for (Stamp.Phase phase : Stamp.Phase.values()) {
            for (Stamp.Finished stamp : nearby) {
                if (stamp.phase() == phase) {
                    stamp.place(chunk, chunkX, chunkZ, terrain.topY());
                }
            }
        }
    }

    private List<Stamp.Finished> startingNear(int chunkX, int chunkZ, int chunks) {
        List<Stamp.Finished> nearby = new ArrayList<>();
        for (int cx = chunkX - chunks; cx <= chunkX + chunks; cx++) {
            for (int cz = chunkZ - chunks; cz <= chunkZ + chunks; cz++) {
                nearby.addAll(plans.get(key(cx, cz)));
            }
        }
        return nearby;
    }

    /**
     * @return the blocks that large features have in this chunk and {@link #PLANNED_MARGIN} around it, see
     * {@link #plannedIndex}
     */
    @NotNull BitSet planned(int chunkX, int chunkZ) {
        BitSet planned = new BitSet();
        int minX = (chunkX << 4) - PLANNED_MARGIN;
        int minZ = (chunkZ << 4) - PLANNED_MARGIN;
        for (Stamp.Finished stamp : startingNear(chunkX, chunkZ, CHUNKS_AROUND + 1)) {
            stamp.forEachBlock((x, y, z) -> {
                if (x >= minX && z >= minZ && x < minX + PLANNED_SIZE && z < minZ + PLANNED_SIZE) {
                    planned.set(plannedIndex(x, y, z, chunkX, chunkZ));
                }
            });
        }
        return planned;
    }

    /**
     * @return the fungi with a trunk that stands in this chunk
     */
    @NotNull List<Stamp.Finished> trunks(int chunkX, int chunkZ) {
        return plans.get(key(chunkX, chunkZ)).stream().filter(stamp -> !stamp.trunk().isEmpty()).toList();
    }

    /**
     * @return everything else that could touch something that starts in this chunk
     */
    @NotNull List<Stamp.Finished> others(@NotNull Stamp.Finished stamp, int chunkX, int chunkZ) {
        return startingNear(chunkX, chunkZ, CHUNKS_AROUND + 1).stream().filter(other -> other != stamp).toList();
    }

    static int plannedIndex(int x, int y, int z, int chunkX, int chunkZ) {
        return ((x - (chunkX << 4) + PLANNED_MARGIN) * PLANNED_SIZE + z - (chunkZ << 4) + PLANNED_MARGIN) << 8 | y;
    }

    /**
     * @return the lava falls that are at least partly in this chunk
     */
    @NotNull List<Stamp.Finished> lavaFalls(int chunkX, int chunkZ) {
        List<Stamp.Finished> found = new ArrayList<>();
        // They're at most a few blocks wide, and start in their lowest corner
        for (int cx = chunkX - 1; cx <= chunkX; cx++) {
            for (int cz = chunkZ - 1; cz <= chunkZ; cz++) {
                for (Stamp.Finished fall : lavaFalls.get(key(cx, cz))) {
                    if (fall.reaches(chunkX, chunkZ)) {
                        found.add(fall);
                    }
                }
            }
        }
        return found;
    }

    /**
     * The same ones as in {@link #plan}, without working out everything else that's there.
     */
    private List<Stamp.Finished> findLavaFalls(long key) {
        int chunkX = (int) (key >> 32);
        int chunkZ = (int) key;
        List<Stamp.Finished> found = new ArrayList<>();
        for (int i = 0; i < ATTEMPTS; i++) {
            Random random = attempt(chunkX, i, chunkZ);
            int x = (chunkX << 4) + random.nextInt(16);
            int z = (chunkZ << 4) + random.nextInt(16);
            BiomeStyle style = BiomeStyles.of(terrain.biome(x, z));
            Spot spot = style.hasLavaFalls() ? pickSpot(x, z, random) : null;
            Stamp stamp = spot == null ? null : style.feature(this, spot, random);
            if (stamp != null && stamp.phase() == Stamp.Phase.POUR) {
                found.add(stamp.finish());
            }
        }
        return found;
    }

    private List<Stamp.Finished> plan(long key) {
        int chunkX = (int) (key >> 32);
        int chunkZ = (int) key;
        List<Stamp.Finished> stamps = new ArrayList<>();
        boolean dug = false;
        for (int i = 0; i < ATTEMPTS; i++) {
            Random random = attempt(chunkX, i, chunkZ);
            int x = (chunkX << 4) + random.nextInt(16);
            int z = (chunkZ << 4) + random.nextInt(16);
            Spot spot = pickSpot(x, z, random);
            if (spot == null) {
                continue;
            }
            Stamp stamp = BiomeStyles.of(terrain.biome(x, z)).feature(this, spot, random);
            // Two pools in one chunk would dig away each other's edge
            if (stamp == null || stamp.isEmpty() || dug && stamp.phase() == Stamp.Phase.DIG) {
                continue;
            }
            dug |= stamp.phase() == Stamp.Phase.DIG;
            stamps.add(stamp.finish());
        }
        addTwins(stamps, chunkX, chunkZ);
        return stamps;
    }

    /**
     * Adds the twins that are in this chunk. What they belong to can be in another one.
     */
    private void addTwins(List<Stamp.Finished> stamps, int chunkX, int chunkZ) {
        if (settings().twinChance() <= 0 && settings().fossilTwinChance() <= 0) {
            return;
        }
        int chunks = (GIANT_TWIN_MAX >> 4) + 1;
        for (int cx = chunkX - chunks; cx <= chunkX + chunks; cx++) {
            for (int cz = chunkZ - chunks; cz <= chunkZ + chunks; cz++) {
                for (SpacedSpot first : spacedSpots.get(key(cx, cz))) {
                    for (Spot twin : findTwins(first)) {
                        if (twin.x() >> 4 == chunkX && twin.z() >> 4 == chunkZ) {
                            BiomeStyle style = BiomeStyles.of(terrain.biome(twin.x(), twin.z()));
                            stamps.add(style.twin(this, twin, numbersFor(twin)).finish());
                        }
                    }
                }
            }
        }
    }

    /**
     * Most have no twin. A second one is as unlikely again as the first, and so on.
     */
    private List<Spot> findTwins(SpacedSpot first) {
        Spot spot = first.spot();
        double chance = first.fungus() ? settings().twinChance() : settings().fossilTwinChance();
        Random random = numbersFor(spot);
        if (random.nextDouble() >= chance || !(first.fungus()
                ? hasRoomForGiant(spot, first.roll()) : hasRoomForFossil(spot, first.roll()))) {
            return List.of();
        }
        List<Spot> twins = new ArrayList<>();
        do {
            Spot twin = findTwin(first, twins, random);
            if (twin == null) {
                break;
            }
            twins.add(twin);
        } while (twins.size() < MOST_TWINS && random.nextDouble() < chance);
        return twins;
    }

    private @Nullable Spot findTwin(SpacedSpot first, List<Spot> others, Random random) {
        Spot spot = first.spot();
        int min = first.fungus() ? GIANT_TWIN_MIN : FOSSIL_TWIN_MIN;
        int max = first.fungus() ? GIANT_TWIN_MAX : FOSSIL_TWIN_MAX;
        for (int i = 0; i < 12; i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double distance = min + random.nextDouble() * (max - min);
            int x = spot.x() + (int) Math.round(Math.cos(angle) * distance);
            int z = spot.z() + (int) Math.round(Math.sin(angle) * distance);
            // Starts a bit above the ground, so it's found on a slope too
            int y = spot.floorY() + 8;
            BiomeStyle style = BiomeStyles.of(terrain.biome(x, z));
            if (terrain.isSolid(x, y, z) || style.hasGiantFungi() != first.fungus()
                    || others.stream().anyMatch(other -> Math.hypot(other.x() - x, other.z() - z) < min)) {
                continue;
            }
            int floor = terrain.floorBelow(x, y, z);
            Spot twin = new Spot(x, z, floor, terrain.ceilingAbove(x, y, z), floor < terrain.config().lavaLevel() - 1);
            if (floor >= spot.floorY() - 8 && style.fitsTwin(this, twin)) {
                return twin;
            }
        }
        return null;
    }

    /**
     * Numbers for one place, different from the ones the fungus there is shaped with.
     */
    private Random numbersFor(Spot spot) {
        return GenerationRandom.explicitRandom(tw, GenerationRandom.OBJECT, spot.x(), -spot.floorY(), spot.z());
    }

    /**
     * Every attempt has its own numbers, so one that changes doesn't change the rest.
     */
    private Random attempt(int chunkX, int number, int chunkZ) {
        return GenerationRandom.explicitRandom(tw, GenerationRandom.OBJECT, chunkX, number, chunkZ);
    }

    private static long key(int chunkX, int chunkZ) {
        return (long) chunkX << 32 | chunkZ & 0xFFFFFFFFL;
    }

    private List<SpacedSpot> findSpacedSpots(long key) {
        int chunkX = (int) (key >> 32);
        int chunkZ = (int) key;
        List<SpacedSpot> found = new ArrayList<>();
        for (int i = 0; i < ATTEMPTS; i++) {
            Random random = attempt(chunkX, i, chunkZ);
            int x = (chunkX << 4) + random.nextInt(16);
            int z = (chunkZ << 4) + random.nextInt(16);
            Spot spot = pickSpot(x, z, random);
            if (spot == null) {
                continue;
            }
            BiomeStyle style = BiomeStyles.of(terrain.biome(x, z));
            double roll = style.rollSpaced(this, spot, random);
            if (!Double.isNaN(roll)) {
                found.add(new SpacedSpot(spot, roll, style.hasGiantFungi()));
            }
        }
        return found;
    }

    boolean hasRoomForGiant(@NotNull Spot spot, double roll) {
        return hasRoom(spot, roll, true, settings().giantFungiDistance(), GIANT_HEIGHT);
    }

    boolean hasRoomForFossil(@NotNull Spot spot, double roll) {
        return hasRoom(spot, roll, false, FOSSIL_DISTANCE, FOSSIL_HEIGHT);
    }

    /**
     * Of all the places for the same kind of feature that are too close together, only the one with
     * the lowest roll gets it. That doesn't depend on which chunk is generated first.
     */
    private boolean hasRoom(Spot spot, double roll, boolean fungus, double distance, int height) {
        int chunks = (int) Math.ceil(distance / 16);
        for (int cx = (spot.x() >> 4) - chunks; cx <= (spot.x() >> 4) + chunks; cx++) {
            for (int cz = (spot.z() >> 4) - chunks; cz <= (spot.z() >> 4) + chunks; cz++) {
                for (SpacedSpot other : spacedSpots.get(key(cx, cz))) {
                    if (other.fungus() == fungus && other.roll() < roll
                            && Math.abs(other.spot().floorY() - spot.floorY()) < height
                            && Math.hypot(other.spot().x() - spot.x(), other.spot().z() - spot.z()) < distance) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private @Nullable Spot pickSpot(int x, int z, Random random) {
        List<Spot> spots = new ArrayList<>();
        int y = 1;
        while (y < terrain.topY() - 1) {
            int ceiling;
            if (terrain.isSolid(x, y, z)) {
                y++;
                continue;
            }
            ceiling = terrain.ceilingAbove(x, y, z);
            if (ceiling > terrain.config().lavaLevel() + 4) {
                spots.add(new Spot(x, z, y - 1, ceiling, y < terrain.config().lavaLevel()));
            }
            y = ceiling + 1;
        }
        return spots.isEmpty() ? null : spots.get(random.nextInt(spots.size()));
    }

    /**
     * @return whether the ground within the radius is at most this much higher or lower
     */
    boolean isFlat(@NotNull Spot spot, int radius, int maxDifference) {
        for (int[] offset : new int[][] {{radius, 0}, {-radius, 0}, {0, radius}, {0, -radius}}) {
            int x = spot.x() + offset[0];
            int z = spot.z() + offset[1];
            if (terrain.isSolid(x, spot.floorY() + maxDifference + 1, z)
                    || !terrain.isSolid(x, terrain.floorBelow(x, spot.floorY() + maxDifference, z), z)
                    || terrain.floorBelow(x, spot.floorY() + maxDifference, z) < spot.floorY() - maxDifference) {
                return false;
            }
        }
        return true;
    }

    /**
     * Hangs a vine under the block at y. It stops before it touches anything.
     */
    void hangVine(@NotNull Stamp stamp, int x, int y, int z, int length) {
        int placed = 0;
        while (placed < length && !terrain.isSolid(x, y - placed - 2, z) && !stamp.has(x, y - placed - 1, z)
                && !terrain.isSolid(x, y - placed - 1, z) && y - placed - 1 > terrain.config().lavaLevel()) {
            placed++;
        }
        for (int i = 1; i <= placed; i++) {
            BlockData vine = i == placed ? Blocks.WEEPING_TIP : Blocks.WEEPING_BODY;
            stamp.set(x, y - i, z, vine, Stamp.Mode.AIR);
        }
    }

    /**
     * Lets a vine grow up from the block at y. It stops before it touches anything.
     */
    void growVine(@NotNull Stamp stamp, int x, int y, int z, int length) {
        int placed = 0;
        while (placed < length && !terrain.isSolid(x, y + placed + 2, z) && !stamp.has(x, y + placed + 1, z)
                && !terrain.isSolid(x, y + placed + 1, z)) {
            placed++;
        }
        for (int i = 1; i <= placed; i++) {
            stamp.set(x, y + i, z, i == placed ? Blocks.TWISTING_TIP : Blocks.TWISTING_BODY, Stamp.Mode.AIR);
        }
    }

    /**
     * A blob of wart with some light in it, stuck to the ceiling.
     */
    @Nullable Stamp ceilingPatch(@NotNull Spot spot, @NotNull Random random, boolean crimson) {
        Stamp stamp = new Stamp();
        int radius = 2 + random.nextInt(5);
        double thickness = 1.5 + random.nextDouble() * 2.5;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = (dx * dx + dz * dz) / (radius * radius + 0.5) + random.nextDouble() * 0.25;
                int x = spot.x() + dx;
                int z = spot.z() + dz;
                if (distance > 1.0 || terrain.isSolid(x, spot.ceilingY() - 4, z)) {
                    continue;
                }
                int ceiling = terrain.ceilingAbove(x, spot.ceilingY() - 4, z);
                if (ceiling > spot.ceilingY() + 5) {
                    continue;
                }
                int layers = (int) Math.ceil((1.0 - distance) * thickness);
                int y = ceiling;
                for (int i = 0; i < layers && !terrain.isSolid(x, y - 2, z); i++) {
                    y--;
                    BlockData block = random.nextInt(20) == 0 ? Blocks.SHROOMLIGHT : Blocks.wart(crimson);
                    stamp.set(x, y, z, block, Stamp.Mode.AIR);
                }
                if (crimson && y < ceiling && random.nextDouble() < 0.18 * settings().vines()) {
                    hangVine(stamp, x, y, z, 2 + random.nextInt(12));
                }
            }
        }
        return stamp;
    }

    /**
     * A cone that grows from the floor or hangs from the ceiling.
     */
    @Nullable Stamp spike(@NotNull Spot spot, @NotNull Random random, boolean hanging, BlockData... blocks) {
        if (spot.height() < 10) {
            return null;
        }
        Stamp stamp = new Stamp();
        double radius = 1.2 + random.nextDouble() * 2.2;
        double length = Math.min(4 + radius * (2.0 + random.nextDouble() * 2.5), spot.height() * 0.6);
        int base = hanging ? spot.ceilingY() : spot.floorY();
        int out = hanging ? -1 : 1;
        int size = (int) Math.ceil(radius);
        for (int dx = -size; dx <= size; dx++) {
            for (int dz = -size; dz <= size; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > radius) {
                    continue;
                }
                double reach = length * Math.pow(1.0 - distance / (radius + 0.6), 1.3) + random.nextDouble();
                // Reaches back to the ground where that slopes, but not past the edge of a ledge
                int back = 0;
                while (back <= 5 && !terrain.isSolid(spot.x() + dx, base - out * back, spot.z() + dz)) {
                    back++;
                }
                if (back > 5) {
                    continue;
                }
                for (int i = -back; i < reach; i++) {
                    int y = base + out * i;
                    stamp.set(spot.x() + dx, y, spot.z() + dz, blocks[random.nextInt(blocks.length)], Stamp.Mode.OPEN);
                }
            }
        }
        return stamp;
    }
}

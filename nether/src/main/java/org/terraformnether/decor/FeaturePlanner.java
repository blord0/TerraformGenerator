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

    private final NetherTerrain terrain;
    private final TerraformWorld tw;
    private final ConcurrentLRUCache<Long, List<Stamp.Finished>> plans =
            new ConcurrentLRUCache<>("nether-features", CACHED_CHUNKS, 32, this::plan);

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
        List<Stamp.Finished> nearby = new ArrayList<>();
        for (int cx = chunkX - CHUNKS_AROUND; cx <= chunkX + CHUNKS_AROUND; cx++) {
            for (int cz = chunkZ - CHUNKS_AROUND; cz <= chunkZ + CHUNKS_AROUND; cz++) {
                nearby.addAll(plans.get((long) cx << 32 | cz & 0xFFFFFFFFL));
            }
        }
        for (Stamp.Phase phase : Stamp.Phase.values()) {
            for (Stamp.Finished stamp : nearby) {
                if (stamp.phase() == phase) {
                    stamp.place(chunk, chunkX, chunkZ, terrain.topY());
                }
            }
        }
    }

    private List<Stamp.Finished> plan(long key) {
        int chunkX = (int) (key >> 32);
        int chunkZ = (int) key;
        List<Stamp.Finished> stamps = new ArrayList<>();
        boolean dug = false;
        for (int i = 0; i < ATTEMPTS; i++) {
            // Every attempt has its own numbers, so one that changes doesn't change the rest
            Random random = GenerationRandom.explicitRandom(tw, GenerationRandom.OBJECT, chunkX, i, chunkZ);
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
        return stamps;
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
                    BlockData block = random.nextInt(12) == 0 ? Blocks.SHROOMLIGHT : Blocks.wart(crimson);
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
                // Starts inside the ground, so it isn't left hanging where the ground slopes
                for (int i = -5; i < reach; i++) {
                    int y = base + out * i;
                    stamp.set(spot.x() + dx, y, spot.z() + dz, blocks[random.nextInt(blocks.length)], Stamp.Mode.OPEN);
                }
            }
        }
        return stamp;
    }
}

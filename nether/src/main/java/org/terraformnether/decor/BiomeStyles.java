package org.terraformnether.decor;

import org.bukkit.Axis;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraformnether.NetherBiomeProvider;
import org.terraformnether.NetherTerrain;

import java.util.Random;

/**
 * The look of the nether biomes.
 */
final class BiomeStyles {

    private static final BiomeStyle[] STYLES = new BiomeStyle[6];

    static {
        STYLES[NetherBiomeProvider.IDX_WASTES] = new Wastes();
        STYLES[NetherBiomeProvider.IDX_CRIMSON] = new Forest(true);
        STYLES[NetherBiomeProvider.IDX_WARPED] = new Forest(false);
        STYLES[NetherBiomeProvider.IDX_SOUL_SAND] = new SoulSandValley();
        STYLES[NetherBiomeProvider.IDX_BASALT] = new BasaltDeltas();
        STYLES[NetherBiomeProvider.IDX_MIXED] = new FusedForest();
    }

    private BiomeStyles() {
    }

    static @NotNull BiomeStyle of(int biome) {
        return STYLES[biome];
    }

    /**
     * Lava pouring from holes in the ceiling into the lava sea, and netherrack spikes.
     */
    private static final class Wastes implements BiomeStyle {

        @Override
        public boolean hasLavaFalls() {
            return true;
        }

        @Override
        public @Nullable Stamp feature(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
            if (spot.overLava() && random.nextDouble() < 0.18 * planner.settings().lavaFalls()) {
                return lavaFall(planner, spot, random);
            }
            if (random.nextDouble() < 0.22 * planner.settings().spikes()) {
                return planner.spike(spot, random, spot.overLava() || random.nextInt(4) != 0, Blocks.NETHERRACK);
            }
            return null;
        }

        private static @Nullable Stamp lavaFall(FeaturePlanner planner, Spot spot, Random random) {
            NetherTerrain terrain = planner.terrain();
            int lavaTop = terrain.config().lavaLevel() - 1;
            if (spot.ceilingY() < lavaTop + 12) {
                return null;
            }
            int width = 1 + random.nextInt(3);
            int depth = 1 + random.nextInt(2);
            int source = spot.ceilingY() + 1;
            // Bedrock would replace the source
            int roof = Math.max(8, terrain.config().bedrockThickness() + 1);
            for (int x = spot.x(); x < spot.x() + width; x++) {
                for (int z = spot.z(); z < spot.z() + depth; z++) {
                    source = Math.max(source, terrain.ceilingAbove(x, spot.ceilingY() - 1, z) + 1);
                }
            }
            if (source > spot.ceilingY() + 6 || source >= terrain.topY() - roof) {
                return null;
            }
            // Rock all around the source, or it would run along the ceiling
            for (int x = spot.x() - 1; x <= spot.x() + width; x++) {
                for (int z = spot.z() - 1; z <= spot.z() + depth; z++) {
                    if (!terrain.isSolid(x, source, z) || !terrain.isSolid(x, source + 1, z)) {
                        return null;
                    }
                }
            }
            Stamp stamp = new Stamp(Stamp.Phase.POUR);
            for (int x = spot.x(); x < spot.x() + width; x++) {
                for (int z = spot.z(); z < spot.z() + depth; z++) {
                    int floor = terrain.floorBelow(x, spot.ceilingY() - 1, z);
                    if (floor >= lavaTop) {
                        return null;
                    }
                    stamp.set(x, source, z, Blocks.LAVA, Stamp.Mode.ANY);
                    for (int y = source - 1; y > lavaTop; y--) {
                        stamp.set(x, y, z, Blocks.FALLING_LAVA, Stamp.Mode.ANY);
                    }
                    // It would spread out if it landed on something standing in the sea
                    stamp.set(x, lavaTop, z, Blocks.LAVA, Stamp.Mode.ANY);
                }
            }
            return stamp;
        }

        @Override
        public void decorate(@NotNull ColumnDecorator column, @NotNull Spot spot) {
            // Terrain, features and vanilla's fires and glowstone are enough here
        }
    }

    /**
     * Giant fungi, wart on the ceiling and vines.
     */
    private record Forest(boolean crimson) implements BiomeStyle {

        @Override
        public boolean hasGiantFungi() {
            return true;
        }

        @Override
        public double rollSpaced(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
            double roll = random.nextDouble();
            return Fungi.canBeGiant(planner, spot, roll) ? roll : Double.NaN;
        }

        @Override
        public boolean fitsTwin(@NotNull FeaturePlanner planner, @NotNull Spot spot) {
            return Fungi.fitsGiant(planner, spot);
        }

        @Override
        public @NotNull Stamp twin(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
            return Fungi.growGiant(planner, spot, random, crimson);
        }

        @Override
        public @Nullable Stamp feature(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
            Stamp fungus = Fungi.grow(planner, spot, random, crimson);
            if (fungus != null) {
                return fungus;
            }
            if (spot.height() >= 8 && random.nextDouble() < 0.30 * planner.settings().ceilingPatches()) {
                return planner.ceilingPatch(spot, random, crimson);
            }
            return null;
        }

        @Override
        public void decorate(@NotNull ColumnDecorator column, @NotNull Spot spot) {
            Material ground = column.type(spot.floorY());
            if (ground == (crimson ? Material.CRIMSON_NYLIUM : Material.WARPED_NYLIUM)) {
                plant(column, spot);
            }
            double amount = column.settings().vines();
            if (crimson) {
                if (spot.height() >= 7 && column.type(spot.ceilingY()) == Material.NETHERRACK
                        && column.patch(1, 11.0) > 0.25 && column.random(spot.ceilingY(), 1) < 0.05 * amount) {
                    int length = Math.min(2 + (int) (column.random(spot.ceilingY(), 2) * 11), spot.height() - 4);
                    for (int i = 1; i <= length; i++) {
                        column.set(spot.ceilingY() - i, i == length ? Blocks.WEEPING_TIP : Blocks.WEEPING_BODY);
                    }
                }
                return;
            }
            if (spot.height() >= 6 && ground == Material.WARPED_NYLIUM
                    && column.patch(2, 9.0) > 0.30 && column.random(spot.floorY(), 3) < 0.14 * amount) {
                int length = Math.min(1 + (int) (column.random(spot.floorY(), 4) * 9), spot.height() - 3);
                for (int i = 1; i <= length; i++) {
                    column.set(spot.floorY() + i, i == length ? Blocks.TWISTING_TIP : Blocks.TWISTING_BODY);
                }
            }
        }

        private void plant(ColumnDecorator column, Spot spot) {
            double roll = column.random(spot.floorY(), 6);
            double amount = column.settings().plants();
            if (roll < 0.02 * amount) {
                column.set(spot.floorY() + 1, crimson ? Blocks.CRIMSON_FUNGUS : Blocks.WARPED_FUNGUS);
            } else if (roll < 0.12 * amount) {
                column.set(spot.floorY() + 1, crimson ? Blocks.CRIMSON_ROOTS : Blocks.WARPED_ROOTS);
            } else if (!crimson && roll < 0.18 * amount) {
                column.set(spot.floorY() + 1, Blocks.NETHER_SPROUTS);
            }
        }
    }

    /**
     * Basalt pillars holding up a high ceiling, huge skeletons and soul fire.
     */
    private static final class SoulSandValley implements BiomeStyle {

        /** How far the whole wide end of a pillar may go on to meet the ground. */
        private static final int FOOT = 6;

        @Override
        public @Nullable Stamp feature(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
            if (canBePillar(planner, spot, random.nextDouble())) {
                return pillar(planner, spot, random);
            }
            double fossil = random.nextDouble();
            if (canBeFossil(planner, spot, fossil) && planner.hasRoomForFossil(spot, fossil)) {
                return ribcage(planner, spot, random);
            }
            if (random.nextDouble() < 0.12 * planner.settings().spikes()) {
                return planner.spike(spot, random, random.nextBoolean(), Blocks.BASALT);
            }
            return null;
        }

        @Override
        public double rollSpaced(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
            if (canBePillar(planner, spot, random.nextDouble())) {
                return Double.NaN;
            }
            double fossil = random.nextDouble();
            return canBeFossil(planner, spot, fossil) ? fossil : Double.NaN;
        }

        private static boolean canBePillar(FeaturePlanner planner, Spot spot, double roll) {
            return roll < 0.09 * planner.settings().basaltPillars() && spot.height() >= 16;
        }

        private static boolean canBeFossil(FeaturePlanner planner, Spot spot, double roll) {
            return roll < 0.35 * planner.settings().fossils() && fitsFossil(planner, spot);
        }

        private static boolean fitsFossil(FeaturePlanner planner, Spot spot) {
            return !spot.overLava() && spot.height() >= 12 && planner.isFlat(spot, 5, 3);
        }

        @Override
        public boolean fitsTwin(@NotNull FeaturePlanner planner, @NotNull Spot spot) {
            return fitsFossil(planner, spot);
        }

        @Override
        public @NotNull Stamp twin(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
            return ribcage(planner, spot, random);
        }

        private static Stamp pillar(FeaturePlanner planner, Spot spot, Random random) {
            NetherTerrain terrain = planner.terrain();
            Stamp stamp = new Stamp();
            double radius = 1.3 + random.nextDouble() * 2.2;
            double flare = 1.0 + random.nextDouble();
            double leanX = (random.nextDouble() - 0.5) * 6.0;
            double leanZ = (random.nextDouble() - 0.5) * 6.0;
            int size = (int) Math.ceil(radius * (1.0 + flare)) + 4;
            int bottom = spot.floorY() - 5;
            int top = Math.min(spot.ceilingY() + 5, terrain.topY() - 6);
            // It's at its widest where it ends, also when that's below a very high ceiling
            int ceiling = Math.min(spot.ceilingY(), top);
            for (int y = bottom; y <= top; y++) {
                double t = Math.max(0.0, Math.min(1.0, (y - spot.floorY()) / (double) (ceiling - spot.floorY())));
                double end = Math.abs(2.0 * t - 1.0);
                double width = radius * (1.0 + flare * end * end * end * end);
                double centerX = leanX * (t - 0.5);
                double centerZ = leanZ * (t - 0.5);
                for (int dx = -size; dx <= size; dx++) {
                    for (int dz = -size; dz <= size; dz++) {
                        double rough = NetherRough.at(terrain, spot.x() + dx, spot.z() + dz) * 0.9;
                        if (Math.hypot(dx - centerX, dz - centerZ) <= width + rough) {
                            stamp.set(spot.x() + dx, y, spot.z() + dz, Blocks.BASALT, Stamp.Mode.OPEN);
                        }
                    }
                }
            }
            double width = radius * (1.0 + flare);
            extend(terrain, stamp, spot, bottom, -1, -leanX / 2, -leanZ / 2, radius, width, size);
            extend(terrain, stamp, spot, top, 1, leanX / 2, leanZ / 2, radius, width, size);
            return stamp;
        }

        /**
         * Carries one end of a pillar on until all of it is in solid ground, so the part that sticks
         * out past the edge of a ledge isn't left hanging. The wide end narrows on the way.
         *
         * @param end the last layer the pillar already has
         * @param out -1 to go down, 1 to go up
         */
        private static void extend(NetherTerrain terrain, Stamp stamp, Spot spot, int end, int out,
                                   double centerX, double centerZ, double radius, double width, int size) {
            boolean open = true;
            for (int y = end + out; open && y > 0 && y < terrain.topY() - 1; y += out) {
                open = false;
                int past = Math.abs(y - end);
                double narrowed = Math.max(radius, width - past * 0.7);
                for (int dx = -size; dx <= size; dx++) {
                    for (int dz = -size; dz <= size; dz++) {
                        int x = spot.x() + dx;
                        int z = spot.z() + dz;
                        double distance = Math.hypot(dx - centerX, dz - centerZ) - NetherRough.at(terrain, x, z) * 0.9;
                        if (distance > width || terrain.isSolid(x, y, z)) {
                            continue;
                        }
                        if (distance <= narrowed || past <= FOOT && meetsGround(terrain, x, end, z, out, past)) {
                            stamp.set(x, y, z, Blocks.BASALT, Stamp.Mode.OPEN);
                            open = true;
                        }
                    }
                }
            }
        }

        /**
         * @return whether a block this far past the end is on the way to ground that's close enough
         */
        private static boolean meetsGround(NetherTerrain terrain, int x, int end, int z, int out, int past) {
            int ground = out < 0 ? terrain.floorBelow(x, end, z) : terrain.ceilingAbove(x, end, z);
            int gap = Math.abs(ground - end);
            return past < gap && gap <= FOOT + 1;
        }

        private static Stamp ribcage(FeaturePlanner planner, Spot spot, Random random) {
            Stamp stamp = new Stamp();
            boolean alongX = random.nextBoolean();
            boolean large = random.nextDouble() < planner.settings().largeFossilChance();
            int ribs = large ? 3 + random.nextInt(4) : 2 + random.nextInt(2);
            int gap = large ? 3 : 2;
            int length = ribs * gap;
            int tail = large ? 3 : 1;
            double radius = large ? 3.5 + random.nextDouble() * 2.5 : 1.7 + random.nextDouble() * 0.8;
            Axis along = alongX ? Axis.X : Axis.Z;
            Axis across = alongX ? Axis.Z : Axis.X;
            int start = -length / 2;
            for (int i = 0; i <= length + tail; i++) {
                double part = i / (double) length;
                // Widest a third of the way along, and lying lower towards the tail
                double size = radius * (0.65 + 0.35 * Math.sin(Math.PI * Math.min(1.0, part * 0.9 + 0.2)));
                int spineY = spot.floorY() + (int) Math.round(size * 1.15 - Math.max(0.0, part - 0.7) * radius * 1.5);
                put(stamp, spot, alongX, start + i, 0, spineY, along);
                if (i % gap != 1 || i > length || random.nextInt(9) == 0) {
                    continue;
                }
                for (int side = -1; side <= 1; side += 2) {
                    // Some ribs have broken off
                    double end = random.nextInt(5) == 0 ? 60 + random.nextInt(40) : 165;
                    for (double angle = 0; angle <= end; angle += 5) {
                        double radians = Math.toRadians(angle);
                        int out = (int) Math.round(Math.sin(radians) * size) * side;
                        int y = spineY - (int) Math.round((1.0 - Math.cos(radians)) * size * 0.75);
                        put(stamp, spot, alongX, start + i, out, y, angle < 45 || angle > 135 ? across : Axis.Y);
                    }
                }
            }
            return stamp;
        }

        private static void put(Stamp stamp, Spot spot, boolean alongX, int along, int across, int y, Axis axis) {
            int x = spot.x() + (alongX ? along : across);
            int z = spot.z() + (alongX ? across : along);
            stamp.set(x, y, z, Blocks.BONE.get(axis), Stamp.Mode.AIR);
        }

        @Override
        public void decorate(@NotNull ColumnDecorator column, @NotNull Spot spot) {
            Material ground = column.type(spot.floorY());
            if ((ground == Material.SOUL_SAND || ground == Material.SOUL_SOIL)
                    && column.patch(3, 13.0) > 0.27
                    && column.random(spot.floorY(), 5) < 0.14 * column.settings().soulFire()) {
                column.set(spot.floorY() + 1, Blocks.SOUL_FIRE);
            }
        }
    }

    /**
     * Small lava pools between the basalt columns, which are part of the terrain itself.
     */
    private static final class BasaltDeltas implements BiomeStyle {

        private static final int MAX_POOL = 4;

        @Override
        public @Nullable Stamp feature(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
            if (!spot.overLava() && spot.height() >= 5
                    && random.nextDouble() < 0.35 * planner.settings().lavaPools()) {
                Stamp pool = pool(planner, spot, random);
                if (pool != null) {
                    return pool;
                }
            }
            if (random.nextDouble() < 0.10 * planner.settings().spikes()) {
                return planner.spike(spot, random, random.nextInt(3) != 0, Blocks.BASALT, Blocks.BASALT,
                        Blocks.BLACKSTONE);
            }
            return null;
        }

        private static @Nullable Stamp pool(FeaturePlanner planner, Spot spot, Random random) {
            NetherTerrain terrain = planner.terrain();
            // Pools stay in their own chunk, so they can't cut into the edge of one next door
            int x = (spot.x() & ~15) + MAX_POOL + 1 + (spot.x() & 7) % (14 - 2 * MAX_POOL);
            int z = (spot.z() & ~15) + MAX_POOL + 1 + (spot.z() & 7) % (14 - 2 * MAX_POOL);
            double radius = 1.8 + random.nextDouble() * 2.0;
            int size = MAX_POOL + 1;
            boolean[][] inside = new boolean[size * 2 + 1][size * 2 + 1];
            for (int dx = -MAX_POOL; dx <= MAX_POOL; dx++) {
                for (int dz = -MAX_POOL; dz <= MAX_POOL; dz++) {
                    double edge = radius + NetherRough.at(terrain, x + dx, z + dz) * 0.8;
                    inside[dx + size][dz + size] = Math.hypot(dx, dz) <= Math.min(edge, MAX_POOL);
                }
            }
            int[][] floors = new int[size * 2 + 1][size * 2 + 1];
            int level = Integer.MAX_VALUE;
            int highest = Integer.MIN_VALUE;
            for (int dx = -size; dx <= size; dx++) {
                for (int dz = -size; dz <= size; dz++) {
                    // The ground next to the pool has to hold the lava in, so it counts too
                    if (!isNearPool(inside, dx + size, dz + size)) {
                        continue;
                    }
                    int from = spot.floorY() + 5;
                    if (terrain.isSolid(x + dx, from, z + dz)) {
                        return null;
                    }
                    int floor = terrain.floorBelow(x + dx, from, z + dz);
                    floors[dx + size][dz + size] = floor;
                    level = Math.min(level, floor);
                    highest = Math.max(highest, floor);
                }
            }
            if (highest - level > 4 || level < terrain.config().lavaLevel() + 1) {
                return null;
            }
            for (int dx = -size; dx <= size; dx++) {
                for (int dz = -size; dz <= size; dz++) {
                    // The edge can be a thin ledge with nothing below it
                    if (!inside[dx + size][dz + size] && isNearPool(inside, dx + size, dz + size)
                            && !terrain.isSolid(x + dx, level, z + dz)) {
                        return null;
                    }
                }
            }
            Stamp stamp = new Stamp(Stamp.Phase.DIG);
            for (int dx = -size; dx <= size; dx++) {
                for (int dz = -size; dz <= size; dz++) {
                    int floor = floors[dx + size][dz + size];
                    if (inside[dx + size][dz + size]) {
                        for (int y = level + 1; y <= floor; y++) {
                            stamp.set(x + dx, y, z + dz, Blocks.AIR, Stamp.Mode.ANY);
                        }
                        stamp.set(x + dx, level, z + dz, Blocks.LAVA, Stamp.Mode.ANY);
                        // Vanilla can put holes in the ground, but not through this
                        stamp.set(x + dx, level - 1, z + dz, Blocks.MAGMA, Stamp.Mode.ANY);
                    } else if (floor == level && random.nextInt(3) == 0) {
                        stamp.set(x + dx, level, z + dz, Blocks.MAGMA, Stamp.Mode.ANY);
                    }
                }
            }
            return stamp;
        }

        private static boolean isNearPool(boolean[][] inside, int i, int j) {
            for (int a = Math.max(0, i - 1); a <= Math.min(inside.length - 1, i + 1); a++) {
                for (int b = Math.max(0, j - 1); b <= Math.min(inside.length - 1, j + 1); b++) {
                    if (inside[a][b]) {
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void decorate(@NotNull ColumnDecorator column, @NotNull Spot spot) {
            // The columns and vanilla's own deltas are enough here
        }
    }
}

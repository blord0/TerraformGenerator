package org.terraformnether.decor;

import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraformnether.NetherNoise;
import org.terraformnether.NetherTerrain;

import java.util.Random;

/**
 * The one kind of fungus in the mixed forest. It has the round cap of the crimson ones, and a brim
 * that curls up like the warped ones. The foot and the brim are warped, and its heart is crimson.
 */
final class FusedFungi {

    /** Where the round part of the cap ends and the brim starts, as a part of the radius. */
    private static final double FOLD = 0.62;
    /** How much further than its radius a cap can reach. */
    private static final double UNEVEN = 0.14;

    /**
     * @param radius of the whole cap
     * @param stem   half the thickness of the stem, or 0 for a single block
     * @param dome   how far the middle of the cap is above the fold
     * @param brim   how far the brim curls up
     */
    private record Size(double radius, int height, double stem, double dome, double brim) {

        Size within(double room) {
            return new Size(Math.min(radius, room / (1.0 + UNEVEN)), height, stem, dome, brim);
        }
    }

    private FusedFungi() {
    }

    /**
     * Grows the largest fungus that was picked and has room here, as often as in the other forests.
     */
    static @Nullable Stamp grow(FeaturePlanner planner, Spot spot, Random random) {
        double amount = planner.settings().giantFungi();
        // Has to stay the first number, see FusedForest.rollSpaced
        double giant = random.nextDouble();
        double medium = random.nextDouble();
        double small = random.nextDouble();
        if (spot.overLava()) {
            return null;
        }
        if (Fungi.canBeGiant(planner, spot, giant) && planner.hasRoomForGiant(spot, giant)) {
            return growGiant(planner, spot, random);
        }
        if (medium < 0.22 * amount && spot.height() >= 15 && planner.isFlat(spot, 1, 3)) {
            return build(planner, spot, random, new Size(5.0 + random.nextDouble() * 1.5,
                    7 + random.nextInt(3), 0.9, 3.0, 1.8));
        }
        if (small < 0.25 * amount && spot.height() >= 11) {
            return build(planner, spot, random, new Size(3.0 + random.nextDouble() * 0.6,
                    4 + random.nextInt(3), 0.0, 1.6, 1.0));
        }
        return null;
    }

    static Stamp growGiant(FeaturePlanner planner, Spot spot, Random random) {
        boolean thick = random.nextDouble() < planner.settings().thickStemChance();
        // Halfway between the two kinds it's made of
        double thickness = (planner.settings().crimsonStemThickness() + planner.settings().warpedStemThickness()) / 2;
        double dome = 7.0 + random.nextDouble() * 2.0;
        int height = Math.min(14 + random.nextInt(6), spot.height() - (int) Math.ceil(dome) - 2);
        return build(planner, spot, random, new Size(12.0 + random.nextDouble() * 2.5, height,
                3.2 * (thick ? Math.max(1.0, thickness) : thickness), dome, 4.0 + random.nextDouble() * 1.5));
    }

    private static Stamp build(FeaturePlanner planner, Spot spot, Random random, Size size) {
        Stamp stamp = new Stamp();
        // Towards the middle of its chunk, so the whole trunk is in one chunk. StructureClearer counts on that
        double inward = Math.atan2(7.5 - (spot.z() & 15), 7.5 - (spot.x() & 15));
        double direction = inward + (random.nextDouble() - 0.5) * Math.PI / 2;
        double lean = size.stem() == 0 ? 0 : (0.08 + random.nextDouble() * 0.12) * size.height();
        double leanX = Math.cos(direction) * lean;
        double leanZ = Math.sin(direction) * lean;
        size = size.within(Math.min(room(spot.x(), leanX), room(spot.z(), leanZ)));
        stem(planner, spot, stamp, size, leanX, leanZ);
        Fungi.root(planner, spot, stamp);
        cap(planner, spot, stamp, size, leanX, leanZ, random);
        if (size.stem() > 2) {
            roots(planner, spot, stamp, size, random);
        }
        return stamp;
    }

    /**
     * @return how far a cap can reach without going past the chunks around its own, which is as far as
     * a chunk can change blocks
     */
    private static double room(int start, double lean) {
        int middle = (start & 15) + (int) Math.round(lean);
        return Math.min(middle + 16, 31 - middle);
    }

    /**
     * Goes up into the top of the cap, so both are always connected.
     */
    private static void stem(FeaturePlanner planner, Spot spot, Stamp stamp, Size size, double leanX, double leanZ) {
        NetherNoise.SeedNoise noise = planner.terrain().noise();
        int top = size.height() + (int) Math.round(size.dome());
        stamp.addTrunk(spot.x(), spot.floorY(), spot.z());
        for (int h = 0; h <= top; h++) {
            double part = Math.min(1.0, h / (double) size.height());
            // Bends over at first, and is upright again under the cap
            double bend = part * part * (3 - 2 * part);
            double foot = Math.pow(1.0 - part, 3);
            double radius = size.stem() * (1.0 + 0.55 * foot + 0.15 * Math.pow(part, 4));
            disc(noise, spot, stamp, h, leanX * bend, leanZ * bend, radius, size.stem() > 0 ? part : 0.15 + part * 0.7);
            if (h < size.height()) {
                stamp.addTrunk(spot.x() + (int) Math.round(leanX * bend), spot.floorY() + 1 + h,
                        spot.z() + (int) Math.round(leanZ * bend));
            }
        }
    }

    private static void disc(NetherNoise.SeedNoise noise, Spot spot, Stamp stamp, int h,
                             double centerX, double centerZ, double radius, double level) {
        int middleX = (int) Math.round(centerX);
        int middleZ = (int) Math.round(centerZ);
        int reach = (int) Math.ceil(radius) + 1;
        int y = spot.floorY() + 1 + h;
        for (int dx = middleX - reach; dx <= middleX + reach; dx++) {
            for (int dz = middleZ - reach; dz <= middleZ + reach; dz++) {
                int x = spot.x() + dx;
                int z = spot.z() + dz;
                double rough = radius < 1 ? 0 : noise.sampleCavern3D(x, y, z, 5.0, 14.0) * 0.7;
                if (dx == middleX && dz == middleZ || Math.hypot(dx - centerX, dz - centerZ) <= radius + rough) {
                    stamp.set(x, y, z, FusedBlend.bark(noise, x, y, z, level), Stamp.Mode.AIR);
                }
            }
        }
    }

    private static void cap(FeaturePlanner planner, Spot spot, Stamp stamp, Size size,
                            double leanX, double leanZ, Random random) {
        NetherNoise.SeedNoise noise = planner.terrain().noise();
        double tiltX = (random.nextDouble() - 0.5) * 0.16;
        double tiltZ = (random.nextDouble() - 0.5) * 0.16;
        // Some are a bit more crimson than others
        double balance = 1.22 + random.nextDouble() * 0.14;
        int middleX = spot.x() + (int) Math.round(leanX);
        int middleZ = spot.z() + (int) Math.round(leanZ);
        int fold = spot.floorY() + 1 + size.height();
        // One more than it needs, so every column has neighbours
        int reach = (int) Math.ceil(size.radius() * 1.15) + 1;
        double thickness = size.radius() > 8 ? 1.6 : 1.0;
        double rough = size.radius() > 8 ? 1.0 : 0.45;
        double[][] parts = new double[reach * 2 + 1][reach * 2 + 1];
        int[][] heights = new int[reach * 2 + 1][reach * 2 + 1];
        int[][] bottoms = new int[reach * 2 + 1][reach * 2 + 1];
        for (int i = 0; i <= reach * 2; i++) {
            for (int j = 0; j <= reach * 2; j++) {
                int dx = i - reach;
                int dz = j - reach;
                double radius = size.radius()
                        * (1.0 + UNEVEN * noise.sampleSurface2D(middleX + dx, middleZ + dz, size.radius()));
                parts[i][j] = Math.hypot(dx, dz) / radius;
                heights[i][j] = fold + (int) Math.round(height(size, parts[i][j]) + dx * tiltX + dz * tiltZ);
            }
        }
        for (int i = 1; i < reach * 2; i++) {
            for (int j = 1; j < reach * 2; j++) {
                double part = parts[i][j];
                if (part > 1.0) {
                    continue;
                }
                // Reaches down to the lowest neighbour, so steep parts have no holes
                int from = heights[i][j];
                for (int[] side : new int[][] {{i - 1, j}, {i + 1, j}, {i, j - 1}, {i, j + 1}}) {
                    if (parts[side[0]][side[1]] <= 1.0) {
                        from = Math.min(from, heights[side[0]][side[1]]);
                    }
                }
                bottoms[i][j] = from;
                int to = heights[i][j] + (int) Math.round(thickness - 1.0);
                double level = balance - part;
                for (int y = from; y <= to; y++) {
                    int x = middleX + i - reach;
                    int z = middleZ + j - reach;
                    // Glows where the two meet
                    boolean light = Math.abs(level - 0.5) < 0.12 && random.nextInt(13) == 0 || random.nextInt(90) == 0;
                    BlockData block = light ? Blocks.SHROOMLIGHT : FusedBlend.flesh(noise, x, y, z, level, rough);
                    stamp.set(x, y, z, block, Stamp.Mode.AIR);
                }
            }
        }
        stamp.keepJoined(spot.x(), spot.floorY() + 1, spot.z());

        double vines = planner.settings().vines();
        for (int i = 1; i < reach * 2; i++) {
            for (int j = 1; j < reach * 2; j++) {
                int x = middleX + i - reach;
                int z = middleZ + j - reach;
                int from = bottoms[i][j];
                int to = heights[i][j] + (int) Math.round(thickness - 1.0);
                if (parts[i][j] > 1.0 || !stamp.has(x, from, z)) {
                    continue;
                }
                if (parts[i][j] > 0.45 && random.nextDouble() < 0.07 * vines) {
                    planner.hangVine(stamp, x, from, z, 1 + random.nextInt(8));
                }
                if (parts[i][j] > FOLD && random.nextDouble() < 0.08 * vines) {
                    planner.growVine(stamp, x, to, z, 1 + random.nextInt(5));
                }
            }
        }
    }

    /**
     * @return how far this part of the cap is above the fold
     */
    private static double height(Size size, double part) {
        if (part < FOLD) {
            double round = part / FOLD;
            return size.dome() * Math.sqrt(1.0 - round * round);
        }
        double out = (part - FOLD) / (1.0 - FOLD);
        return size.brim() * Math.pow(out, 1.4);
    }

    /**
     * Roots that run over the ground and sink into it.
     */
    private static void roots(FeaturePlanner planner, Spot spot, Stamp stamp, Size size, Random random) {
        NetherTerrain terrain = planner.terrain();
        int amount = 5 + random.nextInt(3);
        double first = random.nextDouble() * 2 * Math.PI;
        for (int i = 0; i < amount; i++) {
            double angle = first + (i + random.nextDouble() * 0.6) * 2 * Math.PI / amount;
            double turn = (random.nextDouble() - 0.5) * 0.12;
            double length = size.stem() * 1.5 + 4 + random.nextDouble() * 5;
            double x = spot.x();
            double z = spot.z();
            int floor = spot.floorY();
            for (double along = 0; along < length; along += 0.5) {
                x += Math.cos(angle) * 0.5;
                z += Math.sin(angle) * 0.5;
                angle += turn;
                int blockX = (int) Math.round(x);
                int blockZ = (int) Math.round(z);
                int ground = terrain.floorBelow(blockX, floor + 2, blockZ);
                if (Math.abs(ground - floor) > 1 || ground < terrain.config().lavaLevel()) {
                    break;
                }
                floor = ground;
                double level = 0.9 * along / length;
                stamp.set(blockX, floor, blockZ, FusedBlend.bark(terrain.noise(), blockX, floor, blockZ, level),
                        Stamp.Mode.ANY);
                if (along < length * 0.6 && !stamp.has(blockX, floor + 1, blockZ)) {
                    stamp.set(blockX, floor + 1, blockZ,
                            FusedBlend.bark(terrain.noise(), blockX, floor + 1, blockZ, level), Stamp.Mode.AIR);
                }
            }
        }
    }
}

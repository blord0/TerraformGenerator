package org.terraformnether.decor;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraformnether.NetherNoise;
import org.terraformnether.NetherTerrain;

import java.util.Random;

/**
 * The mixed forest, where crimson and warped have become a single kind of fungus.
 */
final class FusedForest implements BiomeStyle {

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
        return FusedFungi.growGiant(planner, spot, random);
    }

    @Override
    public @Nullable Stamp feature(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
        Stamp fungus = FusedFungi.grow(planner, spot, random);
        if (fungus != null) {
            return fungus;
        }
        if (spot.height() >= 8 && random.nextDouble() < 0.30 * planner.settings().ceilingPatches()) {
            return ceilingPatch(planner, spot, random);
        }
        return null;
    }

    /**
     * Wart on the ceiling, crimson in the middle and warped at the edge like the caps below it.
     */
    private static Stamp ceilingPatch(FeaturePlanner planner, Spot spot, Random random) {
        NetherTerrain terrain = planner.terrain();
        NetherNoise.SeedNoise noise = terrain.noise();
        Stamp stamp = new Stamp();
        double radius = 3.0 + random.nextDouble() * 4.5;
        double thickness = 1.5 + random.nextDouble() * 2.5;
        int reach = (int) Math.ceil(radius * 1.3);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int x = spot.x() + dx;
                int z = spot.z() + dz;
                double part = Math.hypot(dx, dz) / radius + noise.sampleSurface2D(x, z, 9.0) * 0.45;
                if (part > 1.0 || terrain.isSolid(x, spot.ceilingY() - 4, z)) {
                    continue;
                }
                int ceiling = terrain.ceilingAbove(x, spot.ceilingY() - 4, z);
                if (ceiling > spot.ceilingY() + 5) {
                    continue;
                }
                int layers = (int) Math.ceil((1.0 - part * part) * thickness);
                double level = Math.clamp(1.15 - part * 1.2, 0.0, 1.0);
                int y = ceiling;
                for (int i = 0; i < layers && !terrain.isSolid(x, y - 2, z); i++) {
                    y--;
                    boolean light = Math.abs(level - 0.5) < 0.15 && random.nextInt(11) == 0;
                    stamp.set(x, y, z, light ? Blocks.SHROOMLIGHT : FusedBlend.flesh(noise, x, y, z, level, 1.0),
                            Stamp.Mode.AIR);
                }
                if (y < ceiling && random.nextDouble() < 0.13 * planner.settings().vines()) {
                    planner.hangVine(stamp, x, y, z, 2 + random.nextInt(12));
                }
            }
        }
        return stamp;
    }

    @Override
    public void decorate(@NotNull ColumnDecorator column, @NotNull Spot spot) {
        Material ground = column.type(spot.floorY());
        boolean grows = ground == Material.CRIMSON_NYLIUM || ground == Material.WARPED_NYLIUM;
        if (grows) {
            plant(column, spot, ground == Material.CRIMSON_NYLIUM);
        }
        double amount = column.settings().vines();
        if (spot.height() >= 7 && column.type(spot.ceilingY()) == Material.NETHERRACK
                && column.patch(1, 11.0) > 0.25 && column.random(spot.ceilingY(), 1) < 0.05 * amount) {
            int length = Math.min(2 + (int) (column.random(spot.ceilingY(), 2) * 11), spot.height() - 4);
            for (int i = 1; i <= length; i++) {
                column.set(spot.ceilingY() - i, i == length ? Blocks.WEEPING_TIP : Blocks.WEEPING_BODY);
            }
            return;
        }
        if (spot.height() >= 6 && grows
                && column.patch(2, 9.0) > 0.30 && column.random(spot.floorY(), 3) < 0.14 * amount) {
            int length = Math.min(1 + (int) (column.random(spot.floorY(), 4) * 9), spot.height() - 3);
            for (int i = 1; i <= length; i++) {
                column.set(spot.floorY() + i, i == length ? Blocks.TWISTING_TIP : Blocks.TWISTING_BODY);
            }
        }
    }

    private static void plant(ColumnDecorator column, Spot spot, boolean crimson) {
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

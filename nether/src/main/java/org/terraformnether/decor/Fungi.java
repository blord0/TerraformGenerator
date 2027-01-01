package org.terraformnether.decor;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.data.SimpleBlock;
import org.terraform.tree.FractalTypes.Mushroom;
import org.terraform.tree.MushroomBuilder;
import org.terraform.utils.GenerationRandom;
import org.terraform.utils.blockdata.DefaultBlockData;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Giant crimson and warped fungi, in the shapes of TerraformGenerator's giant mushrooms.
 */
final class Fungi {

    private static final Mushroom[] CRIMSON_GIANT = {Mushroom.GIANT_RED_MUSHROOM, Mushroom.GIANT_BROWN_MUSHROOM};
    private static final Mushroom[] CRIMSON_MEDIUM = {Mushroom.MEDIUM_RED_MUSHROOM, Mushroom.MEDIUM_BROWN_MUSHROOM};
    private static final Mushroom[] CRIMSON_SMALL = {Mushroom.SMALL_RED_MUSHROOM, Mushroom.SMALL_POINTY_RED_MUSHROOM};
    private static final Mushroom[] WARPED_GIANT = {Mushroom.GIANT_BROWN_FUNNEL_MUSHROOM};
    private static final Mushroom[] WARPED_MEDIUM = {Mushroom.MEDIUM_BROWN_FUNNEL_MUSHROOM};
    private static final Mushroom[] WARPED_SMALL = {Mushroom.SMALL_BROWN_MUSHROOM, Mushroom.SMALL_POINTY_RED_MUSHROOM};

    /** How far a stem reaches down to meet lower ground. */
    private static final int ROOTS = 8;

    private Fungi() {
    }

    /**
     * Grows the largest fungus that was picked and has room here.
     */
    static @Nullable Stamp grow(FeaturePlanner planner, Spot spot, Random random, boolean crimson) {
        double amount = planner.settings().giantFungi();
        // Has to stay the first number, see Forest.rollSpaced
        double giant = random.nextDouble();
        double medium = random.nextDouble();
        double small = random.nextDouble();
        if (spot.overLava()) {
            return null;
        }
        if (canBeGiant(planner, spot, giant) && planner.hasRoomForGiant(spot, giant)) {
            return growGiant(planner, spot, random, crimson);
        }
        if (medium < 0.22 * amount && spot.height() >= 15 && planner.isFlat(spot, 1, 3)) {
            return build(planner, spot, random, pick(crimson ? CRIMSON_MEDIUM : WARPED_MEDIUM, random), crimson);
        }
        if (small < 0.25 * amount && spot.height() >= 11) {
            return build(planner, spot, random, pick(crimson ? CRIMSON_SMALL : WARPED_SMALL, random), crimson);
        }
        return null;
    }

    static boolean canBeGiant(FeaturePlanner planner, Spot spot, double roll) {
        return roll < 0.16 * planner.settings().giantFungi() && fitsGiant(planner, spot);
    }

    static boolean fitsGiant(FeaturePlanner planner, Spot spot) {
        return !spot.overLava() && spot.height() >= 29 && planner.isFlat(spot, 3, 4);
    }

    static Stamp growGiant(FeaturePlanner planner, Spot spot, Random random, boolean crimson) {
        return build(planner, spot, random, pick(crimson ? CRIMSON_GIANT : WARPED_GIANT, random), crimson);
    }

    private static Mushroom pick(Mushroom[] types, Random random) {
        return types[random.nextInt(types.length)];
    }

    private static Stamp build(FeaturePlanner planner, Spot spot, Random random, Mushroom type, boolean crimson) {
        Stamp stamp = new Stamp();
        StampWorld world = new StampWorld(planner.terraformWorld(), stamp, spot.x(), spot.z());
        MushroomBuilder builder = new MushroomBuilder(type);
        List<SimpleBlock> caps = new ArrayList<>();
        (crimson ? builder.crimson() : builder.warped()).ignoreSettings().collectCaps(caps)
                .setGillLightRarity(10);
        boolean thick = random.nextDouble() < planner.settings().thickStemChance();
        if (type == Mushroom.GIANT_BROWN_FUNNEL_MUSHROOM) {
            double thickness = planner.settings().warpedStemThickness();
            builder.scaleStem(thick ? Math.max(1.0, thickness) : thickness);
        } else if (type == Mushroom.GIANT_RED_MUSHROOM && !thick) {
            // The other giant crimson shape is already slim
            builder.scaleStem(planner.settings().crimsonStemThickness());
        }

        // The builder uses the plugin's shared random numbers, which are only repeatable in here
        Random previous = GenerationRandom.enter(planner.terraformWorld(), GenerationRandom.OBJECT,
                spot.x(), spot.floorY(), spot.z());
        try {
            builder.build(planner.terraformWorld(), world, spot.x(), spot.floorY() + 1, spot.z());
        } finally {
            GenerationRandom.exit(previous);
        }

        root(planner, spot, stamp);
        if (crimson) {
            for (SimpleBlock cap : caps) {
                if (!stamp.has(cap.getX(), cap.getY() - 1, cap.getZ())
                        && random.nextDouble() < 0.06 * planner.settings().vines()) {
                    planner.hangVine(stamp, cap.getX(), cap.getY(), cap.getZ(), 1 + random.nextInt(8));
                }
            }
        }
        return stamp;
    }

    /**
     * Extends the stem down to the ground, where that's lower than in the middle. Where it sticks out
     * past the edge of a ledge, it slopes back to the part that stands on the ground.
     */
    private static void root(FeaturePlanner planner, Spot spot, Stamp stamp) {
        int bottom = spot.floorY() + 1;
        List<int[]> standing = new ArrayList<>();
        List<int[]> hanging = new ArrayList<>();
        for (int x = spot.x() - 6; x <= spot.x() + 6; x++) {
            for (int z = spot.z() - 6; z <= spot.z() + 6; z++) {
                if (isStem(stamp.type(x, bottom, z))) {
                    boolean stands = planner.terrain().floorBelow(x, bottom, z) >= bottom - ROOTS - 1;
                    (stands ? standing : hanging).add(new int[] {x, z});
                } else {
                    trim(stamp, x, z, bottom - 1, bottom);
                }
            }
        }
        for (int[] column : standing) {
            extend(planner, stamp, column, bottom, ROOTS);
        }
        for (int[] column : hanging) {
            double away = ROOTS;
            for (int[] other : standing) {
                away = Math.min(away, Math.hypot(column[0] - other[0], column[1] - other[1]));
            }
            int slope = (int) Math.round(ROOTS - 2.5 * away);
            extend(planner, stamp, column, bottom, slope);
            for (int y = bottom; y < bottom - slope && isStem(stamp.type(column[0], y, column[1])); y++) {
                stamp.remove(column[0], y, column[1]);
            }
            trim(stamp, column[0], column[1], bottom - Math.max(0, slope) - 1, bottom);
        }
    }

    /**
     * The round end of the stem goes on a bit below the ground. This removes the part of it that
     * would stick out of the side or hang in the air.
     */
    private static void trim(Stamp stamp, int x, int z, int from, int bottom) {
        for (int y = from; y >= bottom - ROOTS; y--) {
            if (isStem(stamp.type(x, y, z))) {
                stamp.remove(x, y, z);
            }
        }
    }

    private static void extend(FeaturePlanner planner, Stamp stamp, int[] column, int bottom, int length) {
        BlockData data = DefaultBlockData.of(stamp.type(column[0], bottom, column[1]));
        for (int y = bottom - 1; y >= bottom - length && !planner.terrain().isSolid(column[0], y, column[1]); y--) {
            stamp.set(column[0], y, column[1], data, Stamp.Mode.OPEN);
        }
    }

    private static boolean isStem(Material type) {
        return type.name().endsWith("_STEM") || type.name().endsWith("_HYPHAE");
    }
}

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

    private Fungi() {
    }

    /**
     * Grows the largest fungus that was picked and has room here.
     */
    static @Nullable Stamp grow(FeaturePlanner planner, Spot spot, Random random, boolean crimson) {
        double amount = planner.settings().giantFungi();
        double giant = random.nextDouble();
        double medium = random.nextDouble();
        double small = random.nextDouble();
        if (spot.overLava()) {
            return null;
        }
        if (giant < 0.16 * amount && spot.height() >= 29 && planner.isFlat(spot, 3, 4)) {
            return build(planner, spot, random, pick(crimson ? CRIMSON_GIANT : WARPED_GIANT, random), crimson);
        }
        if (medium < 0.22 * amount && spot.height() >= 15 && planner.isFlat(spot, 1, 3)) {
            return build(planner, spot, random, pick(crimson ? CRIMSON_MEDIUM : WARPED_MEDIUM, random), crimson);
        }
        if (small < 0.25 * amount && spot.height() >= 11) {
            return build(planner, spot, random, pick(crimson ? CRIMSON_SMALL : WARPED_SMALL, random), crimson);
        }
        return null;
    }

    private static Mushroom pick(Mushroom[] types, Random random) {
        return types[random.nextInt(types.length)];
    }

    private static Stamp build(FeaturePlanner planner, Spot spot, Random random, Mushroom type, boolean crimson) {
        Stamp stamp = new Stamp();
        StampWorld world = new StampWorld(planner.terraformWorld(), stamp, spot.x(), spot.z());
        MushroomBuilder builder = new MushroomBuilder(type);
        List<SimpleBlock> caps = new ArrayList<>();
        (crimson ? builder.crimson() : builder.warped()).ignoreSettings().collectCaps(caps);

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
     * Extends the stem down to the ground, where that's lower than in the middle.
     */
    private static void root(FeaturePlanner planner, Spot spot, Stamp stamp) {
        int bottom = spot.floorY() + 1;
        for (int x = spot.x() - 6; x <= spot.x() + 6; x++) {
            for (int z = spot.z() - 6; z <= spot.z() + 6; z++) {
                Material stem = stamp.type(x, bottom, z);
                if (!stem.name().endsWith("_STEM") && !stem.name().endsWith("_HYPHAE")) {
                    continue;
                }
                BlockData data = DefaultBlockData.of(stem);
                for (int y = bottom - 1; y > bottom - 9 && !planner.terrain().isSolid(x, y, z); y--) {
                    stamp.set(x, y, z, data, Stamp.Mode.OPEN);
                }
            }
        }
    }
}

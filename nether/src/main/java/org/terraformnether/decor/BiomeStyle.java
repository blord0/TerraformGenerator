package org.terraformnether.decor;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Random;

/**
 * What makes a biome look like itself, on top of its terrain and vanilla's own decoration.
 */
interface BiomeStyle {

    /**
     * Tries to build something large here. Called a few times per chunk, at random places. It
     * may only depend on its arguments, or the parts of the feature in other chunks won't fit.
     *
     * @return what was built, or null for nothing. It can't reach further than
     * {@link FeaturePlanner#REACH} blocks.
     */
    @Nullable Stamp feature(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random);

    /**
     * Rolls for the feature here that keeps others of its kind at a distance. It has to use the same
     * numbers in the same order as {@link #feature}.
     *
     * @return the roll, or NaN if there won't be one
     */
    default double rollSpaced(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
        return Double.NaN;
    }

    /**
     * @return whether a second one of the feature that keeps its distance could be here
     */
    default boolean fitsTwin(@NotNull FeaturePlanner planner, @NotNull Spot spot) {
        return false;
    }

    /**
     * Builds a second one that overlaps the first.
     */
    default @NotNull Stamp twin(@NotNull FeaturePlanner planner, @NotNull Spot spot, @NotNull Random random) {
        throw new UnsupportedOperationException("Nothing here has twins");
    }

    /**
     * @return whether giant fungi grow here
     */
    default boolean hasGiantFungi() {
        return false;
    }

    /**
     * @return whether {@link #feature} can be a lava fall
     */
    default boolean hasLavaFalls() {
        return false;
    }

    /**
     * Adds small things to one column. Called for every open space in it, once the large
     * features are there.
     */
    void decorate(@NotNull ColumnDecorator column, @NotNull Spot spot);
}

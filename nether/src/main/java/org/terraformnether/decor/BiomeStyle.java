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
     * Adds small things to one column. Called for every open space in it, once the large
     * features are there.
     */
    void decorate(@NotNull ColumnDecorator column, @NotNull Spot spot);
}

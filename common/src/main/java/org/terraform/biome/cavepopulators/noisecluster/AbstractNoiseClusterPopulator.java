package org.terraform.biome.cavepopulators.noisecluster;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.cavepopulators.AbstractCavePopulator;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;

import java.util.Random;

public abstract class AbstractNoiseClusterPopulator extends AbstractCavePopulator {


    public abstract boolean canSpawnCluster(TerraformWorld tw, int x, int y, int z);

    /**
     * Sets this cave's biome in one column. Doesn't look at any blocks, as those
     * depend on which nearby chunks were decorated first.
     */
    public abstract void applyBiome(@NotNull PopulatorDataICABiomeWriterAbstract data, int x, int floorY, int ceilY, int z);

}

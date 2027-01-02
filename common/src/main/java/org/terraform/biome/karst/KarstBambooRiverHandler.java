package org.terraform.biome.karst;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.biome.river.CherryGroveRiverHandler;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;

import java.util.Random;

/**
 * Jade-green river with moon bridges
 */
public class KarstBambooRiverHandler extends CherryGroveRiverHandler {

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.KARST_BAMBOO_VALLEY;
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw, Random random, @NotNull PopulatorDataAbstract data) {
        int startX = data.getChunkX() * 16;
        int startZ = data.getChunkZ() * 16;
        for (int i = Math.floorDiv(startX, KarstSites.BRIDGE_CELL);
             i <= Math.floorDiv(startX + 15, KarstSites.BRIDGE_CELL); i++)
        {
            // A bridge's middle can be a little outside the cell that found it
            for (int cellX = i - 1; cellX <= i + 1; cellX++) {
                for (int cellZ = Math.floorDiv(startZ, KarstSites.BRIDGE_CELL) - 1;
                     cellZ <= Math.floorDiv(startZ + 15, KarstSites.BRIDGE_CELL) + 1; cellZ++)
                {
                    KarstSites.Bridge b = KarstSites.bridge(tw, cellX, cellZ);
                    if (b.exists() && b.x() >> 4 == data.getChunkX() && b.z() >> 4 == data.getChunkZ()) {
                        KarstArchitecture.bridge(data, b);
                    }
                }
            }
        }
    }
}

package org.terraform.biome.japan;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;

import java.util.Random;

/**
 * One district of a Japanese castle town. The city itself is built by CityBuilder, so
 * there is nothing to decorate here.
 */
public class JapanCityHandler extends BiomeHandler {

    private final CustomBiomeType colours;

    public JapanCityHandler(CustomBiomeType colours) {
        this.colours = colours;
    }

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.PLAINS;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return colours;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {Material.GRASS_BLOCK, Material.DIRT, Material.DIRT, Material.DIRT};
    }

    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        return HeightMap.CORE.getHeight(tw, x, z);
    }

    @Override
    public void populateSmallItems(TerraformWorld tw, Random random, int rawX, int surfaceY, int rawZ,
                                   PopulatorDataAbstract data)
    {
    }

    @Override
    public void populateLargeItems(TerraformWorld tw, Random random, PopulatorDataAbstract data) {
    }
}

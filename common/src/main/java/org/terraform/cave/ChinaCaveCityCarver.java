package org.terraform.cave;

import org.jetbrains.annotations.NotNull;
import org.terraform.data.TerraformWorld;
import org.terraform.structure.chinacity.ChinaCaveCity;

/**
 * Carves the vaulted cavern beneath qualifying Chinese cities.
 */
public class ChinaCaveCityCarver extends NoiseCaveAbstract {

    @Override
    public boolean canCarve(@NotNull TerraformWorld tw, int rawX, int y, int rawZ, double height, float surfaceFilter) {
        return ChinaCaveCity.isInCavern(tw, rawX, y, rawZ);
    }
}

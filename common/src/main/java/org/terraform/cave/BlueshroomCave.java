package org.terraform.cave;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.cavepopulators.noisecluster.BlueshroomSelector;
import org.terraform.biome.cavepopulators.noisecluster.LushNoiseClusterPopulator;
import org.terraform.data.MegaChunk;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.NoiseCacheHandler;
import org.terraform.utils.noise.NoiseCacheHandler.NoiseCacheEntry;

/**
 * Hollows out the core of every lush cave region that was picked to be a
 * Blueshroom Cave, so those caves become tall caverns with room for giant
 * mushrooms, whether or not a normal cave ran through them.
 * <br><br>
 * The cavern is where {@link BlueshroomSelector#getCavernValue} (plus a
 * little wall noise) is above {@link BlueshroomSelector#getCavernThreshold},
 * inside a picked region. {@link BlueshroomSelector#isBlueshroom} accepts
 * every block of it, so the new floors and ceilings get blueshroom
 * decoration. Nothing is carved outside picked regions, so every other
 * block stays the same.
 */
public class BlueshroomCave extends NoiseCaveAbstract {

    /**
     * Gaps kept between the cavern and the surface, and between the cavern
     * and the deep cave floors that DeepCavePopulator decorates instead.
     */
    private static final int SURFACE_PADDING = 24;
    private static final int BOTTOM_PADDING = 40;
    /**
     * Large structures spawn at the centre of each mega chunk. Caverns
     * shrink away from within this many blocks of that centre.
     */
    private static final float STRUCTURE_RADIUS_SQUARED = 120f * 120f;
    private static final float STRUCTURE_SUPPRESSION = 0.3f;
    private static final int FLOOR_BELOW_PEAK = 6;
    private static final float FLOOR_ROUGHNESS = 2.5f;

    @Override
    public boolean canCarve(@NotNull TerraformWorld tw, int rawX, int y, int rawZ, double height, float surfaceFilter) {
        // Cheap checks first. Most blocks in the world stop at the first two.
        if (!BlueshroomSelector.isEnabled() || surfaceFilter < 1) {
            return false;
        }
        int minY = TerraformGeneratorPlugin.injector.getMinY();
        if (y < minY + BOTTOM_PADDING || y > height - SURFACE_PADDING) {
            return false;
        }

        FastNoise lush = LushNoiseClusterPopulator.getThresholdNoise(tw);
        float value = BlueshroomSelector.getCavernValue(tw, lush, rawX, y, rawZ);
        if (!BlueshroomSelector.isNearCavern(value)) {
            return false;
        }

        float threshold = BlueshroomSelector.getCavernThreshold();

        // Shrink away from the large structures at mega chunk centres
        var center = new MegaChunk(rawX, y, rawZ).getCenterBiomeSectionBlockCoords();
        float distSquared = (float) center.distanceSquared(rawX, rawZ);
        if (distSquared < STRUCTURE_RADIUS_SQUARED) {
            threshold += STRUCTURE_SUPPRESSION * (1 - distSquared / STRUCTURE_RADIUS_SQUARED);
        }

        if (value + BlueshroomSelector.CAVERN_DETAIL * getDetailNoise(tw).GetNoise(rawX, y, rawZ) <= threshold) {
            return false;
        }

        // Most expensive check last: whether this lush region was picked
        int peakY = BlueshroomSelector.getPickedPeakY(tw, lush, rawX, y, rawZ);
        if (peakY == BlueshroomSelector.NOT_PICKED) {
            return false;
        }

        // The floor is cut a little below the middle of the region, where
        // it's widest, so the cavern is a wide hall under a high dome instead
        // of a tall egg with a bowl for a floor
        float floorY = peakY - FLOOR_BELOW_PEAK + FLOOR_ROUGHNESS * getDetailNoise(tw).GetNoise(rawX, peakY + 1000, rawZ);
        return y >= floorY;
    }

    private static @NotNull FastNoise getDetailNoise(@NotNull TerraformWorld tw) {
        return NoiseCacheHandler.getNoise(tw, NoiseCacheEntry.BIOME_CAVE_BLUESHROOM_DETAILNOISE, world -> {
            FastNoise n = new FastNoise((int) (world.getSeed() ^ 0x4B3E2D91L));
            n.SetNoiseType(FastNoise.NoiseType.Simplex);
            n.SetFrequency(0.06f);
            return n;
        });
    }
}

package org.terraform.cave;

import org.jetbrains.annotations.NotNull;
import org.terraform.data.MegaChunk;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.NoiseCacheHandler;
import org.terraform.utils.noise.NoiseCacheHandler.NoiseCacheEntry;

/**
 * Thin, winding tunnels that thread between CheeseCave caverns, similar to
 * vanilla's spaghetti caves.
 * <br><br>
 * In 3D, the near-zero region of a single noise field is a surface, so
 * carving |n| &lt; t alone cuts flat sheets through the ground. Two independent
 * noise fields are near zero at the same time only along the line where their
 * two surfaces cross, which gives long winding tubes instead. Those lines
 * snake for long distances and link separate cave pockets together.
 */
public class SpaghettiCave extends NoiseCaveAbstract {
    @Override
    public boolean canCarve(@NotNull TerraformWorld tw, int rawX, int y, int rawZ, double height, float surfaceFilter) {
        float threshold = TConfig.c.CAVES_SPAGHETTI_THICKNESS * surfaceFilter;
        if (threshold <= 0) {
            return false;
        }

        // Squash Y so tunnels stay roughly level instead of coiling up vertically.
        float sampleY = y * 1.5f;

        // Most blocks fail one of these two checks, so test them before doing
        // any structure-distance work.
        float a = Math.abs(getNoise(tw, NoiseCacheEntry.CAVE_SPAGHETTI_NOISE, 461827)
                .GetNoise(rawX, sampleY, rawZ));
        if (a >= threshold) {
            return false;
        }
        float b = Math.abs(getNoise(tw, NoiseCacheEntry.CAVE_SPAGHETTI_NOISE_2, 918273)
                .GetNoise(rawX, sampleY, rawZ));
        if (b >= threshold) {
            return false;
        }

        // Shrink close to large structures so tunnels don't punch into them,
        // same reasoning as CheeseCave's structure suppression.
        var mc = new MegaChunk(rawX, y, rawZ);
        var center = mc.getCenterBiomeSectionBlockCoords();
        float distSquared = (float) center.distanceSquared(rawX, rawZ);
        if (distSquared <= 40000f) { //40000 = 200*200
            threshold *= (1 - TConfig.c.CAVES_STRUCTURE_SUPPRESSION_THRESHOLD)
                         + (TConfig.c.CAVES_STRUCTURE_SUPPRESSION_THRESHOLD) * (distSquared / 40000f);
        }

        return a < threshold && b < threshold;
    }

    private static @NotNull FastNoise getNoise(@NotNull TerraformWorld tw, @NotNull NoiseCacheEntry entry, int seedOffset) {
        return NoiseCacheHandler.getNoise(tw, entry, world -> {
            FastNoise n = new FastNoise((int) (world.getSeed() + seedOffset));
            n.SetNoiseType(FastNoise.NoiseType.SimplexFractal);
            n.SetFrequency(TConfig.c.CAVES_SPAGHETTI_FREQUENCY);
            n.SetFractalOctaves(2);
            return n;
        });
    }
}

package org.terraform.structure.chinacity;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Random;

/**
 * Gentle rolling relief for cities built on hills rather than flat plains.
 * Slopes stay shallow so streets climb smoothly, any palace sits on a flat
 * crest, and riverbanks flatten back down to quay level.
 */
final class CityHills {
    // Share of cities that generate on gentle hills
    private static final double HILLY_CHANCE = 0.45;
    // Distance from the river over which hills ease down to quay level
    private static final double RIVER_FLAT = 12.0;
    private static final double RIVER_BLEND = 64.0;
    // Distance outside a palace wall over which the hilltop eases into outer hills
    private static final double PALACE_FALLOFF = 160.0;
    // Margin outside the palace walls that stays level with the palace terrace
    private static final int PALACE_LEDGE = 6;

    private final double amplitude;
    private final int palaceHalf;
    private final boolean centralCrest;
    private final double crestU;
    private final double crestV;
    private final double crestScale;
    private final double[] fx = new double[3];
    private final double[] fz = new double[3];
    private final double[] phase = new double[3];
    private static final double[] WEIGHTS = {0.5, 0.3, 0.2};

    private CityHills(long seed, @NotNull CityShape shape, int palaceHalf) {
        Random rand = new Random(seed);
        this.palaceHalf = palaceHalf;
        if (palaceHalf > 0) {
            this.amplitude = 12.0 + rand.nextDouble() * 8.0;
        }
        else if (shape.radius() >= 450) {
            this.amplitude = 10.0 + rand.nextDouble() * 8.0;
        }
        else {
            this.amplitude = 8.0 + rand.nextDouble() * 6.0;
        }

        this.centralCrest = palaceHalf == 0 && rand.nextBoolean();
        if (centralCrest) {
            this.crestU = (rand.nextDouble() - 0.5) * shape.radius() * 0.35;
            this.crestV = (rand.nextDouble() - 0.5) * shape.radius() * 0.35;
            this.crestScale = Math.max(160.0, shape.radius() * 0.75);
        }
        else {
            this.crestU = 0;
            this.crestV = 0;
            this.crestScale = 1.0;
        }

        double baseAngle = rand.nextDouble() * Math.PI * 2.0;
        double[] minWaves = {240.0, 190.0, 160.0};
        double[] spanWaves = {100.0, 80.0, 60.0};
        for (int i = 0; i < 3; i++) {
            double wavelength = minWaves[i] + rand.nextDouble() * spanWaves[i];
            double angle = baseAngle + i * (Math.PI / 3.0) + (rand.nextDouble() - 0.5) * 0.5;
            double freq = 2.0 * Math.PI / wavelength;
            this.fx[i] = freq * Math.cos(angle);
            this.fz[i] = freq * Math.sin(angle);
            this.phase[i] = rand.nextDouble() * Math.PI * 2.0;
        }
    }

    static @Nullable CityHills maybe(long seed, @NotNull CityShape shape, boolean riverNearPalace) {
        Random rand = new Random(seed);
        if (rand.nextDouble() >= HILLY_CHANCE) {
            return null;
        }
        int palace = palaceHalf(shape);
        // Keep palace cities flat when a river hugs the palace walls
        if (palace > 0 && riverNearPalace) {
            return null;
        }
        return new CityHills(rand.nextLong(), shape, palace);
    }

    static int palaceHalf(@NotNull CityShape shape) {
        int palace = 0;
        for (int k = 0; k < shape.districts.length; k++) {
            if (shape.districts[k] == District.PALACE || shape.districts[k] == District.INNER_PALACE) {
                palace = Math.max(palace, shape.half[k]);
            }
        }
        return palace;
    }

    double offset(int u, int v, double riverDist) {
        double wave = 0.0;
        for (int i = 0; i < 3; i++) {
            wave += WEIGHTS[i] * Math.cos(u * fx[i] + v * fz[i] + phase[i]);
        }
        double rolling = 0.5 * (wave + 1.0);

        double raw;
        if (palaceHalf > 0) {
            double dx = Math.max(0.0, Math.abs(u) - (palaceHalf + PALACE_LEDGE));
            double dz = Math.max(0.0, Math.abs(v) - (palaceHalf + PALACE_LEDGE));
            double outside = Math.hypot(dx, dz);
            if (outside <= 0.0) {
                raw = amplitude;
            }
            else {
                double t = Math.min(1.0, outside / PALACE_FALLOFF);
                double terrace = 1.0 - t * t * (3.0 - 2.0 * t);
                raw = amplitude * (terrace + (1.0 - terrace) * 0.65 * rolling);
            }
        }
        else if (centralCrest) {
            double r = Math.hypot(u - crestU, v - crestV) / crestScale;
            double dome = Math.exp(-r * r * 1.5);
            raw = amplitude * (0.55 * dome + 0.45 * rolling);
        }
        else {
            raw = amplitude * rolling;
        }

        if (riverDist < RIVER_FLAT + RIVER_BLEND) {
            if (riverDist <= RIVER_FLAT) {
                return 0.0;
            }
            double t = (riverDist - RIVER_FLAT) / RIVER_BLEND;
            raw *= t * t * (3.0 - 2.0 * t);
        }
        return raw;
    }
}

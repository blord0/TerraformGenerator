package org.terraform.structure.chinacity;

import org.jetbrains.annotations.NotNull;

import java.util.Random;

/**
 * The crooked lines of one city: where each district ends, and how the avenues
 * bend.
 * <br>
 * A district's edge is drawn outwards from the one inside it, by a depth that
 * swells and shrinks going round, and the corners are cut back unevenly. The
 * depth is never nothing, so a district is ringed by the next poorer one
 * whatever the numbers come out as.
 */
public final class CityShape {
    // Points going round at which each edge is worked out
    private static final int SAMPLES = 4096;
    // Blocks between an avenue's bends
    private static final int BEND = 48;

    final int[] half;
    final District[] districts;
    private final double[][] edges;
    private final int[] maxReach;
    private final double[] alongZ, alongX;
    private final int bendOrigin;
    private final int radius;

    /**
     * @param half the average radius of each district, innermost first; half
     *             the width of the palaces, which are square
     */
    public CityShape(int[] half, District @NotNull [] districts, long seed) {
        this.half = half;
        this.districts = districts;
        this.edges = new double[half.length][SAMPLES];
        double[] maxEdge = new double[half.length];
        Random rand = new Random(seed);

        double[][] jitter = new double[half.length][];
        for (int k = 0; k < half.length; k++) {
            jitter[k] = noise(rand, 9 + rand.nextInt(6));
        }
        // Great bulges and hollows that the outer rings follow, and small nooks
        double[] swell = noise(rand, 5 + rand.nextInt(4));
        double[] fine = noise(rand, 29 + rand.nextInt(12));

        double furthest = 0;
        for (int i = 0; i < SAMPLES; i++) {
            double s = 8.0 * i / SAMPLES;
            // How much longer the line from the centre is here than it is to
            // the middle of a side of the square
            double t = Math.abs(s - (2 * Math.floor(s / 2) + 1));
            double slant = Math.sqrt(1 + t * t);
            for (int k = 0; k < half.length; k++) {
                District d = districts[k];
                int depth = k == 0 ? half[0] : half[k] - half[k - 1];
                double rough = depth * waver(d) * (0.7 * sample(jitter[k], s) + 0.3 * sample(fine, s));
                if (d == District.OUTSKIRTS) {
                    // A ragged band round whatever is inside it
                    edges[k][i] = (k == 0 ? 0 : edges[k - 1][i]) + depth + rough;
                }
                else if (square(k)) {
                    edges[k][i] = half[k];
                }
                else {
                    // Rounder and rougher the further out
                    double out = half[k] * (1 + swell(d) * sample(swell, s)) / (1 + roundness(d) * (slant - 1))
                                 + rough;
                    edges[k][i] = k == 0 ? out : Math.max(out, edges[k - 1][i] + depth * 0.5);
                }
                if (edges[k][i] > maxEdge[k]) {
                    maxEdge[k] = edges[k][i];
                }
            }
            furthest = Math.max(furthest, edges[half.length - 1][i]);
        }
        this.maxReach = new int[half.length];
        for (int k = 0; k < half.length; k++) {
            this.maxReach[k] = (int) Math.ceil(maxEdge[k]) + 1;
        }
        this.radius = (int) Math.ceil(furthest) + 1;
        this.bendOrigin = radius / BEND + 2;
        this.alongZ = bends(rand);
        this.alongX = bends(rand);
    }

    /**
     * @return whether district k is exactly square, as the palaces are
     */
    public boolean square(int k) {
        return districts[k] == District.INNER_PALACE || districts[k] == District.PALACE;
    }

    int maxReach(int k) {
        return maxReach[k];
    }

    // From 0 for a square edge to 1 for a round one
    private static double roundness(@NotNull District d) {
        return switch (d) {
            case INNER_PALACE, PALACE -> 0;
            case RICH -> 0.08;
            case MIDDLE -> 0.3;
            case SLUM, OUTSKIRTS -> 0.55;
        };
    }

    private static double swell(@NotNull District d) {
        return switch (d) {
            case INNER_PALACE, PALACE, RICH -> 0;
            case MIDDLE -> 0.06;
            case SLUM, OUTSKIRTS -> 0.18;
        };
    }

    private static double[] noise(@NotNull Random rand, int points) {
        double[] out = new double[points];
        for (int i = 0; i < points; i++) {
            out[i] = rand.nextDouble() * 2 - 1;
        }
        return out;
    }

    // Smoothly between the points, and back round to the first
    private static double sample(double[] points, double s) {
        double at = s * points.length / 8;
        int i = (int) at;
        double t = at - i;
        t = t * t * (3 - 2 * t);
        return points[i % points.length] * (1 - t) + points[(i + 1) % points.length] * t;
    }

    private double[] bends(@NotNull Random rand) {
        return noise(rand, bendOrigin * 2 + 1);
    }

    /**
     * @return a bound on how far out the city can reach, whatever its outline
     */
    static int furthestPossible(int[] half, District @NotNull [] districts) {
        int last = half.length - 1;
        int depth = last == 0 ? half[0] : half[last] - half[last - 1];
        // The slum inside the outskirts is what swells the most
        int inside = last < 2 ? half[0] : half[last - 1] - half[last - 2];
        return (int) Math.ceil(half[last] * 1.2 + inside * 0.3 + depth * waver(districts[last])) + 2;
    }

    // How ragged a ring's edge is, as a share of its depth
    private static double waver(@NotNull District d) {
        return switch (d) {
            case INNER_PALACE, PALACE, RICH -> 0;
            case MIDDLE -> 0.07;
            case SLUM -> 0.3;
            case OUTSKIRTS -> 0.6;
        };
    }

    // How far an avenue strays while crossing a district
    private static double bend(@NotNull District d) {
        return switch (d) {
            case INNER_PALACE, PALACE -> 0;
            case RICH -> 5;
            case MIDDLE -> 10;
            case SLUM, OUTSKIRTS -> 16;
        };
    }

    /**
     * @return a distance from the centre that nothing in the city is beyond
     */
    public int radius() {
        return radius;
    }

    // Position around the square: 0 to 8, clockwise from the north west
    private static double around(int u, int v) {
        double d = Math.max(Math.abs(u), Math.abs(v));
        if (d == 0) {
            return 1;
        }
        if (-v >= Math.abs(u)) {
            return u / d + 1;
        }
        if (u >= Math.abs(v)) {
            return v / d + 3;
        }
        if (v >= Math.abs(u)) {
            return 5 - u / d;
        }
        return 7 - v / d;
    }

    /**
     * @return how far out district k reaches in the direction of this column
     */
    public int reach(int k, int u, int v) {
        double at = around(u, v) * SAMPLES / 8;
        int i = (int) at;
        double t = at - i;
        return (int) Math.round(edges[k][i % SAMPLES] * (1 - t) + edges[k][(i + 1) % SAMPLES] * t);
    }

    /**
     * @return how many blocks inside the edge of district k this column is, negative outside it
     */
    public int depth(int k, int u, int v) {
        return reach(k, u, v) - Math.max(Math.abs(u), Math.abs(v));
    }

    /**
     * @return the index of the district here, innermost first, or -1 outside the city
     */
    public int index(int u, int v) {
        if (Math.abs(u) > radius || Math.abs(v) > radius) {
            return -1;
        }
        for (int k = 0; k < half.length; k++) {
            if (depth(k, u, v) >= 0) {
                return k;
            }
        }
        return -1;
    }

    /**
     * @return the index of the wall this column is part of, or -1
     */
    public int wallAt(int u, int v) {
        int k = index(u, v);
        if (k < 0) {
            return -1;
        }
        int thick = districts[k].wall;
        if (thick == 0 || depth(k, u, v) > 3 * thick + 6) {
            return -1;
        }
        // Anything within a wall's thickness of the edge, so that a slanting
        // stretch has no gaps in it
        for (int a = -thick; a <= thick; a++) {
            for (int b = -thick; b <= thick; b++) {
                int other = index(u + a, v + b);
                if (other < 0 || other > k) {
                    return k;
                }
            }
        }
        return -1;
    }

    private double avenue(double[] knots, int t) {
        double at = (double) t / BEND + bendOrigin;
        int i = Math.max(0, Math.min(knots.length - 2, (int) Math.floor(at)));
        double f = Math.max(0, Math.min(1, at - i));
        double noise = knots[i] * (1 - f) + knots[i + 1] * f;

        // Grows from one district's bend to the next's, and is nothing at the
        // crossroads or within the palace
        int dist = Math.abs(t);
        int k = 0;
        while (k < half.length - 1 && dist > half[k]) {
            k++;
        }
        double from = k == 0 ? 0 : bend(districts[k - 1]);
        int start = k == 0 ? 0 : half[k - 1];
        double grown = Math.max(0, Math.min(1, (dist - start) / 48.0));
        return noise * (from + (bend(districts[k]) - from) * grown);
    }

    /**
     * @return how far east of the centre line the north-south avenue runs at v
     */
    public int avenueU(int v) {
        return (int) Math.round(avenue(alongZ, v));
    }

    /**
     * @return how far south of the centre line the east-west avenue runs at u
     */
    public int avenueV(int u) {
        return (int) Math.round(avenue(alongX, u));
    }

    /**
     * @return blocks from the middle of the nearer avenue
     */
    public int avenueOffset(int u, int v) {
        return Math.min(Math.abs(u - avenueU(v)), Math.abs(v - avenueV(u)));
    }
}

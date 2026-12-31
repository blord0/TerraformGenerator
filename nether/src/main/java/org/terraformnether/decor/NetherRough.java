package org.terraformnether.decor;

import org.terraformnether.NetherTerrain;

/**
 * Makes the edges of round things uneven.
 */
final class NetherRough {

    private NetherRough() {
    }

    /**
     * @return about -1 to 1, changing every few blocks
     */
    static double at(NetherTerrain terrain, int x, int z) {
        return terrain.noise().sampleSurface2D(x, z, 4.0);
    }
}

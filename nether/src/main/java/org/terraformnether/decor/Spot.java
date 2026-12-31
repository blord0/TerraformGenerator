package org.terraformnether.decor;

/**
 * The open space between a floor and a ceiling in one column.
 *
 * @param floorY   the highest solid block below
 * @param ceilingY the lowest solid block above
 * @param overLava whether the floor is under the lava sea
 */
public record Spot(int x, int z, int floorY, int ceilingY, boolean overLava) {

    public int height() {
        return ceilingY - floorY - 1;
    }
}

package org.terraform.structure.chinacity;

/**
 * The districts of a city, from the centre outwards. A city always ends in the
 * slum with its sparse outskirts around it, and has every district between its
 * core and the slum.
 */
public enum District {
    // wall thickness, width of the streets beside walls, half width of the
    // avenue, and one in how many plots is left as a square (0 for none)

    // The emperor's own compound, moated
    INNER_PALACE(3, 8, 7, 0),
    // The outer palace, where the business of government is done
    PALACE(3, 10, 7, 0),
    RICH(2, 6, 5, 5),
    MIDDLE(2, 4, 3, 14),
    SLUM(0, 2, 1, 0),
    // Scattered shacks and vegetable patches beyond the last wall
    OUTSKIRTS(0, 2, 1, 0);

    public final int wall;
    public final int lane;
    public final int avenue;
    public final int squares;

    District(int wall, int lane, int avenue, int squares) {
        this.wall = wall;
        this.lane = lane;
        this.avenue = avenue;
        this.squares = squares;
    }
}

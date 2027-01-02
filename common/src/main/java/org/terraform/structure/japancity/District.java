package org.terraform.structure.japancity;

/**
 * The districts of a Japanese castle town, from the centre outwards. A town
 * always ends in the townspeople's quarter with farmland around it, and has
 * every district between its core and that.
 */
public enum District {
    // wall thickness, width of the streets beside walls, half width of the
    // avenue, and one in how many plots is left as a square (0 for none)

    // The keep, its baileys, ramparts and moats
    CASTLE(0, 4, 5, 0),
    // Walled residences and their gardens
    SAMURAI(2, 5, 4, 9),
    // Merchants' town houses
    MERCHANT(0, 3, 3, 14),
    // Row houses of the townspeople
    COMMONER(0, 2, 2, 0),
    // Cramped shanties and narrow alleys beyond the commoner quarter
    SLUM(0, 2, 1, 0),
    // Paddies, farmsteads and shrines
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

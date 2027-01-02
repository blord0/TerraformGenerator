package org.terraform.backrooms;

/**
 * Where a food room or landmark stands: its middle, and how far it goes each way
 */
record Footprint(int x, int z, int halfX, int halfZ) {
    /**
     * Blocks in from the edge, 0 on it and less than that outside
     */
    int fromEdge(int atX, int atZ) {
        return Math.min(halfX - Math.abs(atX - x), halfZ - Math.abs(atZ - z));
    }
}

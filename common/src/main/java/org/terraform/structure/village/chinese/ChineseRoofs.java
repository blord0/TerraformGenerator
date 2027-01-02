package org.terraform.structure.village.chinese;

import org.bukkit.Material;
import org.jetbrains.annotations.NotNull;

/**
 * Tiled roofs that sweep shallow at the eaves and turn up at the corners
 */
final class ChineseRoofs {
    private static final Material TILE = Material.DEEPSLATE_TILES;
    private static final Material TILE_STAIRS = Material.DEEPSLATE_TILE_STAIRS;
    private static final Material TILE_SLAB = Material.DEEPSLATE_TILE_SLAB;
    static final Material PLASTER = Material.CALCITE;

    private ChineseRoofs() {
    }

    /**
     * A gabled roof, the overhang included in the bounds
     *
     * @param alongR true if the ridge runs left to right rather than front to back
     * @param a0 start of the ridge, a1 its end
     * @param b0 one eave, b1 the other
     * @param y height of the eaves, just above the walls
     */
    static void gabled(@NotNull VillageFrame fr, boolean alongR, int a0, int a1, int b0, int b1, int y) {
        int span = b1 - b0;
        for (int a = a0; a <= a1; a++) {
            boolean end = a == a0 || a == a1;
            boolean gable = a == a0 + 1 || a == a1 - 1;
            for (int b = b0; b <= b1; b++) {
                int d = Math.min(b - b0, b1 - b);
                int r = alongR ? a : b;
                int f = alongR ? b : a;
                if (d == 0) {
                    if (end) {
                        // Upturned corner
                        fr.set(r, y, f, TILE);
                        fr.slab(r, y + 1, f, TILE_SLAB, false);
                    }
                    else {
                        fr.slab(r, y, f, TILE_SLAB, false);
                    }
                    continue;
                }
                if (gable) {
                    for (int h = y; h <= y + d - 2; h++) {
                        fr.set(r, h, f, PLASTER);
                    }
                }
                int top = y + d - 1;
                boolean ridge = d == span / 2;
                if (ridge && span % 2 == 0) {
                    fr.set(r, top, f, TILE);
                }
                else {
                    boolean low = b - b0 < b1 - b;
                    fr.stair(r, top, f, TILE_STAIRS, alongR
                                                     ? (low ? VillageFrame.FRONT : VillageFrame.BACK)
                                                     : (low ? VillageFrame.RIGHT : VillageFrame.LEFT));
                }
                if (ridge) {
                    // The ridge ends curl up
                    if (end) {
                        fr.set(r, top + 1, f, TILE);
                        fr.slab(r, top + 2, f, TILE_SLAB, false);
                    }
                    else {
                        fr.slab(r, top + 1, f, TILE_SLAB, false);
                    }
                }
            }
        }
    }

    // One square tier, as on the pagoda and the well
    static void square(@NotNull VillageFrame fr, int half, int y) {
        for (int r = -half; r <= half; r++) {
            for (int f = -half; f <= half; f++) {
                boolean rEdge = Math.abs(r) == half;
                boolean fEdge = Math.abs(f) == half;
                if (rEdge && fEdge) {
                    fr.set(r, y, f, TILE);
                    fr.slab(r, y + 1, f, TILE_SLAB, false);
                }
                else if (fEdge) {
                    fr.stair(r, y, f, TILE_STAIRS, f < 0 ? VillageFrame.FRONT : VillageFrame.BACK);
                }
                else if (rEdge) {
                    fr.stair(r, y, f, TILE_STAIRS, r < 0 ? VillageFrame.RIGHT : VillageFrame.LEFT);
                }
                else {
                    fr.set(r, y, f, Material.DARK_OAK_PLANKS);
                }
            }
        }
    }
}

package org.terraform.structure.japancity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.japancity.buildings.JapanFrame.*;

/**
 * A Shinto shrine precinct: vermilion torii gates over a stone-paved sando,
 * stone lanterns, temizuya water pavilion, trees and a raised haiden hall.
 */
public final class Shrine {
    private Shrine() {
    }

    public static void build(@NotNull PopulatorDataAbstract data,
                             @NotNull Random rand,
                             int minX,
                             int minZ,
                             int sizeX,
                             int sizeZ,
                             int groundY,
                             @NotNull BlockFace front)
    {
        JapanFrame fr = new JapanFrame(data, minX, minZ, sizeX, sizeZ, groundY, front);
        fr.ground(Material.MOSS_BLOCK, 15);
        int mid = fr.width / 2;
        if (fr.width < 7 || fr.depth < 9) {
            fr.stoneLantern(mid, fr.depth / 2);
            fr.finish();
            return;
        }
        int back = fr.depth - 1;
        for (int d = 0; d <= back - 6; d++) {
            fr.set(mid, 0, d, d % 2 == 0 ? Material.STONE_BRICKS : Material.POLISHED_ANDESITE);
            fr.set(mid - 1, 0, d, Material.GRAVEL);
            fr.set(mid + 1, 0, d, Material.GRAVEL);
        }
        torii(fr, mid, 1);
        if (back >= 14) {
            torii(fr, mid, 5);
        }
        for (int d = 3; d <= back - 7; d += 4) {
            fr.stoneLantern(mid - 2, d);
            fr.stoneLantern(mid + 2, d);
        }

        // Small covered temizuya purification basin on wide shrine grounds
        if (fr.width >= 11 && back >= 12) {
            temizuya(fr, 1, 4);
        }

        // Raised stone plinth with vermilion steps and side railings
        int p0 = Math.max(1, mid - 3);
        int p1 = Math.min(fr.width - 2, mid + 3);
        fr.fill(p0, p1, 1, 1, back - 5, back - 1, Material.STONE_BRICKS);
        fr.stair(mid, 1, back - 6, Material.STONE_BRICK_STAIRS, BACK);
        fr.joined(mid - 1, 2, back - 5, Material.MANGROVE_FENCE);
        fr.joined(mid + 1, 2, back - 5, Material.MANGROVE_FENCE);

        // Wooden haiden hall with vermilion pillars and white plaster panels
        int h0 = Math.max(p0 + 1, mid - 2);
        int h1 = Math.min(p1 - 1, mid + 2);
        fr.fill(h0, h1, 2, 4, back - 4, back - 1, Material.CALCITE);
        fr.fill(h0 + 1, h1 - 1, 2, 4, back - 4, back - 2, Material.AIR);
        for (int side : new int[] {h0, h1}) {
            fr.fill(side, side, 2, 4, back - 4, back - 4, Material.STRIPPED_MANGROVE_LOG);
            fr.fill(side, side, 2, 4, back - 1, back - 1, Material.STRIPPED_MANGROVE_LOG);
        }
        fr.fill(h0, h1, 4, 4, back - 4, back - 4, Material.MANGROVE_PLANKS);
        fr.lantern(mid, 2, back - 2, false);
        fr.set(mid, 3, back - 4, Material.BELL);
        fr.facing(mid, 2, back - 4, Material.BARREL, BlockFace.UP);

        Tiles roof = switch (rand.nextInt(3)) {
            case 0 -> VERDIGRIS;
            case 1 -> BARK;
            default -> DARK;
        };
        fr.irimoyaRoof(h0 - 2, h1 + 2, back - 5, back, 5, roof, CLASSIC_WHITE);

        if (fr.width >= 11) {
            fr.tree(1, back - 3, rand.nextInt(3));
            fr.tree(fr.width - 2, back - 3, rand.nextInt(3));
            fr.tree(fr.width - 2, 4, 2);
            fr.bamboo(fr.width - 2, 1, 4);
        }
        fr.finish();
    }

    // Covered wooden water purification basin beside the shrine approach
    private static void temizuya(JapanFrame fr, int r0, int d0) {
        fr.fill(r0, r0 + 2, 0, 0, d0, d0 + 2, Material.COBBLESTONE);
        fr.fill(r0, r0, 1, 3, d0, d0, Material.STRIPPED_MANGROVE_LOG);
        fr.fill(r0 + 2, r0 + 2, 1, 3, d0, d0, Material.STRIPPED_MANGROVE_LOG);
        fr.fill(r0, r0, 1, 3, d0 + 2, d0 + 2, Material.STRIPPED_MANGROVE_LOG);
        fr.fill(r0 + 2, r0 + 2, 1, 3, d0 + 2, d0 + 2, Material.STRIPPED_MANGROVE_LOG);
        fr.data(r0 + 1, 1, d0 + 1, "minecraft:water_cauldron[level=3]");
        fr.hipRoof(r0, r0 + 2, d0, d0 + 2, 4, BARK, 99);
    }

    private static void torii(JapanFrame fr, int mid, int d) {
        for (int side : new int[] {mid - 2, mid + 2}) {
            fr.set(side, 1, d, Material.POLISHED_BLACKSTONE);
            fr.fill(side, side, 2, 4, d, d, Material.STRIPPED_MANGROVE_LOG);
        }
        fr.fill(mid - 3, mid + 3, 4, 4, d, d, Material.MANGROVE_PLANKS);
        fr.set(mid, 5, d, Material.MANGROVE_PLANKS);
        fr.fill(mid - 3, mid + 3, 6, 6, d, d, Material.MANGROVE_PLANKS);
        fr.set(mid - 2, 5, d, Material.STRIPPED_MANGROVE_LOG);
        fr.set(mid + 2, 5, d, Material.STRIPPED_MANGROVE_LOG);
        for (int r = mid - 3; r <= mid + 3; r++) {
            fr.slab(r, 7, d, Material.POLISHED_BLACKSTONE_SLAB, false);
        }
        // Ends of the top beam lift
        fr.slab(mid - 3, 7, d, Material.POLISHED_BLACKSTONE_SLAB, true);
        fr.slab(mid + 3, 7, d, Material.POLISHED_BLACKSTONE_SLAB, true);
    }
}

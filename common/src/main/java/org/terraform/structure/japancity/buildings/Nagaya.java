package org.terraform.structure.japancity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.japancity.buildings.JapanFrame.*;

/**
 * Commoner rowhouses (nagaya), artisan courtyard rows, and paired loft cottages
 * that fill the townspeople's quarter with varied rooflines and street detail.
 */
public final class Nagaya {
    private static final WallPalette[] PALETTES = {
            WARM_PLASTER, DARK_CEDAR, CLASSIC_WHITE, EARTH_PLASTER
    };

    private static final Tiles[] ROOF_TILES = {
            BARK, GREY, CEDAR, DARK
    };

    private Nagaya() {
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
        fr.ground(Material.GRAVEL, 15);
        if (fr.width < 5 || fr.depth < 6) {
            fr.stoneLantern(fr.width / 2, fr.depth / 2);
            fr.finish();
            return;
        }

        if (fr.depth >= 13 && fr.width >= 7) {
            // Deep plot: front street row + narrow timber-gated passage + back alley with shared well
            int a = fr.depth / 2 - 1;
            row(fr, rand, 2, fr.width - 1, 1, a, true);
            row(fr, rand, 0, fr.width - 1, a + 3, fr.depth - 1, false);
            // Passage gate beam & shared courtyard well in the alley
            fr.fill(0, 1, 1, 3, 1, 1, Material.AIR);
            fr.fill(0, 0, 1, 3, 1, 1, TIMBER);
            fr.fill(0, 1, 4, 4, 1, 1, TIMBER);
            fr.lantern(1, 3, 1, true);
            alleyWell(fr, rand, fr.width / 2, a + 1);
        }
        else if (fr.width >= 10 && rand.nextInt(3) == 0) {
            // Paired staggered cottages with different heights and roofs
            int split = fr.width / 2;
            row(fr, rand, 0, split, 1, Math.min(fr.depth - 1, 9), true);
            row(fr, rand, split, fr.width - 1, 2, Math.min(fr.depth - 1, 11), false);
        }
        else {
            row(fr, rand, 0, fr.width - 1, 1, Math.min(fr.depth - 1, 11), true);
        }
        fr.finish();
    }

    private static void row(JapanFrame fr, Random rand, int r0, int r1, int d0, int d1, boolean streetFacing) {
        if (r1 - r0 < 3 || d1 - d0 < 4) {
            return;
        }
        WallPalette p = PALETTES[rand.nextInt(PALETTES.length)];
        Tiles tiles = ROOF_TILES[rand.nextInt(ROOF_TILES.length)];
        boolean upper = rand.nextBoolean();
        int eave = upper ? 8 : 5;

        fr.fill(r0, r1, 0, 0, d0, d1, p.floor());
        fr.walls(r0, r1, d0, d1, 1, 4, p, false);
        if (upper) {
            fr.fill(r0 + 1, r1 - 1, 4, 4, d0 + 1, d1 - 1, p.floor());
            fr.walls(r0, r1, d0, d1, 5, 7, p, false);
            if (d0 >= 1) {
                // Projecting pent eave over the ground-floor doors
                fr.pentRoof(r0, r1, d0 - 1, 4, tiles, p.shutter());
            }
        }
        if (r1 - r0 >= 8 && rand.nextInt(3) == 0) {
            fr.irimoyaRoof(r0 - 1, r1 + 1, d0 - 1, d1 + 1, eave, tiles, p);
        }
        else {
            fr.gableRoof(r0 - 1, r1 + 1, d0 - 1, d1 + 1, eave, tiles, p);
        }

        int units = Math.max(1, (r1 - r0) / 4);
        Material noren = NOREN_BANNERS[rand.nextInt(NOREN_BANNERS.length)];
        for (int i = 0; i < units; i++) {
            int u0 = r0 + i * (r1 - r0) / units;
            int u1 = r0 + (i + 1) * (r1 - r0) / units;
            unit(fr, rand, p, u0, u1, d0, d1, upper, eave, streetFacing && i % 2 == 0, noren);
        }
    }

    // One household between two party walls
    private static void unit(JapanFrame fr,
                             Random rand,
                             WallPalette p,
                             int u0,
                             int u1,
                             int d0,
                             int d1,
                             boolean upper,
                             int eave,
                             boolean shopUnit,
                             Material noren)
    {
        int mid = (u0 + u1) / 2;
        for (int d = d0 + 1; d < d1; d++) {
            fr.fill(u0, u0, 1, eave - 1, d, d, p.plaster());
            fr.fill(u1, u1, 1, eave - 1, d, d, p.plaster());
        }
        fr.fill(u0, u0, 1, eave - 1, d0, d0, p.timber());
        fr.fill(u1, u1, 1, eave - 1, d0, d0, p.timber());

        // Front lattice window beside the door with wooden shutter
        if (mid - 1 > u0) {
            fr.joined(mid - 1, 2, d0, p.lattice());
            fr.trapdoor(mid - 1, 2, d0 - 1, p.shutter(), LEFT, true, false);
        }
        if (mid + 1 < u1) {
            fr.joined(mid + 1, 2, d0, p.lattice());
        }

        fr.door(mid, 1, d0, p.door(), BACK);
        if (shopUnit && d0 > 0) {
            fr.noren(mid, 3, d0 - 1, noren, FRONT);
        }
        if (rand.nextBoolean() && d0 > 0) {
            if (upper) {
                fr.lantern(mid, 3, d0 - 1, true);
            }
            else {
                fr.lanternBracket(mid, 4, d0 - 1, p.timber());
            }
        }

        // Occasional street-side barrel or potted plant
        if (d0 > 0 && u0 + 1 != mid && rand.nextInt(3) == 0) {
            if (rand.nextBoolean()) {
                fr.facing(u0 + 1, 1, d0 - 1, Material.BARREL, BlockFace.UP);
            }
            else {
                fr.set(u0 + 1, 1, d0 - 1, POTTED_PLANTS[rand.nextInt(POTTED_PLANTS.length)]);
            }
        }

        fr.lantern(u0 + 1, 1, d0 + 1, false);
        fr.bed(u0 + 1, 1, d1 - 1);
        if (upper) {
            for (int h = 1; h <= 4; h++) {
                fr.facing(u1 - 1, h, d1 - 1, Material.LADDER, FRONT);
            }
            fr.bed(u0 + 1, 5, d1 - 1);
            fr.lantern(u0 + 1, 5, d0 + 1, false);
            if (mid > u0 && mid < u1) {
                fr.joined(mid, 6, d0, p.lattice());
            }
        }
        else {
            fr.facing(u1 - 1, 1, d1 - 1, Material.BARREL, BlockFace.UP);
            if (u1 - u0 >= 4) {
                fr.set(mid, 1, d1 - 1, rand.nextBoolean() ? Material.CRAFTING_TABLE : Material.LOOM);
            }
        }
        if (rand.nextInt(3) == 0) {
            fr.villager(mid, 1, d0 + 1);
        }
    }

    // Shared communal well and washing tub in the narrow back alley
    private static void alleyWell(JapanFrame fr, Random rand, int r, int d) {
        fr.set(r, 0, d, Material.COBBLESTONE);
        fr.data(r, 1, d, "minecraft:water_cauldron[level=3]");
        if (r + 1 < fr.width - 1) {
            fr.facing(r + 1, 1, d, Material.BARREL, BlockFace.UP);
        }
        if (r - 1 > 0 && rand.nextBoolean()) {
            fr.set(r - 1, 1, d, POTTED_PLANTS[rand.nextInt(POTTED_PLANTS.length)]);
        }
    }
}

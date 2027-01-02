package org.terraform.structure.japancity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.japancity.buildings.JapanFrame.*;

/**
 * Machiya on the merchant streets: drapers, workshops, tea houses, ryokan inns,
 * apothecaries and market stalls with varied rooflines, awnings and courtyards.
 */
public final class TownHouse {
    private enum Trade {
        MERCHANT, WORKSHOP, TEA_HOUSE, INN, APOTHECARY, MARKET_STALL
    }

    private static final WallPalette[] PALETTES = {
            CLASSIC_WHITE, WARM_PLASTER, DARK_CEDAR, BAMBOO_CREAM
    };

    private static final Tiles[] ROOF_TILES = {
            DARK, GREY, BLACK, BARK, WEATHERED
    };

    private static final Material[] AWNING_COLORS = {
            Material.BLUE_WOOL, Material.RED_WOOL, Material.CYAN_WOOL,
            Material.BROWN_WOOL, Material.WHITE_WOOL
    };

    private static final Material[] AWNING_CARPETS = {
            Material.BLUE_CARPET, Material.RED_CARPET, Material.CYAN_CARPET,
            Material.BROWN_CARPET, Material.WHITE_CARPET
    };

    private TownHouse() {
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
        fr.ground(Material.GRAVEL, 18);
        if (fr.width < 7 || fr.depth < 9) {
            fr.stoneLantern(fr.width / 2, fr.depth / 2);
            fr.finish();
            return;
        }

        Trade trade = Trade.values()[rand.nextInt(Trade.values().length)];
        WallPalette p = PALETTES[rand.nextInt(PALETTES.length)];
        Tiles tiles = switch (trade) {
            case TEA_HOUSE -> rand.nextBoolean() ? VERDIGRIS : DARK;
            case INN -> rand.nextBoolean() ? BLACK : DARK;
            case MARKET_STALL -> rand.nextBoolean() ? BARK : CEDAR;
            default -> ROOF_TILES[rand.nextInt(ROOF_TILES.length)];
        };
        int colorIdx = rand.nextInt(AWNING_COLORS.length);
        Material norenBanner = NOREN_BANNERS[colorIdx % NOREN_BANNERS.length];

        boolean upper = trade == Trade.INN
                        || (trade != Trade.MARKET_STALL && (trade != Trade.WORKSHOP || rand.nextInt(3) == 0)
                            && rand.nextInt(4) != 0);
        boolean irimoya = fr.width >= 11 && (trade == Trade.INN || trade == Trade.TEA_HOUSE || rand.nextInt(3) == 0);

        int r0 = 1;
        int r1 = fr.width - 2;
        int d0 = 2;
        int d1 = Math.min(fr.depth - 2, upper ? 11 : 10);
        int mid = fr.width / 2;

        // Stone threshold and foundation curb along the street front
        for (int r = r0; r <= r1; r++) {
            fr.set(r, 0, d0 - 1, r == mid ? Material.POLISHED_ANDESITE : Material.COBBLESTONE);
        }
        fr.fill(r0, r1, 0, 0, d0, d1, p.floor());
        fr.walls(r0, r1, d0, d1, 1, 4, p, true);

        // Detailed shopfront facade
        shopFacade(fr, rand, trade, p, r0, r1, d0, mid, norenBanner, colorIdx, upper);

        if (upper) {
            fr.fill(r0 + 1, r1 - 1, 4, 4, d0 + 1, d1 - 1, p.floor());
            fr.walls(r0, r1, d0, d1, 5, 8, p, false);

            // Second-floor mushiko-mado (slatted plaster attic windows) or shoji gallery
            upperFacade(fr, trade, p, r0, r1, d0, mid);

            // Projecting hisashi pent roof between first and second storeys
            fr.pentRoof(0, fr.width - 1, d0 - 1, 4, tiles, p.shutter());

            if (irimoya) {
                fr.irimoyaRoof(0, fr.width - 1, d0 - 1, d1 + 1, 9, tiles, p);
            }
            else {
                fr.gableRoof(0, fr.width - 1, d0 - 1, d1 + 1, 9, tiles, p);
                if (fr.width >= 11 && (trade == Trade.INN || rand.nextBoolean())) {
                    fr.frontDormer(mid, d0 - 1, 9, tiles, p);
                }
            }
        }
        else {
            if (irimoya) {
                fr.irimoyaRoof(0, fr.width - 1, d0 - 1, d1 + 1, 5, tiles, p);
            }
            else {
                fr.gableRoof(0, fr.width - 1, d0 - 1, d1 + 1, 5, tiles, p);
            }
            if (trade == Trade.MARKET_STALL || rand.nextBoolean()) {
                shopAwning(fr, r0, r1, d0, mid, p, colorIdx);
            }
            else {
                fr.lanternBracket(mid - 1, 4, d0 - 1, p.timber());
                fr.lanternBracket(mid + 1, 4, d0 - 1, p.timber());
            }
        }

        furnish(fr, rand, trade, p, r0, r1, d0, d1);
        if (upper) {
            upstairs(fr, rand, trade, r0, r1, d0, d1);
        }
        if (fr.depth - d1 >= 5) {
            backGarden(fr, rand, mid, d1, p);
        }
        fr.finish();
    }

    private static void shopFacade(JapanFrame fr,
                                   Random rand,
                                   Trade trade,
                                   WallPalette p,
                                   int r0,
                                   int r1,
                                   int d0,
                                   int mid,
                                   Material norenBanner,
                                   int colorIdx,
                                   boolean upper)
    {
        // Koshi wooden lattice across the street front
        for (int r = r0 + 1; r < r1; r++) {
            if (r == mid) {
                continue;
            }
            if (r == mid - 1 || r == mid + 1) {
                fr.fill(r, r, 1, 3, d0, d0, p.timber());
                continue;
            }
            if (trade == Trade.MARKET_STALL) {
                // Open display counter facing the street
                fr.set(r, 1, d0, p.base());
                fr.set(r, 2, d0, Material.AIR);
                fr.set(r, 3, d0, p.timber());
                fr.trapdoor(r, 1, d0 - 1, p.shutter(), FRONT, false, true);
            }
            else {
                fr.set(r, 1, d0, p.base());
                fr.joined(r, 2, d0, p.lattice());
                fr.set(r, 3, d0, p.timber());
                // Folded wooden amado shutters flanking outer lattice bays
                if (r == r0 + 1) {
                    fr.trapdoor(r, 2, d0 - 1, p.shutter(), LEFT, true, false);
                }
                else if (r == r1 - 1) {
                    fr.trapdoor(r, 2, d0 - 1, p.shutter(), RIGHT, true, false);
                }
            }
        }

        // Entrance doorway with solid-color noren curtain above
        fr.door(mid, 1, d0, p.door(), BACK);
        fr.set(mid, 3, d0, p.timber());
        fr.noren(mid, 3, d0 - 1, norenBanner, FRONT);
        if (mid - 1 > r0 + 1 && (trade == Trade.TEA_HOUSE || trade == Trade.INN || trade == Trade.MERCHANT)) {
            fr.noren(mid - 1, 3, d0 - 1, norenBanner, FRONT);
            fr.noren(mid + 1, 3, d0 - 1, norenBanner, FRONT);
        }

        // Hanging paper lanterns under the eaves
        if (upper) {
            fr.lantern(mid - 1, 3, d0 - 1, true);
            fr.lantern(mid + 1, 3, d0 - 1, true);
            // Only overwrite noren on mid-1/mid+1 if upper lantern occupies it; put noren on mid
            fr.noren(mid, 3, d0 - 1, norenBanner, FRONT);
        }

        // Street-side planter or display bench
        if (r0 + 1 < mid - 1) {
            if (trade == Trade.TEA_HOUSE || trade == Trade.INN) {
                fr.slab(r0 + 1, 1, d0 - 1, Material.MANGROVE_SLAB, false);
                fr.set(r0 + 1, 2, d0 - 1, AWNING_CARPETS[colorIdx]);
            }
            else if (rand.nextBoolean()) {
                fr.set(r0 + 1, 1, d0 - 1, POTTED_PLANTS[rand.nextInt(POTTED_PLANTS.length)]);
            }
        }
    }

    private static void upperFacade(JapanFrame fr, Trade trade, WallPalette p, int r0, int r1, int d0, int mid) {
        if (trade == Trade.INN || trade == Trade.TEA_HOUSE) {
            // Open shoji gallery with low wooden balcony railing on the upper floor
            for (int r = r0 + 1; r < r1; r++) {
                boolean post = (r - r0) % 3 == 0;
                fr.set(r, 5, d0, post ? p.timber() : p.base());
                fr.joined(r, 6, d0, post ? p.timber() : p.shoji());
                fr.joined(r, 7, d0, post ? p.timber() : p.shoji());
                fr.joined(r, 6, d0 - 1, p.lattice());
            }
            fr.lanternBracket(mid, 8, d0 - 1, p.timber());
        }
        else {
            // Mushiko-mado: narrow slatted lattice windows in white/warm plaster
            for (int r = r0 + 1; r < r1; r++) {
                if ((r - r0) % 2 == 1 && r > r0 + 1 && r < r1 - 1) {
                    fr.joined(r, 6, d0, p.lattice());
                    fr.trapdoor(r, 7, d0 - 1, p.shutter(), FRONT, false, true);
                }
            }
        }
    }

    private static void shopAwning(JapanFrame fr, int r0, int r1, int d0, int mid, WallPalette p, int colorIdx) {
        Material mainWool = AWNING_COLORS[colorIdx];
        Material altWool = colorIdx == 4 ? Material.BLUE_WOOL : Material.WHITE_WOOL;
        for (int r = r0; r <= r1; r++) {
            Material cloth = (r - r0) % 2 == 0 ? mainWool : altWool;
            fr.set(r, 4, d0 - 1, cloth);
            fr.trapdoor(r, 4, d0 - 2, p.shutter(), FRONT, false, true);
        }
        fr.joined(r0, 1, d0 - 1, p.lattice());
        fr.joined(r0, 2, d0 - 1, p.lattice());
        fr.joined(r0, 3, d0 - 1, p.lattice());
        fr.joined(r1, 1, d0 - 1, p.lattice());
        fr.joined(r1, 2, d0 - 1, p.lattice());
        fr.joined(r1, 3, d0 - 1, p.lattice());
        fr.lantern(mid - 1, 3, d0 - 1, true);
        fr.lantern(mid + 1, 3, d0 - 1, true);
    }

    private static void furnish(JapanFrame fr,
                                Random rand,
                                Trade trade,
                                WallPalette p,
                                int r0,
                                int r1,
                                int d0,
                                int d1)
    {
        int left = r0 + 1;
        int right = r1 - 1;
        int back = d1 - 1;
        fr.lantern(left, 1, d0 + 1, false);
        fr.villager(right, 1, d0 + 1);
        switch (trade) {
            case MERCHANT -> {
                fr.facing(right, 1, back, Material.BARREL, BlockFace.UP);
                fr.facing(right, 2, back, Material.BARREL, FRONT);
                fr.facing(right - 1, 1, back, Material.BARREL, FRONT);
                fr.set(left + 1, 1, back, Material.CHISELED_BOOKSHELF);
                fr.chest(right, 1, back - 1, LEFT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
                fr.set(right, 1, 1, Material.HAY_BLOCK);
                fr.facing(left, 1, 1, Material.BARREL, BlockFace.UP);
            }
            case WORKSHOP -> {
                Material[] benches = {Material.CRAFTING_TABLE, Material.STONECUTTER, Material.LOOM,
                        Material.SMITHING_TABLE, Material.FLETCHING_TABLE, Material.CARTOGRAPHY_TABLE};
                for (int r = left + 1; r <= right; r++) {
                    fr.set(r, 1, back, benches[rand.nextInt(benches.length)]);
                }
                fr.set(left, 1, back - 1, Material.GRINDSTONE);
                fr.chest(right, 1, back - 1, LEFT, TerraLootTable.VILLAGE_TOOLSMITH);
                fr.facing(left, 1, 1, Material.BARREL, BlockFace.UP);
            }
            case TEA_HOUSE -> {
                for (int r = left + 1; r <= right; r += 2) {
                    fr.slab(r, 1, back - 1, Material.DARK_OAK_SLAB, false);
                    fr.set(r, 1, back, Material.RED_CARPET);
                    fr.set(r, 2, back - 1, Material.FLOWER_POT);
                }
                fr.set(right, 1, back, Material.CAULDRON);
                fr.slab(left, 1, 1, Material.MANGROVE_SLAB, false);
                fr.slab(right, 1, 1, Material.MANGROVE_SLAB, false);
            }
            case INN -> {
                fr.fill(left + 1, right - 1, 1, 1, d0 + 2, back - 1, Material.LIME_CARPET);
                fr.slab(right - 1, 1, back - 1, Material.DARK_OAK_SLAB, false);
                fr.facing(right, 1, back, Material.SMOKER, FRONT);
                fr.facing(right - 1, 1, back, Material.BARREL, BlockFace.UP);
                fr.set(left, 1, back, POTTED_PLANTS[rand.nextInt(POTTED_PLANTS.length)]);
            }
            case APOTHECARY -> {
                for (int r = left; r <= right; r++) {
                    fr.set(r, 1, back, r % 2 == 0 ? Material.BOOKSHELF : Material.CHISELED_BOOKSHELF);
                    if (r % 2 == 0) {
                        fr.set(r, 2, back, POTTED_PLANTS[rand.nextInt(POTTED_PLANTS.length)]);
                    }
                }
                fr.set(left + 1, 1, back - 1, Material.BREWING_STAND);
                fr.chest(right, 1, back - 1, LEFT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
            }
            case MARKET_STALL -> {
                for (int r = left; r <= right; r++) {
                    if (r == fr.width / 2) {
                        continue;
                    }
                    fr.facing(r, 1, back, Material.BARREL, BlockFace.UP);
                    if (rand.nextBoolean()) {
                        fr.set(r, 2, back, rand.nextBoolean() ? Material.HAY_BLOCK : Material.MELON);
                    }
                }
                fr.chest(right, 1, back - 1, LEFT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
                fr.data(left, 1, 1, "minecraft:water_cauldron[level=3]");
            }
        }
    }

    private static void upstairs(JapanFrame fr, Random rand, Trade trade, int r0, int r1, int d0, int d1) {
        for (int h = 1; h <= 4; h++) {
            fr.facing(r0 + 1, h, d1 - 1, Material.LADDER, FRONT);
        }
        fr.lantern(r0 + 1, 5, d0 + 1, false);
        if (trade == Trade.INN) {
            for (int r = r1 - 1; r > r0 + 1; r -= 2) {
                fr.bed(r, 5, d1 - 1);
            }
            fr.fill(r0 + 2, r1 - 2, 5, 5, d0 + 2, d1 - 3, Material.LIME_CARPET);
        }
        else {
            fr.bed(r1 - 1, 5, d1 - 1);
            fr.set(r0 + 2, 5, d1 - 1, rand.nextBoolean() ? Material.BOOKSHELF : Material.LOOM);
        }
        fr.chest(r1 - 1, 5, d0 + 1, LEFT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
    }

    // Tsubo-niwa pocket courtyard garden behind the machiya
    private static void backGarden(JapanFrame fr, Random rand, int mid, int d1, WallPalette p) {
        fr.door(mid, 1, d1, p.door(), BACK);
        fr.fill(mid, mid, 1, 2, d1 - 1, d1 - 1, Material.AIR);
        for (int r = 0; r < fr.width; r++) {
            fr.set(r, 1, fr.depth - 1, Material.COBBLESTONE);
            fr.joined(r, 2, fr.depth - 1, p.lattice());
            for (int d = d1 + 1; d < fr.depth - 1; d++) {
                fr.set(r, 0, d, rand.nextInt(3) == 0 ? Material.MOSS_BLOCK : Material.GRASS_BLOCK);
            }
        }
        // Stepping stones to a small water basin
        for (int d = d1 + 1; d < fr.depth - 2; d += 2) {
            fr.set(mid, 0, d, Material.POLISHED_ANDESITE);
        }
        fr.data(mid, 1, fr.depth - 2, "minecraft:water_cauldron[level=3]");
        fr.stoneLantern(1, fr.depth - 3);
        fr.bamboo(1, fr.depth - 2, 3 + rand.nextInt(2));
        if (fr.width >= 9) {
            fr.tree(fr.width - 3, fr.depth - 3, rand.nextInt(3));
        }
    }
}

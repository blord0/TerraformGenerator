package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.chinacity.buildings.MiddleFrame.*;

/**
 * Courtyard houses, shops, inns, workshops and markets on stone paving
 */
public final class MiddlePlots {
    static final Tiles TILES = new Tiles(Material.DEEPSLATE_TILES,
            Material.DEEPSLATE_TILE_STAIRS,
            Material.DEEPSLATE_TILE_SLAB);
    static final Material PLASTER = Material.CALCITE;
    static final Material POST = Material.STRIPPED_MANGROVE_LOG;
    static final Material LATTICE = Material.MANGROVE_FENCE;

    private MiddlePlots() {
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
        MiddleFrame fr = new MiddleFrame(data, minX, minZ, sizeX, sizeZ, groundY, front);
        paving(fr);
        if (fr.width < 7 || fr.depth < 8) {
            lamp(fr, fr.width / 2, fr.depth / 2);
        }
        else if (fr.width < 12 || fr.depth < 12) {
            shops(fr, rand);
        }
        else {
            switch (rand.nextInt(16)) {
                case 0, 1 -> courtyard(fr, rand);
                case 2 -> teahouse(fr);
                case 3 -> market(fr, rand);
                case 4 -> MiddleTrades.marketHall(fr, rand);
                case 5 -> MiddleTrades.apothecary(fr, rand);
                case 6 -> MiddleTrades.noodleHouse(fr, rand);
                case 7 -> MiddleTrades.dyeWorks(fr, rand);
                case 8 -> MiddleTrades.workshop(fr, rand);
                case 9 -> MiddleTrades.inn(fr, rand);
                case 10 -> MiddleTrades.granary(fr, rand);
                case 11 -> MiddleTrades.school(fr, rand);
                case 12 -> MiddleTrades.pottery(fr, rand);
                case 13 -> MiddleTrades.bathhouse(fr, rand);
                default -> shops(fr, rand);
            }
        }
        fr.finish();
    }

    private static void paving(MiddleFrame fr) {
        for (int r = 0; r < fr.width; r++) {
            for (int d = 0; d < fr.depth; d++) {
                boolean edge = r == 0 || d == 0 || r == fr.width - 1 || d == fr.depth - 1;
                fr.set(r, 0, d, edge ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS);
                fr.fill(r, r, 1, 12, d, d, Material.AIR);
            }
        }
    }

    // Plaster walls with red posts at the corners and a red beam on top
    static void walls(MiddleFrame fr, int r0, int r1, int d0, int d1) {
        for (int r = r0; r <= r1; r++) {
            for (int d = d0; d <= d1; d++) {
                boolean rEdge = r == r0 || r == r1;
                boolean dEdge = d == d0 || d == d1;
                if (!rEdge && !dEdge) {
                    fr.set(r, 0, d, Material.SPRUCE_PLANKS);
                    continue;
                }
                fr.set(r, 1, d, rEdge && dEdge ? POST : Material.STONE_BRICKS);
                fr.fill(r, r, 2, 3, d, d, rEdge && dEdge ? POST : PLASTER);
                fr.set(r, 4, d, POST);
            }
        }
    }

    static void lamp(MiddleFrame fr, int r, int d) {
        fr.fence(r, 1, d, LATTICE);
        fr.fence(r, 2, d, LATTICE);
        fr.lantern(r, 3, d, false);
    }

    private static void courtyard(MiddleFrame fr, Random rand) {
        int w = fr.width;
        int back = fr.depth - 2;
        int hallFace = back - 5;
        int mid = w / 2;

        // Compound wall, with the hall standing in the middle of its back side
        for (int r = 0; r < w; r++) {
            compoundWall(fr, r, 1);
            compoundWall(fr, r, back);
        }
        for (int d = 2; d <= back; d++) {
            compoundWall(fr, 0, d);
            compoundWall(fr, w - 1, d);
        }
        // Roofed gate
        fr.fill(mid - 1, mid + 1, 1, 4, 1, 1, POST);
        fr.fill(mid, mid, 1, 2, 1, 1, Material.AIR);
        fr.door(mid, 1, 1, Material.MANGROVE_DOOR, BACK);
        fr.roof(true, mid - 2, mid + 2, 0, 2, 5, () -> TILES, PLASTER);
        fr.lantern(mid - 2, 4, 0, true);
        fr.lantern(mid + 2, 4, 0, true);

        // Main hall
        walls(fr, 2, w - 3, hallFace, back);
        fr.door(mid, 1, hallFace, Material.MANGROVE_DOOR, BACK);
        for (int r : new int[] {mid - 3, mid - 2, mid + 2, mid + 3}) {
            if (r > 2 && r < w - 3) {
                fr.fence(r, 2, hallFace, LATTICE);
            }
        }
        fr.roof(true, 1, w - 2, hallFace - 1, back + 1, 5, () -> TILES, PLASTER);
        fr.fill(3, w - 4, 5, 5, hallFace + 2, hallFace + 2, POST);
        fr.lantern(mid, 4, hallFace + 2, true);
        fr.lantern(mid - 2, 4, hallFace - 1, true);
        fr.lantern(mid + 2, 4, hallFace - 1, true);

        fr.bed(3, 1, back - 1, Material.RED_BED, FRONT);
        fr.bed(w - 4, 1, back - 1, Material.RED_BED, FRONT);
        fr.set(mid - 1, 1, back - 1, Material.BOOKSHELF);
        fr.data(mid - 1, 2, back - 1, "minecraft:flower_pot");
        fr.set(mid, 1, back - 1, Material.CRAFTING_TABLE);
        TerraLootTable[] loot = {
                TerraLootTable.VILLAGE_PLAINS_HOUSE, TerraLootTable.VILLAGE_TAIGA_HOUSE,
                TerraLootTable.VILLAGE_CARTOGRAPHER, TerraLootTable.VILLAGE_MASON
        };
        fr.chest(mid + 1, 1, back - 1, FRONT, loot[rand.nextInt(loot.length)]);
        table(fr, mid, hallFace + 2);
        fr.villager(4, 1, hallFace + 1);
        fr.villager(w - 5, 1, hallFace + 1);

        // Side wing where there is depth for one, otherwise a garden bed
        int wingEnd = hallFace - 3;
        if (wingEnd >= 6) {
            walls(fr, 1, 5, 3, wingEnd);
            int doorD = (3 + wingEnd) / 2;
            fr.door(5, 1, doorD, Material.MANGROVE_DOOR, LEFT);
            fr.fence(5, 2, doorD - 2, LATTICE);
            fr.roof(false, 2, wingEnd + 1, 0, 6, 5, () -> TILES, PLASTER);
            fr.facing(2, 1, 4, Material.CARTOGRAPHY_TABLE, RIGHT);
            fr.facing(2, 1, wingEnd - 1, Material.BARREL, BlockFace.UP);
            fr.data(2, 1, doorD, "minecraft:lantern");
        }
        else {
            garden(fr, rand, 2, hallFace - 2);
        }
        garden(fr, rand, w - 4, hallFace - 2);
    }

    private static void compoundWall(MiddleFrame fr, int r, int d) {
        fr.set(r, 1, d, Material.STONE_BRICKS);
        fr.set(r, 2, d, PLASTER);
        fr.slab(r, 3, d, Material.DEEPSLATE_TILE_SLAB, false);
    }

    // A small planter two blocks wide with a stone rim at its sides
    private static void garden(MiddleFrame fr, Random rand, int r, int end) {
        Material[] plants = {Material.AZALEA, Material.FLOWERING_AZALEA, Material.FERN};
        for (int d = 3; d <= end; d += 2) {
            for (int i = 0; i < 2; i++) {
                fr.set(r + i, 0, d, Material.MOSS_BLOCK);
                Material plant = plants[rand.nextInt(plants.length)];
                fr.set(r + i, 1, d, plant);
            }
        }
    }

    static void table(MiddleFrame fr, int r, int d) {
        fr.fence(r, 1, d, Material.SPRUCE_FENCE);
        fr.set(r, 2, d, Material.SPRUCE_PRESSURE_PLATE);
        fr.stair(r - 1, 1, d, Material.SPRUCE_STAIRS, LEFT);
        fr.stair(r + 1, 1, d, Material.SPRUCE_STAIRS, RIGHT);
    }

    private static void teahouse(MiddleFrame fr) {
        int w = fr.width;
        int face = 5;
        int back = Math.min(fr.depth - 2, face + 7);
        int mid = w / 2;

        walls(fr, 2, w - 3, face, back);
        fr.fill(mid - 1, mid + 1, 1, 3, face, face, Material.AIR);
        for (int r : new int[] {3, 4, w - 5, w - 4}) {
            if (Math.abs(r - mid) > 1) {
                fr.fence(r, 2, face, LATTICE);
            }
            fr.fence(r, 2, back, LATTICE);
        }
        // Veranda, under the same roof
        fr.fill(2, w - 3, 0, 0, 3, face - 1, Material.SPRUCE_PLANKS);
        for (int r : new int[] {2, mid - 2, mid + 2, w - 3}) {
            fr.fill(r, r, 1, 4, 3, 3, POST);
        }
        fr.fill(3, w - 4, 4, 4, 3, 3, POST);
        fr.roof(true, 1, w - 2, 2, back + 1, 5, () -> TILES, PLASTER);

        fr.lantern(4, 3, 3, true);
        fr.lantern(w - 5, 3, 3, true);
        fr.fill(3, w - 4, 5, 5, face + 3, face + 3, POST);
        fr.lantern(mid - 2, 4, face + 3, true);
        fr.lantern(mid + 2, 4, face + 3, true);

        table(fr, 4, face + 2);
        table(fr, w - 5, face + 2);
        if (w >= 14) {
            table(fr, 4, 4);
            table(fr, w - 5, 4);
        }
        for (int r = mid - 2; r <= mid + 1; r++) {
            fr.facing(r, 1, back - 2, Material.BARREL, FRONT);
        }
        fr.data(mid - 1, 2, back - 2, "minecraft:flower_pot");
        fr.set(mid + 1, 2, back - 2, Material.BREWING_STAND);
        fr.facing(mid, 1, back - 1, Material.SMOKER, FRONT);
        fr.chest(mid + 2, 1, back - 1, FRONT, TerraLootTable.VILLAGE_BUTCHER);
        fr.bed(3, 1, back - 1, Material.RED_BED, FRONT);
        fr.villager(mid - 1, 1, back - 1);
        fr.villager(mid, 1, face + 1);

        lamp(fr, 1, 1);
        lamp(fr, w - 2, 1);
        if (back + 4 < fr.depth) {
            for (int r = 3; r < w - 3; r += 3) {
                fr.set(r, 1, back + 3, Material.FLOWERING_AZALEA);
                fr.set(r, 0, back + 3, Material.MOSS_BLOCK);
            }
        }
    }

    private static void market(MiddleFrame fr, Random rand) {
        int w = fr.width;
        int dep = fr.depth;
        int first = rand.nextInt(4);
        stall(fr, rand, 1, 1, first, true);
        stall(fr, rand, w - 5, 1, first + 1, true);
        stall(fr, rand, 1, dep - 3, first + 2, false);
        stall(fr, rand, w - 5, dep - 3, first + 3, false);
        well(fr, w / 2, dep / 2);
        lamp(fr, 0, dep / 2);
        lamp(fr, w - 1, dep / 2);
    }

    // Four wide and three deep, open towards the front or the back
    private static void stall(MiddleFrame fr, Random rand, int r, int d, int kind, boolean opensBack) {
        int counter = opensBack ? d + 2 : d;
        int rear = opensBack ? d : d + 2;
        for (int side : new int[] {r, r + 3}) {
            for (int post : new int[] {d, d + 2}) {
                fr.fence(side, 1, post, LATTICE);
                fr.fence(side, 2, post, LATTICE);
                fr.fence(side, 3, post, LATTICE);
            }
        }
        Material cloth = kind % 2 == 0 ? Material.RED_WOOL : Material.GREEN_WOOL;
        for (int i = 0; i < 4; i++) {
            fr.fill(r + i, r + i, 4, 4, d, d + 2, i % 2 == 0 ? cloth : Material.WHITE_WOOL);
        }
        fr.lantern(r + 3, 3, d + 1, true);

        Material[] jobs = {Material.FLETCHING_TABLE, Material.SMOKER, Material.CARTOGRAPHY_TABLE, Material.COMPOSTER};
        Material[] goods = {Material.HAY_BLOCK, Material.MELON, Material.PUMPKIN, Material.HAY_BLOCK};
        fr.facing(r + 1, 1, counter, jobs[kind % 4], opensBack ? BACK : FRONT);
        fr.slab(r + 2, 1, counter, Material.SPRUCE_SLAB, true);
        fr.set(r + 1, 1, rear, goods[kind % 4]);
        if (rand.nextInt(4) == 0) {
            fr.chest(r + 2, 1, rear, opensBack ? BACK : FRONT, TerraLootTable.VILLAGE_FLETCHER);
        }
        else {
            fr.facing(r + 2, 1, rear, Material.BARREL, BlockFace.UP);
        }
        // Two traders to a market is plenty
        if (kind % 2 == 0) {
            fr.villager(r + 2, 1, d + 1);
        }
    }

    private static void well(MiddleFrame fr, int r, int d) {
        fr.fill(r - 1, r + 1, -2, -2, d - 1, d + 1, Material.STONE_BRICKS);
        fr.fill(r - 1, r + 1, -1, 1, d - 1, d + 1, Material.STONE_BRICKS);
        fr.fill(r, r, -1, 0, d, d, Material.WATER);
        fr.set(r, 1, d, Material.AIR);
        for (int side : new int[] {r - 2, r + 2}) {
            for (int post : new int[] {d - 2, d + 2}) {
                fr.fill(side, side, 1, 3, post, post, POST);
            }
        }
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                boolean iEdge = Math.abs(i) == 2;
                boolean jEdge = Math.abs(j) == 2;
                if (iEdge && jEdge) {
                    fr.set(r + i, 4, d + j, TILES.block());
                    fr.slab(r + i, 5, d + j, TILES.slab(), false);
                }
                else if (jEdge) {
                    fr.stair(r + i, 4, d + j, TILES.stairs(), j < 0 ? BACK : FRONT);
                }
                else if (iEdge) {
                    fr.stair(r + i, 4, d + j, TILES.stairs(), i < 0 ? RIGHT : LEFT);
                }
                else {
                    fr.set(r + i, 4, d + j, Material.DARK_OAK_PLANKS);
                }
            }
        }
        fr.set(r, 5, d, TILES.block());
        fr.slab(r, 6, d, TILES.slab(), false);
        fr.lantern(r, 3, d, true);
    }

    private static void shops(MiddleFrame fr, Random rand) {
        int w = fr.width;
        int face = 2;
        int back = Math.min(fr.depth - 2, face + 6);
        int count = w >= 13 ? 2 : 1;
        int first = rand.nextInt(4);
        for (int i = 0; i < count; i++) {
            int r0 = 1 + (w - 3) * i / count;
            int r1 = 1 + (w - 3) * (i + 1) / count;
            shop(fr, rand, r0, r1, face, back, first + i);
        }
        fr.roof(true, 0, w - 1, face - 1, back + 1, 5, () -> TILES, PLASTER);

        // Yard behind, when the plot is deep enough
        if (fr.depth - back >= 8) {
            well(fr, w / 2, back + 4);
        }
        else if (fr.depth - back >= 5) {
            for (int r = 2; r < w - 2; r += 4) {
                lamp(fr, r, back + 3);
            }
        }
    }

    private static void shop(MiddleFrame fr, Random rand, int r0, int r1, int face, int back, int kind) {
        int mid = (r0 + r1) / 2;
        walls(fr, r0, r1, face, back);
        // Serving hatch with a counter beside the doorway
        fr.fill(mid, mid + 1, 1, 2, face, face, Material.AIR);
        for (int r = r0 + 1; r <= mid - 1; r++) {
            fr.slab(r, 1, face, Material.SPRUCE_SLAB, true);
            fr.set(r, 2, face, Material.AIR);
        }
        for (int r = r0 + 1; r <= r1 - 1; r++) {
            fr.slab(r, 3, face - 1, Material.MANGROVE_SLAB, true);
        }
        fr.lantern(r0 + 1, 2, face - 1, true);
        if (r1 - 1 > mid + 1) {
            fr.lantern(r1 - 1, 2, face - 1, true);
        }
        fr.fill(r0 + 1, r1 - 1, 4, 4, face + 3, face + 3, POST);
        fr.lantern(mid, 3, face + 3, true);

        TerraLootTable loot;
        switch (kind % 4) {
            case 0 -> {
                fr.data(r0 + 1, 1, face + 2, "minecraft:grindstone[face=floor]");
                fr.set(r0 + 1, 1, face + 3, Material.SMITHING_TABLE);
                loot = TerraLootTable.VILLAGE_TOOLSMITH;
            }
            case 1 -> {
                fr.facing(r0 + 1, 1, face + 2, Material.LOOM, RIGHT);
                fr.set(r0 + 1, 1, face + 3, Material.WHITE_WOOL);
                fr.set(r0 + 1, 2, face + 3, Material.RED_WOOL);
                loot = TerraLootTable.VILLAGE_SHEPHERD;
            }
            case 2 -> {
                fr.facing(r0 + 1, 1, face + 2, Material.SMOKER, RIGHT);
                fr.set(r0 + 1, 1, face + 3, Material.HAY_BLOCK);
                fr.set(r0 + 1, 1, face + 1, Material.MELON);
                loot = TerraLootTable.VILLAGE_BUTCHER;
            }
            default -> {
                fr.set(r0 + 1, 1, face + 2, Material.CAULDRON);
                fr.fill(r0 + 1, r0 + 1, 1, 2, face + 3, face + 3, Material.BOOKSHELF);
                loot = TerraLootTable.VILLAGE_CARTOGRAPHER;
            }
        }
        if (back - face >= 4) {
            fr.bed(r1 - 1, 1, back - 1, Material.RED_BED, FRONT);
        }
        fr.chest(r0 + 1, 1, back - 1, FRONT, loot);
        if (rand.nextBoolean()) {
            fr.facing(mid, 1, back - 1, Material.BARREL, FRONT);
        }
        fr.villager(mid, 1, face + 2);
    }
}

package org.terraform.structure.chinacity.buildings;

import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;

import java.util.Random;

import static org.terraform.structure.chinacity.buildings.MiddleFrame.*;

/**
 * Patched tenements of one to three floors that take up the whole plot, with small
 * rooms off a narrow passage
 */
public final class SlumPlots {
    private static final Tiles STONE = new Tiles(Material.COBBLED_DEEPSLATE,
            Material.COBBLED_DEEPSLATE_STAIRS,
            Material.COBBLED_DEEPSLATE_SLAB);
    private static final Tiles MUD = new Tiles(Material.MUD_BRICKS,
            Material.MUD_BRICK_STAIRS,
            Material.MUD_BRICK_SLAB);
    private static final Tiles WOOD = new Tiles(Material.SPRUCE_PLANKS,
            Material.SPRUCE_STAIRS,
            Material.SPRUCE_SLAB);
    private static final Material POST = Material.STRIPPED_SPRUCE_LOG;
    // What a block of rooms is patched together from, mostly the first
    private record Walls(Material main, Material second, Material odd, Material post) {
    }

    private static final Walls[] STYLES = {
            new Walls(Material.PACKED_MUD, Material.MUD_BRICKS, Material.SPRUCE_PLANKS, POST),
            new Walls(Material.SPRUCE_PLANKS, Material.STRIPPED_SPRUCE_WOOD, Material.OAK_PLANKS,
                    Material.DARK_OAK_LOG),
            new Walls(Material.STONE_BRICKS, Material.CRACKED_STONE_BRICKS, Material.COBBLESTONE, Material.SPRUCE_LOG),
            new Walls(Material.TERRACOTTA, Material.PACKED_MUD, Material.BRICKS, Material.STRIPPED_DARK_OAK_LOG)
    };

    // Height from one floor to the next
    private static final int STOREY = 4;

    private SlumPlots() {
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
        new Tenement(new MiddleFrame(data, minX, minZ, sizeX, sizeZ, groundY, front), rand).build();
    }

    private static final class Tenement {
        private final MiddleFrame fr;
        private final Random rand;
        private int beds = 0;
        private int villagers = 0;
        private boolean chest = false;
        private final Walls style;

        private Tenement(MiddleFrame fr, Random rand) {
            this.fr = fr;
            this.rand = rand;
            this.style = STYLES[rand.nextInt(STYLES.length)];
        }

        private void build() {
            for (int r = 0; r < fr.width; r++) {
                for (int d = 0; d < fr.depth; d++) {
                    fr.set(r, 0, d, rand.nextInt(4) == 0 ? Material.COARSE_DIRT : Material.PACKED_MUD);
                    fr.fill(r, r, 1, 20, d, d, Material.AIR);
                }
            }
            if (fr.width < 5 || fr.depth < 5) {
                return;
            }
            int roll = rand.nextInt(20);
            int floors = roll < 11 ? 1 : roll < 17 ? 2 : 3;
            boolean twoSided = fr.width >= 11;
            int passage = twoSided ? fr.width / 2 : 1;
            int back = fr.depth - 1;
            int rows = Math.max(1, (back - 1) / 4);

            for (int floor = 0; floor < floors; floor++) {
                int base = floor * STOREY;
                if (floor > 0) {
                    for (int r = 0; r < fr.width; r++) {
                        for (int d = 1; d <= back; d++) {
                            boolean edge = r == 0 || d == 1 || r == fr.width - 1 || d == back;
                            fr.set(r, base, d, edge ? style.post() : Material.SPRUCE_PLANKS);
                        }
                    }
                }
                // Outer walls
                for (int r = 0; r < fr.width; r++) {
                    wall(r, base, 1, r == 0 || r == fr.width - 1);
                    wall(r, base, back, r == 0 || r == fr.width - 1);
                }
                for (int d = 2; d < back; d++) {
                    wall(0, base, d, false);
                    wall(fr.width - 1, base, d, false);
                }
                for (int row = 0; row < rows; row++) {
                    int near = 1 + (back - 1) * row / rows;
                    int far = 1 + (back - 1) * (row + 1) / rows;
                    if (twoSided) {
                        room(base, near, far, passage - 1, 1, passage - 2);
                        room(base, near, far, passage + 1, passage + 2, fr.width - 2);
                    }
                    else {
                        room(base, near, far, 2, 3, fr.width - 2);
                    }
                    // Dim light along the passage, mounted on a solid wall clear of doors
                    if (row > 0) {
                        fr.facing(passage, base + 2, near, Material.REDSTONE_WALL_TORCH, RIGHT);
                    }
                    else if ((near + far) / 2 != near + 1) {
                        fr.facing(passage, base + 2, near + 1, Material.REDSTONE_WALL_TORCH, RIGHT);
                    }
                }
            }

            // The way in, and the ladder at the far end of the passage
            fr.door(passage, 1, 1, Material.SPRUCE_DOOR, BACK);
            for (int h = 1; floors > 1 && h <= (floors - 1) * STOREY; h++) {
                fr.facing(passage, h, back - 1, Material.LADDER, FRONT);
            }
            fr.facing(passage + 1, 2, 0, Material.REDSTONE_WALL_TORCH, FRONT);

            roof(floors * STOREY, back);
            fr.finish();
        }

        private Tiles tile() {
            int roll = rand.nextInt(10);
            return roll < 6 ? STONE : roll < 8 ? MUD : WOOD;
        }

        private void roof(int y, int back) {
            switch (rand.nextInt(4)) {
                case 0 -> flatRoof(y, back);
                case 1 -> leanTo(y, back);
                // Ridge across the plot, only where that does not make it too tall
                case 2 -> {
                    if (back <= 10) {
                        fr.roof(true, 0, fr.width - 1, 0, back, y, this::tile, style.main());
                    }
                    else {
                        flatRoof(y, back);
                    }
                }
                default -> fr.roof(false, 0, back, 0, fr.width - 1, y, this::tile, style.main());
            }
        }

        // Boards with a low rim, used for drying and storage
        private void flatRoof(int y, int back) {
            for (int r = 0; r < fr.width; r++) {
                for (int d = 1; d <= back; d++) {
                    boolean edge = r == 0 || d == 1 || r == fr.width - 1 || d == back;
                    fr.set(r, y, d, edge ? style.post() : Material.SPRUCE_PLANKS);
                    if (edge) {
                        fr.slab(r, y + 1, d, tile().slab(), false);
                    }
                    else if (rand.nextInt(9) == 0) {
                        Material[] clutter = {
                                Material.BARREL, Material.HAY_BLOCK, Material.COMPOSTER, Material.BROWN_CARPET,
                                Material.WHITE_CARPET
                        };
                        fr.set(r, y + 1, d, clutter[rand.nextInt(clutter.length)]);
                    }
                }
                fr.slab(r, y - 1, 0, Material.SPRUCE_SLAB, true);
            }
        }

        // One slope climbing from one side of the plot to the other
        private void leanTo(int y, int back) {
            boolean flip = rand.nextBoolean();
            for (int r = 0; r < fr.width; r++) {
                int halves = (flip ? fr.width - 1 - r : r) * 5 / (fr.width - 1);
                int top = y + halves / 2;
                for (int d = 0; d <= back; d++) {
                    boolean wall = d == 1 || d == back || ((r == 0 || r == fr.width - 1) && d > 0);
                    if (wall) {
                        fr.fill(r, r, y, top - 1, d, d, style.main());
                    }
                    if (wall && halves % 2 == 1) {
                        fr.set(r, top, d, tile().block());
                    }
                    else {
                        fr.slab(r, top, d, tile().slab(), halves % 2 == 1);
                    }
                }
            }
        }

        private void wall(int r, int base, int d, boolean corner) {
            for (int h = 1; h <= 3; h++) {
                fr.set(r, base + h, d, corner || h == 3 ? style.post() : patch());
            }
        }

        private Material patch() {
            int roll = rand.nextInt(12);
            return roll < 7 ? style.main() : roll < 11 ? style.second() : style.odd();
        }

        // A room between two cross walls, entered from the passage side
        private void room(int base, int near, int far, int partition, int r0, int r1) {
            for (int d = near; d <= far; d++) {
                wall(partition, base, d, d == near || d == far);
            }
            for (int r = r0; r <= r1; r++) {
                if (near > 1) {
                    wall(r, base, near, false);
                }
            }
            boolean rightOfPassage = r0 > partition;
            int inner = rightOfPassage ? r0 : r1;
            int outer = rightOfPassage ? r1 : r0;
            int side = rightOfPassage ? r1 + 1 : r0 - 1;
            int middle = (near + far) / 2;
            fr.door(partition, base + 1, middle, Material.SPRUCE_DOOR, rightOfPassage ? RIGHT : LEFT);
            fr.fence(side, base + 2, middle, Material.SPRUCE_FENCE);
            if (near == 1) {
                fr.fence((r0 + r1) / 2, base + 2, 1, Material.SPRUCE_FENCE);
            }
            if (near + 1 != middle) {
                fr.data(inner, base + 1, near + 1, "minecraft:redstone_torch");
            }
            else if (far - 1 != middle) {
                fr.data(inner, base + 1, far - 1, "minecraft:redstone_torch");
            }

            if (base == 0 && near == 1 && rand.nextInt(5) < 2) {
                workroom(r0, r1, far);
                return;
            }
            if (beds < 4 && far - near >= 4
                && (outer != inner || (far - 1 != middle && far - 2 != middle)))
            {
                // Foot towards the street
                fr.bed(outer, base + 1, far - 1,
                        rand.nextBoolean() ? Material.BROWN_BED : Material.WHITE_BED, FRONT);
                beds++;
                if (villagers < 3) {
                    fr.villager(inner, base + 1, far - 1);
                    villagers++;
                }
            }
            else if (outer != inner || far - 1 != middle) {
                fr.set(outer, base + 1, far - 1, rand.nextBoolean() ? Material.HAY_BLOCK : Material.COMPOSTER);
            }
            if (outer != inner || near + 1 != middle) {
                if (!chest && base == 0) {
                    chest = true;
                    TerraLootTable[] loot = {
                            TerraLootTable.VILLAGE_SHEPHERD, TerraLootTable.VILLAGE_PLAINS_HOUSE,
                            TerraLootTable.VILLAGE_FISHER
                    };
                    fr.chest(outer, base + 1, near + 1, RIGHT, loot[rand.nextInt(loot.length)]);
                }
                else if (rand.nextBoolean()) {
                    fr.facing(outer, base + 1, near + 1, Material.BARREL, BlockFace.UP);
                }
            }
        }

        // A front room run as a business, serving the street through a hatch
        private void workroom(int r0, int r1, int far) {
            for (int r = r0; r <= r1; r++) {
                fr.slab(r, 1, 1, Material.SPRUCE_SLAB, true);
                fr.set(r, 2, 1, Material.AIR);
            }
            Material[][] trades = {
                    // Noodles, repairs, washing, rag and bone, odds and ends
                    {Material.SMOKER, Material.WATER_CAULDRON, Material.BARREL},
                    {Material.SMITHING_TABLE, Material.DAMAGED_ANVIL, Material.CAULDRON},
                    {Material.WATER_CAULDRON, Material.LOOM, Material.WATER_CAULDRON},
                    {Material.BONE_BLOCK, Material.COMPOSTER, Material.IRON_BARS},
                    {Material.PUMPKIN, Material.BARREL, Material.HAY_BLOCK},
                    // Pottery, weaving, fuel selling
                    {Material.FURNACE, Material.DECORATED_POT, Material.CLAY},
                    {Material.LOOM, Material.WHITE_WOOL, Material.BROWN_WOOL},
                    {Material.COAL_BLOCK, Material.BARREL, Material.SMOKER}
            };
            Material[] goods = trades[rand.nextInt(trades.length)];
            for (int i = 0; i < goods.length && r0 + i <= r1; i++) {
                fr.set(r0 + i, 1, far - 1, goods[i]);
            }
            if (villagers < 3) {
                fr.villager((r0 + r1) / 2, 1, 2);
                villagers++;
            }
        }
    }

}

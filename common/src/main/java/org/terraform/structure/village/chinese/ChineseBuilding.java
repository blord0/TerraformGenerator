package org.terraform.structure.village.chinese;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;

import java.util.Random;

/**
 * Everything the village is made of. The floor of each building is at height 0
 * and its front faces +f.
 */
enum ChineseBuilding {
    GATE(6, 2) {
        @Override
        void build(VillageFrame fr, Random random, int variant) {
            fr.fill(-1, 1, 0, 0, -2, 2, Material.STONE_BRICKS);
            for (int side = -1; side <= 1; side += 2) {
                for (int post : new int[] {2, 5}) {
                    int r = side * post;
                    int height = post == 2 ? 7 : 5;
                    fr.set(r, 0, 0, Material.STONE_BRICKS);
                    fr.set(r, 1, 0, Material.CHISELED_STONE_BRICKS);
                    fr.fill(r, r, 2, height, 0, 0, POST);
                    fr.stair(r, 1, 1, Material.STONE_BRICK_STAIRS, VillageFrame.BACK);
                    fr.stair(r, 1, -1, Material.STONE_BRICK_STAIRS, VillageFrame.FRONT);
                }
                fr.fill(side == -1 ? -4 : 3, side == -1 ? -3 : 4, 5, 5, 0, 0, POST);
                ChineseRoofs.gabled(fr, true, side == -1 ? -6 : 3, side == -1 ? -3 : 6, -1, 1, 6);
                fr.lantern(side * 4, 4, 0, true);
            }
            fr.fill(-1, 1, 5, 5, 0, 0, POST);
            fr.fill(-1, 1, 6, 6, 0, 0, Material.DARK_OAK_PLANKS);
            fr.fill(-1, 1, 7, 7, 0, 0, POST);
            ChineseRoofs.gabled(fr, true, -3, 3, -1, 1, 8);
            fr.lantern(-1, 4, 0, true);
            fr.lantern(1, 4, 0, true);
        }
    },
    PAGODA(7, 7) {
        @Override
        void build(VillageFrame fr, Random random, int variant) {
            fr.fill(-6, 6, 1, 1, -6, 6, Material.STONE_BRICKS);
            for (int r = -1; r <= 1; r++) {
                fr.stair(r, 1, 7, Material.STONE_BRICK_STAIRS, VillageFrame.BACK);
            }
            int[] tiers = {4, 3, 2};
            int floor = 1;
            for (int tier = 0; tier < tiers.length; tier++) {
                int w = tiers[tier];
                walls(fr, -w, w, -w, w, floor + 1, floor + 3);
                if (tier == 0) {
                    fr.fill(-1, 1, floor + 1, floor + 2, w, w, Material.AIR);
                }
                else {
                    fr.fence(0, floor + 2, w, LATTICE);
                    fr.fence(0, floor + 2, -w, LATTICE);
                    fr.fence(w, floor + 2, 0, LATTICE);
                    fr.fence(-w, floor + 2, 0, LATTICE);
                }
                ChineseRoofs.square(fr, w + 2, floor + 4);
                floor += 4;
            }
            fr.fill(-1, 1, floor + 1, floor + 1, -1, 1, Material.DEEPSLATE_TILES);
            fr.set(0, floor + 2, 0, Material.DEEPSLATE_TILES);
            fr.set(0, floor + 3, 0, Material.GOLD_BLOCK);
            fr.set(0, floor + 4, 0, Material.LIGHTNING_ROD);

            fr.lantern(0, 4, 0, true);
            fr.facing(0, 2, -2, Material.LECTERN, VillageFrame.FRONT);
            fr.set(-2, 2, -3, Material.BREWING_STAND);
            fr.chest(2, 2, -3, VillageFrame.FRONT, TerraLootTable.VILLAGE_TEMPLE);
        }
    },
    TEAHOUSE(6, 5) {
        @Override
        void build(VillageFrame fr, Random random, int variant) {
            fr.fill(-6, 6, 0, 0, -5, 5, Material.SPRUCE_PLANKS);
            walls(fr, -6, 6, -5, 1, 1, 4);
            // Wide doorway and lattice windows onto the veranda
            fr.fill(-1, 1, 1, 3, 1, 1, Material.AIR);
            for (int r : new int[] {-4, -3, 3, 4}) {
                fr.fence(r, 2, 1, LATTICE);
                fr.fence(r, 2, -5, LATTICE);
            }
            for (int r : new int[] {-6, -2, 2, 6}) {
                fr.fill(r, r, 1, 4, 5, 5, POST);
            }
            ChineseRoofs.gabled(fr, true, -7, 7, -6, 6, 5);

            fr.lantern(-4, 4, 6, true);
            fr.lantern(4, 4, 6, true);
            fr.fill(-5, 5, 5, 5, -2, -2, POST);
            fr.lantern(-2, 4, -2, true);
            fr.lantern(2, 4, -2, true);

            for (int r : new int[] {-4, 4}) {
                table(fr, r, 3);
                table(fr, r, -1);
            }
            // Counter
            for (int r = -3; r <= 1; r++) {
                fr.facing(r, 1, -3, Material.BARREL, VillageFrame.FRONT);
            }
            fr.set(-2, 2, -3, Material.FLOWER_POT);
            fr.set(0, 2, -3, Material.BREWING_STAND);
            fr.facing(3, 1, -4, Material.SMOKER, VillageFrame.FRONT);
            fr.chest(5, 1, -4, VillageFrame.FRONT, TerraLootTable.VILLAGE_BUTCHER);
        }
    },
    HOUSE(8, 8) {
        @Override
        void build(VillageFrame fr, Random random, int variant) {
            // Compound wall with a little roofed gate
            for (int d = -8; d <= 8; d++) {
                for (int[] c : new int[][] {{d, -8}, {d, 8}, {-8, d}, {8, d}}) {
                    fr.set(c[0], 1, c[1], Material.STONE_BRICKS);
                    fr.set(c[0], 2, c[1], ChineseRoofs.PLASTER);
                    fr.slab(c[0], 3, c[1], Material.DEEPSLATE_TILE_SLAB, false);
                }
            }
            fr.fill(-1, 1, 1, 3, 8, 8, POST);
            fr.door(0, 1, 8, Material.MANGROVE_DOOR, VillageFrame.BACK);
            ChineseRoofs.gabled(fr, true, -2, 2, 7, 9, 4);

            // Courtyard paving
            fr.fill(-1, 1, 0, 0, -2, 7, Material.STONE_BRICKS);
            fr.fill(-3, 3, 0, 0, 1, 2, Material.STONE_BRICKS);
            fr.set(-2, 1, 5, Material.FLOWERING_AZALEA);
            fr.set(2, 1, 5, Material.AZALEA);

            // Side wings
            for (int side = -1; side <= 1; side += 2) {
                int outer = side * 8;
                int inner = side * 4;
                int r0 = Math.min(outer, inner);
                int r1 = Math.max(outer, inner);
                fr.fill(r0, r1, 0, 0, -1, 5, Material.SPRUCE_PLANKS);
                walls(fr, r0, r1, -1, 5, 1, 3);
                fr.door(inner, 1, 2, Material.MANGROVE_DOOR, side == -1 ? VillageFrame.LEFT : VillageFrame.RIGHT);
                fr.fence(inner, 2, 0, LATTICE);
                fr.fence(inner, 2, 4, LATTICE);
                ChineseRoofs.gabled(fr, false, -2, 6, side * 6 - 3, side * 6 + 3, 4);
                fr.fill(r0 + 1, r1 - 1, 4, 4, 2, 2, POST);
                fr.lantern(side * 6, 3, 2, true);
            }

            // Main hall at the back
            fr.fill(-5, 5, 0, 0, -8, -3, Material.SPRUCE_PLANKS);
            walls(fr, -5, 5, -8, -3, 1, 3);
            fr.door(0, 1, -3, Material.MANGROVE_DOOR, VillageFrame.BACK);
            for (int r : new int[] {-3, -2, 2, 3}) {
                fr.fence(r, 2, -3, LATTICE);
            }
            ChineseRoofs.gabled(fr, true, -6, 6, -9, -2, 4);
            fr.fill(-4, 4, 4, 4, -5, -5, POST);
            fr.lantern(0, 3, -5, true);
            fr.lantern(-2, 3, -2, true);
            fr.lantern(2, 3, -2, true);

            fr.bed(-4, 1, -7, VillageFrame.FRONT);
            fr.bed(4, 1, -7, VillageFrame.FRONT);
            table(fr, 0, -7);
            TerraLootTable[] loot = {
                    TerraLootTable.VILLAGE_PLAINS_HOUSE, TerraLootTable.VILLAGE_TOOLSMITH,
                    TerraLootTable.VILLAGE_MASON, TerraLootTable.VILLAGE_TAIGA_HOUSE
            };
            fr.chest(2, 1, -7, VillageFrame.FRONT, loot[variant % loot.length]);

            // Left wing is a bedroom, the right one a workshop
            fr.bed(-7, 1, 0, VillageFrame.FRONT);
            fr.facing(-7, 1, 4, Material.BARREL, VillageFrame.RIGHT);
            Material[][] jobs = {
                    {Material.LOOM, Material.CARTOGRAPHY_TABLE},
                    {Material.SMITHING_TABLE, Material.GRINDSTONE},
                    {Material.STONECUTTER, Material.BLAST_FURNACE},
                    {Material.CAULDRON, Material.SMOKER}
            };
            Material[] job = jobs[variant % jobs.length];
            for (int i = 0; i < job.length; i++) {
                int f = i == 0 ? 0 : 4;
                if (job[i] == Material.GRINDSTONE) {
                    fr.data(7, 1, f, "minecraft:grindstone[face=floor]");
                }
                else {
                    fr.facing(7, 1, f, job[i], VillageFrame.LEFT);
                }
            }

            fr.spawn(-2, 1, -5, EntityType.VILLAGER);
            fr.spawn(2, 1, -5, EntityType.VILLAGER);
            fr.spawn(-6, 1, 3, EntityType.VILLAGER);
            if (variant == 0) {
                fr.spawn(0, 1, 3, EntityType.CAT);
            }
            else if (variant == 1) {
                fr.spawn(-2, 1, 3, EntityType.CHICKEN);
                fr.spawn(2, 1, 3, EntityType.CHICKEN);
            }
        }
    },
    STALL(2, 2) {
        @Override
        void build(VillageFrame fr, Random random, int variant) {
            fr.fill(-2, 2, 0, 0, -2, 2, Material.STONE_BRICKS);
            for (int r = -2; r <= 2; r += 4) {
                for (int f = -1; f <= 1; f += 2) {
                    for (int h = 1; h <= 3; h++) {
                        fr.fence(r, h, f, LATTICE);
                    }
                }
            }
            Material cloth = variant % 2 == 0 ? Material.RED_WOOL : Material.GREEN_WOOL;
            for (int r = -2; r <= 2; r++) {
                fr.fill(r, r, 4, 4, -1, 2, r % 2 == 0 ? cloth : Material.WHITE_WOOL);
            }
            fr.lantern(2, 3, 2, true);
            Material[] jobs = {Material.FLETCHING_TABLE, Material.SMOKER, Material.BARREL, Material.COMPOSTER};
            Material[] goods = {Material.HAY_BLOCK, Material.MELON, Material.PUMPKIN, Material.HAY_BLOCK};
            fr.facing(-1, 1, 1, jobs[variant % jobs.length], VillageFrame.BACK);
            fr.slab(0, 1, 1, Material.SPRUCE_SLAB, true);
            fr.facing(1, 1, 1, Material.BARREL, VillageFrame.FRONT);
            fr.set(1, 2, 1, goods[variant % goods.length]);
            fr.set(-1, 1, -1, goods[(variant + 1) % goods.length]);
            if (variant == 2) {
                fr.chest(1, 1, -1, VillageFrame.FRONT, TerraLootTable.VILLAGE_FLETCHER);
            }
        }
    },
    PADDY(5, 4) {
        @Override
        void build(VillageFrame fr, Random random, int variant) {
            field(fr, Material.MUD_BRICKS);
            for (int r = -4; r <= 4; r++) {
                for (int f = -3; f <= 3; f++) {
                    if (Math.abs(r) == 2) {
                        crop(fr, random, r, f, Material.WHEAT);
                        continue;
                    }
                    fr.set(r, -1, f, Material.CLAY);
                    fr.set(r, 0, f, Material.WATER);
                    if (random.nextInt(10) < 4) {
                        shoot(fr, r, f);
                    }
                }
            }
        }
    },
    FARM(5, 4) {
        @Override
        void build(VillageFrame fr, Random random, int variant) {
            field(fr, Material.COARSE_DIRT);
            Material[] crops = {Material.CARROTS, Material.POTATOES, Material.BEETROOTS};
            for (int r = -4; r <= 4; r++) {
                for (int f = -3; f <= 3; f++) {
                    if (r == 0) {
                        fr.set(r, 0, f, Material.WATER);
                    }
                    else {
                        crop(fr, random, r, f, crops[(Math.abs(r) + variant) % crops.length]);
                    }
                }
            }
            fr.set(-5, 1, -4, Material.HAY_BLOCK);
            fr.chest(-5, 1, 4, VillageFrame.RIGHT, TerraLootTable.VILLAGE_PLAINS_HOUSE);
        }
    };

    private static final Material POST = Material.STRIPPED_MANGROVE_LOG;
    private static final Material LATTICE = Material.MANGROVE_FENCE;

    // Half sizes of the plot, across and front to back
    final int halfWidth;
    final int halfDepth;

    ChineseBuilding(int halfWidth, int halfDepth) {
        this.halfWidth = halfWidth;
        this.halfDepth = halfDepth;
    }

    /**
     * @param variant how many of this kind have been built before
     */
    abstract void build(@NotNull VillageFrame fr, @NotNull Random random, int variant);

    // The paved square in the middle, with the well and the meeting bell
    static void plaza(@NotNull VillageFrame fr) {
        for (int r = -7; r <= 7; r++) {
            for (int f = -7; f <= 7; f++) {
                int ring = Math.abs(r) + Math.abs(f);
                if (ring > 11) {
                    continue;
                }
                fr.fill(r, r, 1, 10, f, f, Material.AIR);
                fr.set(r, 0, f, ring == 5 || ring == 11 ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS);
            }
        }

        fr.fill(-2, 2, -2, 1, -2, 2, Material.STONE_BRICKS);
        fr.fill(-1, 1, -1, 0, -1, 1, Material.WATER);
        fr.fill(-1, 1, 1, 1, -1, 1, Material.AIR);
        for (int r = -2; r <= 2; r += 4) {
            for (int f = -2; f <= 2; f += 4) {
                fr.fence(r, 2, f, LATTICE);
                fr.fence(r, 3, f, LATTICE);
            }
        }
        ChineseRoofs.square(fr, 3, 4);
        fr.set(0, 5, 0, Material.DEEPSLATE_TILES);
        fr.lantern(0, 3, 0, true);

        fr.data(0, 1, 5, "minecraft:bell[attachment=floor,facing=north]");
        for (int r = -5; r <= 5; r += 10) {
            for (int f = -5; f <= 5; f += 10) {
                lamp(fr, r, f);
            }
        }
    }

    static void lamp(@NotNull VillageFrame fr, int r, int f) {
        fr.fence(r, 1, f, LATTICE);
        fr.fence(r, 2, f, LATTICE);
        fr.lantern(r, 3, f, false);
    }

    // Plaster walls with red posts at the corners and a red beam on top, hollow inside
    private static void walls(VillageFrame fr, int r0, int r1, int f0, int f1, int h0, int h1) {
        for (int r = r0; r <= r1; r++) {
            for (int f = f0; f <= f1; f++) {
                boolean rEdge = r == r0 || r == r1;
                boolean fEdge = f == f0 || f == f1;
                for (int h = h0; h <= h1; h++) {
                    Material type = Material.AIR;
                    if ((rEdge && fEdge) || ((rEdge || fEdge) && h == h1)) {
                        type = POST;
                    }
                    else if (rEdge || fEdge) {
                        type = ChineseRoofs.PLASTER;
                    }
                    fr.set(r, h, f, type);
                }
            }
        }
    }

    private static void table(VillageFrame fr, int r, int f) {
        fr.fence(r, 1, f, Material.SPRUCE_FENCE);
        fr.set(r, 2, f, Material.SPRUCE_PRESSURE_PLATE);
        fr.stair(r - 1, 1, f, Material.SPRUCE_STAIRS, VillageFrame.LEFT);
        fr.stair(r + 1, 1, f, Material.SPRUCE_STAIRS, VillageFrame.RIGHT);
    }

    // A walled field, level with the ground around it
    private static void field(VillageFrame fr, Material border) {
        fr.fill(-5, 5, 0, 0, -4, 4, border);
        fr.fill(-5, 5, -1, -1, -4, 4, Material.DIRT);
        fr.set(5, 1, 4, Material.COMPOSTER);
    }

    private static void crop(VillageFrame fr, Random random, int r, int f, Material type) {
        fr.data(r, 0, f, "minecraft:farmland[moisture=7]");
        int age = type == Material.BEETROOTS ? random.nextInt(4) : 2 + random.nextInt(6);
        fr.data(r, 1, f, type.getKey() + "[age=" + age + "]");
    }

    // Young rice, as small dripleaf standing in the water
    private static void shoot(VillageFrame fr, int r, int f) {
        fr.at(r, 0, f).physicsSetBlockData(
                Bukkit.createBlockData("minecraft:small_dripleaf[half=lower,waterlogged=true]"), false);
        fr.at(r, 1, f).physicsSetBlockData(
                Bukkit.createBlockData("minecraft:small_dripleaf[half=upper,waterlogged=false]"), false);
    }
}

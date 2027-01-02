package org.terraform.backrooms;

import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.generator.LimitedRegion;
import org.bukkit.generator.WorldInfo;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.main.config.TConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.terraform.backrooms.Blocks.*;

/**
 * Large rooms with several chests of food: a canteen, food court, dining room
 * or the like, at most one to a square of backrooms.food-room-spacing blocks on
 * each level. Each takes up a place of 96 by 48 blocks between the open grid
 * lines, which is somewhere a door never is, and has ways in on all sides.
 */
final class Stashes extends BlockPopulator {
    private static final int PLACE_X = 96;
    private static final int PLACE_Z = 48;

    static final BlockData CHEST = state("chest[facing=south]");
    /**
     * Blocks from the middle to the chests, which stand behind the counters
     * along the north wall
     */
    private static final int[] CHESTS = {-30, -22, -14, 14, 22, 30};

    private static final BlockData CAKE = state("cake");
    private static final BlockData WINDOW = of("WHITE_STAINED_GLASS");
    private static final BlockData HANGER = of("DARK_OAK_FENCE");
    private static final BlockData MOSS = of("MOSS_BLOCK", "GRASS_BLOCK");
    private static final BlockData MOSS_CARPET = of("MOSS_CARPET", "AIR");
    private static final BlockData LEAVES = leaves("OAK_LEAVES");
    private static final BlockData TRUNK = of("OAK_LOG");
    private static final BlockData POOL_BOTTOM = of("PRISMARINE_BRICKS");
    private static final BlockData[] PARTY = {of("RED_WOOL"), of("YELLOW_WOOL"), of("LIME_WOOL"), of("LIGHT_BLUE_WOOL"), of("PINK_WOOL")};

    private enum Tables {
        /** Rows with a bench either side */
        LONG,
        /** Separate ones with four chairs */
        ROUND,
        /** High-backed seats facing each other */
        BOOTHS
    }

    /**
     * @param height blocks between floor and ceiling
     * @param kept how many in 100 tables are still there
     * @param chairs for the north, south, east and west sides of a table
     */
    private record Theme(int height, @NotNull Tables tables, int kept, @NotNull BlockData floor, @NotNull BlockData checker,
                         @NotNull BlockData wall, @NotNull BlockData trim, @NotNull BlockData roof,
                         @NotNull BlockData counter, @NotNull BlockData awning, @NotNull BlockData table,
                         @NotNull BlockData seat, @NotNull BlockData lamp, @NotNull BlockData @NotNull [] chairs) {
    }

    // In the order of the levels
    private static final Theme[] THEMES = {
            // The canteen
            new Theme(6, Tables.LONG, 70, of("SMOOTH_SANDSTONE"), of("YELLOW_TERRACOTTA"),
                    of("BAMBOO_PLANKS", "SMOOTH_SANDSTONE"), of("BROWN_TERRACOTTA"), of("SMOOTH_SANDSTONE"),
                    of("STRIPPED_OAK_WOOD"), of("BROWN_WOOL"), state("oak_slab[type=top]"), of("BROWN_WOOL"), WARM_LAMP,
                    chairs("oak")),
            // A drive-in diner
            new Theme(6, Tables.BOOTHS, 75, WHITE, BLACK, of("RED_CONCRETE"), WHITE, LIGHT_GRAY,
                    of("RED_TERRACOTTA"), of("CYAN_WOOL"), state("quartz_slab[type=top]"), of("RED_WOOL"), SEA_LANTERN,
                    chairs("quartz")),
            // The staff restaurant
            new Theme(6, Tables.LONG, 55, of("WHITE_TERRACOTTA"), LIGHT_GRAY, WHITE, of("CYAN_TERRACOTTA"), WHITE,
                    of("CYAN_TERRACOTTA"), of("LIGHT_BLUE_WOOL"), state("birch_slab[type=top]"), of("GRAY_WOOL"),
                    SOFT_LAMP, chairs("birch")),
            // The food court
            new Theme(16, Tables.ROUND, 65, QUARTZ, of("PINK_TERRACOTTA"), QUARTZ, of("LIGHT_BLUE_TERRACOTTA"), QUARTZ,
                    of("PINK_TERRACOTTA"), of("PINK_WOOL"), state("quartz_slab[type=top]"), of("LIGHT_BLUE_WOOL"),
                    SEA_LANTERN, chairs("birch")),
            // The hotel's dining room
            new Theme(10, Tables.ROUND, 85, of("RED_WOOL"), of("ORANGE_TERRACOTTA"),
                    of("STRIPPED_DARK_OAK_WOOD", "DARK_OAK_PLANKS"), of("GREEN_TERRACOTTA"), DARK_PLANKS,
                    DARK_PLANKS, of("RED_WOOL"), of("WHITE_WOOL"), of("RED_WOOL"), WARM_LAMP, chairs("dark_oak")),
            // A poolside cafe
            new Theme(14, Tables.ROUND, 70, QUARTZ, of("LIGHT_BLUE_TERRACOTTA"), of("QUARTZ_BRICKS"),
                    of("PRISMARINE_BRICKS"), of("QUARTZ_BRICKS"), of("PRISMARINE_BRICKS"), of("LIGHT_BLUE_WOOL"),
                    state("quartz_slab[type=top]"), of("LIGHT_BLUE_WOOL"), SEA_LANTERN, chairs("quartz")),
            // A tea house on the water
            new Theme(9, Tables.LONG, 60, of("SPRUCE_PLANKS"), of("STRIPPED_SPRUCE_WOOD", "SPRUCE_PLANKS"),
                    of("STRIPPED_SPRUCE_LOG"), of("SPRUCE_PLANKS"), DARK_PLANKS, of("SPRUCE_PLANKS"), of("PINK_WOOL"),
                    state("spruce_slab[type=top]"), of("PINK_WOOL"), WARM_LAMP, chairs("spruce")),
            // The party room, still set for a birthday
            new Theme(12, Tables.LONG, 90, of("YELLOW_WOOL"), of("ORANGE_WOOL"), of("YELLOW_CONCRETE"),
                    of("RED_CONCRETE"), of("PURPLE_CONCRETE"), of("RED_CONCRETE"), of("LIME_WOOL"),
                    of("WHITE_WOOL"), of("BLUE_WOOL"), SOFT_LAMP, chairs("birch")),
            // A cafe with too much window
            new Theme(20, Tables.ROUND, 45, QUARTZ, of("LIGHT_BLUE_CONCRETE"), QUARTZ, WHITE, GLASS, QUARTZ,
                    of("WHITE_WOOL"), state("quartz_slab[type=top]"), of("LIGHT_BLUE_WOOL"), SOFT_LAMP,
                    chairs("quartz")),
            // What is left of a market hall
            new Theme(9, Tables.LONG, 50, of("COBBLESTONE"), of("MOSSY_COBBLESTONE"), of("BRICKS"),
                    of("MOSSY_STONE_BRICKS"), of("SPRUCE_PLANKS"), of("SPRUCE_PLANKS"), of("GREEN_WOOL"),
                    state("spruce_slab[type=top]"), of("GREEN_WOOL"), state("lantern[hanging=true]"), chairs("spruce")),
            // The tea room between the shelves
            new Theme(12, Tables.ROUND, 75, of("SPRUCE_PLANKS"), of("GREEN_TERRACOTTA"), DARK_PLANKS, of("BOOKSHELF"),
                    DARK_PLANKS, of("SPRUCE_PLANKS"), of("GREEN_WOOL"), state("dark_oak_slab[type=top]"),
                    of("GREEN_WOOL"), WARM_LAMP, chairs("dark_oak")),
            // The station buffet
            new Theme(10, Tables.BOOTHS, 80, of("POLISHED_ANDESITE"), of("DARK_PRISMARINE"), of("BRICKS"),
                    of("DARK_PRISMARINE"), of("BRICKS"), of("DARK_PRISMARINE"), of("CYAN_WOOL"),
                    state("spruce_slab[type=top]"), of("GREEN_WOOL"), WARM_LAMP, chairs("spruce")),
            // Where the workers ate
            new Theme(8, Tables.LONG, 65, of("POLISHED_BLACKSTONE"), of("GRAY_CONCRETE"),
                    of("CUT_COPPER", "ORANGE_TERRACOTTA"), of("YELLOW_CONCRETE"), of("POLISHED_BLACKSTONE"),
                    of("OXIDIZED_CUT_COPPER", "CYAN_TERRACOTTA"), of("ORANGE_WOOL"), state("smooth_stone_slab[type=top]"),
                    of("ORANGE_WOOL"), of("SHROOMLIGHT", "GLOWSTONE"), chairs("warped")),
            // A beach bar with no beach
            new Theme(8, Tables.ROUND, 70, of("BIRCH_PLANKS"), of("STRIPPED_BIRCH_WOOD", "BIRCH_PLANKS"), WHITE,
                    of("LIGHT_BLUE_CONCRETE"), of("LIGHT_BLUE_WOOL"), of("STRIPPED_BIRCH_WOOD", "BIRCH_PLANKS"),
                    of("RED_WOOL"), state("birch_slab[type=top]"), of("RED_WOOL"), WARM_LAMP, chairs("birch")),
    };

    private static final String[] FOOD = {
            "BREAD", "APPLE", "COOKED_BEEF", "COOKED_PORKCHOP", "COOKED_CHICKEN", "COOKED_MUTTON", "COOKED_COD",
            "COOKED_SALMON", "BAKED_POTATO", "CARROT", "GOLDEN_CARROT", "COOKIE", "PUMPKIN_PIE", "MELON_SLICE",
            "SWEET_BERRIES", "DRIED_KELP"
    };

    // Stairs rise towards the way they face, which puts the back of a chair there
    private static @NotNull BlockData @NotNull [] chairs(@NotNull String wood) {
        return new BlockData[] {
                state(wood + "_stairs[facing=north]"), state(wood + "_stairs[facing=south]"),
                state(wood + "_stairs[facing=east]"), state(wood + "_stairs[facing=west]")
        };
    }

    /**
     * The food room whose place a block is in, or null. All of a chunk is
     * always in the same place.
     */
    static @Nullable Footprint find(long seed, @NotNull BackroomsLevel level, int x, int z) {
        int spacing = TConfig.c.BACKROOMS_FOOD_ROOM_SPACING;
        if (spacing <= 0) {
            return null;
        }
        int columns = Math.max(1, spacing / PLACE_X);
        int rows = columns * (PLACE_X / PLACE_Z);
        int offset = Landmarks.offset(level);
        int placeX = Math.floorDiv(x - offset, PLACE_X);
        int placeZ = Math.floorDiv(z - offset, PLACE_Z);
        int cellX = Math.floorDiv(placeX, columns);
        int cellZ = Math.floorDiv(placeZ, rows);
        for (int attempt = 0; attempt < 6; attempt++) {
            long h = BackroomsDoors.mix(seed + 113 + attempt * 31L + level.ordinal() * 104729L, cellX, cellZ);
            int atX = cellX * columns + (int) Math.floorMod(h, (long) columns);
            int atZ = cellZ * rows + (int) Math.floorMod(h >>> 20, (long) rows);
            int startX = atX * PLACE_X + offset;
            int startZ = atZ * PLACE_Z + offset;
            // Only in the city can there be a door in the way
            if (Landmarks.hasDoor(seed, startX, startZ, PLACE_X, PLACE_Z)
                || Landmarks.overlaps(seed, level, startX, startZ, PLACE_X, PLACE_Z))
            {
                continue;
            }
            if (atX != placeX || atZ != placeZ) {
                return null;
            }
            return switch (level) {
                // Between the roads
                case MEADOW -> new Footprint(startX + 40, startZ + 16, 38, 14);
                // Leaves the concourses and galleries around it whole
                case MALL -> new Footprint(startX + 48, startZ + 24, 38, 14);
                default -> new Footprint(startX + 48, startZ + 24, 42, 18);
            };
        }
        return null;
    }

    /**
     * Builds this column of a food room, which it has to be part of
     */
    static void build(@NotNull Column c, @NotNull BackroomsLevel level, @NotNull Footprint room) {
        int u = c.x - room.x();
        int v = c.z - room.z();
        Theme t = THEMES[level.ordinal()];
        // Only the ruined one has any
        double decay = level == BackroomsLevel.MEADOW ? c.noise(61, c.x, c.z, 11) : 0;
        if (level.isOpen()) {
            c.fill(-BackroomsLevel.UNDERFLOOR, -1, Blocks.shell(level).under());
        }
        c.set(0, decay > 0.6 ? MOSS : ((u >> 1) + (v >> 1) & 1) == 0 ? t.checker : t.floor);
        roof(c, level, t, u, v, decay);
        if (room.fromEdge(c.x, c.z) == 0) {
            wall(c, level, t, room, u, v, decay);
        }
        else {
            inside(c, level, t, room, u, v);
        }
    }

    private static void roof(Column c, BackroomsLevel level, Theme t, int u, int v, double decay) {
        if (decay > 0.55) {
            return;
        }
        int top = t.height + 1;
        c.set(top, t.roof);
        if (level == BackroomsLevel.MALL) {
            c.fill(top + 1, c.headroom, t.roof);
        }
        int lx = Math.floorMod(u, 8);
        int lz = Math.floorMod(v, 8);
        if (t.height <= 6) {
            if (lx >= 3 && lx <= 5 && lz == 4 && c.roll(62, c.x >> 3, c.z >> 3) < 85) {
                c.set(top, t.lamp);
            }
        }
        else if (lx == 4 && lz == 4) {
            // Low enough to light the tables
            c.fill(7, t.height, HANGER);
            c.set(6, t.lamp);
        }
        else if (level == BackroomsLevel.PLAYGROUND && lz == 0) {
            // Bunting
            c.set(t.height - (lx == 0 ? 0 : lx == 4 ? 2 : 1), PARTY[Math.floorMod(c.x, PARTY.length)]);
        }
    }

    private static void wall(Column c, BackroomsLevel level, Theme t, Footprint room, int u, int v, double decay) {
        boolean side = Math.abs(u) == room.halfX();
        boolean north = !side && v < 0;
        boolean corner = side && Math.abs(v) == room.halfZ();
        int along = Math.abs(side ? v : u);
        // Wide ways in: one in the middle of each side, and two more to the south
        int way = corner ? 0 : along <= 3 || !side && !north && Math.abs(along - 24) <= 2 ? 4 : 0;
        int height = t.height;
        if (level == BackroomsLevel.STILL_WATER && (!north || along <= 9)) {
            // Open all round but for the back of the kitchens
            if (corner || along % 7 == 5) {
                c.fill(1, height, t.wall);
            }
            return;
        }
        if (decay > 0.55) {
            height -= (int) ((decay - 0.5) * 2 * height);
        }
        int pane = along % 6;
        int panes = level == BackroomsLevel.SKY_ROOMS ? height - 2 : 4;
        boolean window = !north && !corner && along > 3 && pane >= 1 && pane <= 4;
        for (int dy = way + 1; dy <= height; dy++) {
            if (window && way == 0 && dy >= 2 && dy <= panes) {
                if (level != BackroomsLevel.MEADOW) {
                    c.set(dy, WINDOW);
                }
            }
            else {
                c.set(dy, dy == 1 || dy == way + 1 || dy == panes + 1 ? t.trim : t.wall);
            }
        }
    }

    private static void inside(Column c, BackroomsLevel level, Theme t, Footprint room, int u, int v) {
        int fromBack = v + room.halfZ();
        int across = Math.abs(u);
        if (fromBack <= 4) {
            // Kitchens with a counter in front, open at both ends of each
            if (across >= 10 && across <= 34) {
                kitchen(c, t, u, across, fromBack);
            }
            return;
        }
        // Clear ground along the counters, the walls and the way through the middle
        if (fromBack <= 7 || v > room.halfZ() - 3 || across > room.halfX() - 3 || across <= 3) {
            return;
        }
        if (level == BackroomsLevel.POOLROOMS && across >= 9 && across <= 31 && v >= -7 && v <= 7) {
            pool(c, across, v);
            return;
        }
        if (level == BackroomsLevel.MEADOW && across >= 15 && across <= 25 && Math.abs(v) <= 5) {
            tree(c, across - 20, v);
            return;
        }
        int row = fromBack - 8;
        int rows = room.halfZ() * 2 - 10;
        switch (t.tables) {
            case LONG -> longTable(c, level, t, u, across, row, rows);
            case ROUND -> roundTable(c, t, room, u, v);
            case BOOTHS -> booth(c, t, u, across, row, rows);
        }
    }

    private static void kitchen(Column c, Theme t, int u, int across, int fromBack) {
        // Three stalls to a side
        c.set(5, (across - 10 >> 1 & 1) == 0 ? t.awning : WHITE);
        if (fromBack == 4) {
            c.set(1, t.counter);
            if (across % 8 == 2) {
                c.fill(2, 4, t.trim);
            }
        }
        else if (fromBack == 1) {
            if (isChest(u)) {
                c.set(1, CHEST);
            }
            else if (!isChest(u - 1) && !isChest(u + 1)) {
                c.fill(1, across % 8 == 2 ? 3 : 1, t.counter);
            }
        }
        else if (fromBack == 2 && across % 8 == 2) {
            c.set(4, t.lamp);
        }
    }

    private static boolean isChest(int u) {
        for (int at : CHESTS) {
            if (u == at) {
                return true;
            }
        }
        return false;
    }

    private static void longTable(Column c, BackroomsLevel level, Theme t, int u, int across, int row, int rows) {
        // Gaps in every row, so there is always a way across
        int lane = row % 6;
        int at = (across - 4) % 9;
        int piece = (across - 4) / 9;
        if (lane > 2 || at >= 7 || row - lane + 2 >= rows
            || c.roll(63, c.x - u + (u < 0 ? -1 - piece : piece), c.z - lane) >= t.kept)
        {
            return;
        }
        if (lane == 1) {
            c.set(1, t.table);
            if (level == BackroomsLevel.PLAYGROUND && at == 3) {
                c.set(2, CAKE);
            }
        }
        else if (c.roll(64, c.x, c.z) < 88) {
            c.set(1, t.chairs[lane == 0 ? 0 : 1]);
        }
    }

    private static void roundTable(Column c, Theme t, Footprint room, int u, int v) {
        // Right under the lamps
        int lx = Math.floorMod(u, 8) - 4;
        int lz = Math.floorMod(v, 8) - 4;
        int middleX = Math.abs(u - lx);
        if (middleX < 8 || middleX > room.halfX() - 5 || v - lz > room.halfZ() - 5 || v - lz < 10 - room.halfZ()
            || c.roll(65, c.x - lx, c.z - lz) >= t.kept)
        {
            return;
        }
        int a = Math.abs(lx);
        int b = Math.abs(lz);
        if (a + b <= 1) {
            c.set(1, t.table);
        }
        else if (a + b == 2 && a * b == 0 && c.roll(66, c.x, c.z) < 85) {
            c.set(1, t.chairs[lz < 0 ? 0 : lz > 0 ? 1 : lx > 0 ? 2 : 3]);
        }
    }

    private static void booth(Column c, Theme t, int u, int across, int row, int rows) {
        int lane = row % 9;
        int piece = (across - 4) / 8;
        int at = (across - 4) % 8;
        if (lane > 3 || at == 7 || row - lane + 3 >= rows
            || c.roll(67, c.x - u + (u < 0 ? -1 - piece : piece), c.z - lane) >= t.kept)
        {
            return;
        }
        if (at == 0 || at == 6) {
            c.fill(1, 2, t.seat);
        }
        else if (at == 1 || at == 5) {
            c.set(1, t.chairs[(u > 0) == (at == 1) ? 3 : 2]);
        }
        else if (at == 3 && lane > 0 && lane < 3) {
            c.set(1, t.table);
        }
    }

    private static void pool(Column c, int across, int v) {
        int edge = Math.min(Math.min(across - 9, 31 - across), 7 - Math.abs(v));
        if (edge == 0) {
            c.set(0, POOL_BOTTOM);
            return;
        }
        // A step all round, to climb out on
        int depth = edge == 1 ? 1 : 2;
        c.set(-depth, across % 6 == 2 && v % 4 == 0 ? SEA_LANTERN : POOL_BOTTOM);
        c.fill(1 - depth, 0, WATER);
    }

    // Came up through the floor, and then the roof
    private static void tree(Column c, int dx, int dz) {
        int square = dx * dx + dz * dz;
        c.set(0, MOSS);
        if (square == 0) {
            c.fill(1, 12, TRUNK);
        }
        else if (square > 16 && c.roll(68, c.x, c.z) < 40) {
            c.set(1, MOSS_CARPET);
        }
        for (int dy = 9; dy <= 15; dy++) {
            int up = dy - 12;
            if ((square > 0 || dy > 12) && square + up * up * 2 <= 20 + c.hash(69, c.x, c.z + dy) % 4) {
                c.set(dy, LEAVES);
            }
        }
    }

    @Override
    public void populate(@NotNull WorldInfo worldInfo, @NotNull Random random, int chunkX, int chunkZ,
                         @NotNull LimitedRegion region)
    {
        long seed = worldInfo.getSeed();
        for (BackroomsLevel level : BackroomsLevel.stack(chunkX << 4)) {
            int startX = (chunkX << 4) - level.shift();
            int startZ = chunkZ << 4;
            Footprint landmark = Landmarks.find(seed, level, startX, startZ);
            if (landmark != null) {
                int[] spot = Landmarks.chest(level);
                for (int side = 0; side < 4; side++) {
                    fill(region, seed, level, startX, startZ, landmark.x() + ((side & 1) == 0 ? spot[0] : -spot[0]),
                            spot[2], landmark.z() + ((side & 2) == 0 ? spot[1] : -spot[1]));
                }
                continue;
            }
            Footprint room = find(seed, level, startX, startZ);
            if (room != null) {
                for (int at : CHESTS) {
                    fill(region, seed, level, startX, startZ, room.x() + at, 1, room.z() - room.halfZ() + 1);
                }
            }
        }
    }

    // If it's in this chunk
    private static void fill(LimitedRegion region, long seed, BackroomsLevel level, int startX, int startZ,
                             int x, int dy, int z)
    {
        if (x >= startX && x < startX + 16 && z >= startZ && z < startZ + 16) {
            stock(region, x + level.shift(), level.floor() + dy, z,
                    new Random(BackroomsDoors.mix(seed + 127 + level.ordinal(), x, z)));
        }
    }

    private static void stock(@NotNull LimitedRegion region, int x, int y, int z, @NotNull Random random) {
        BlockState state = region.getBlockState(x, y, z);
        if (!(state instanceof Chest chest)) {
            return;
        }
        List<Material> foods = new ArrayList<>();
        for (String name : FOOD) {
            Material material = Material.matchMaterial(name);
            if (material != null) {
                foods.add(material);
            }
        }
        Inventory inventory = chest.getSnapshotInventory();
        for (int i = 3 + random.nextInt(4); i > 0; i--) {
            inventory.setItem(random.nextInt(inventory.getSize()),
                    new ItemStack(foods.get(random.nextInt(foods.size())), 2 + random.nextInt(5)));
        }
        try {
            region.setBlockState(x, y, z, state);
        }
        catch (NoSuchMethodError e) {
            // Spigot
            state.update(true, false);
        }
    }
}

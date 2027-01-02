package org.terraform.structure.chinacity;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Bamboo;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.TrapDoor;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.TerraformWorld;

import java.util.Arrays;
import java.util.List;

/**
 * Everything in a city that isn't inside a plot: paving, drains, walls, gates,
 * lamps, planting and public squares. Each block follows from its position, so
 * a chunk can be built on its own.
 */
final class CityStreets {
    // How high anything from the land around is cleared away
    private static final int CLEAR_HEIGHT = 24;
    private static final int CACHE_PAD = 4;
    private static final int CACHE_SIZE = 16 + 2 * CACHE_PAD;

    private final TerraformWorld tw;
    private final PopulatorDataAbstract data;
    private final ChinaCity.Site site;
    private final CityLayout layout;
    private final CityShape shape;
    private final int startX, startZ;
    private final int[] heightCache;

    CityStreets(TerraformWorld tw, PopulatorDataAbstract data, ChinaCity.Site site, CityLayout layout,
                int startX, int startZ)
    {
        this.tw = tw;
        this.data = data;
        this.site = site;
        this.layout = layout;
        this.shape = site.shape;
        this.startX = startX;
        this.startZ = startZ;
        if (site.hilly()) {
            this.heightCache = new int[CACHE_SIZE * CACHE_SIZE];
            Arrays.fill(this.heightCache, Integer.MIN_VALUE);
        }
        else {
            this.heightCache = null;
        }
    }

    private int yAt(int x, int z) {
        if (heightCache == null) {
            return site.ground;
        }
        int dx = x - (startX - CACHE_PAD);
        int dz = z - (startZ - CACHE_PAD);
        if (dx >= 0 && dx < CACHE_SIZE && dz >= 0 && dz < CACHE_SIZE) {
            int idx = dx * CACHE_SIZE + dz;
            int cached = heightCache[idx];
            if (cached == Integer.MIN_VALUE) {
                cached = site.groundAt(tw, x, z);
                heightCache[idx] = cached;
            }
            return cached;
        }
        return site.groundAt(tw, x, z);
    }

    // Writes outside this chunk are dropped, so features may reach over its edges
    private boolean here(int x, int z) {
        return x >= startX && x < startX + 16 && z >= startZ && z < startZ + 16;
    }

    private void set(int x, int height, int z, Material type) {
        if (here(x, z)) {
            data.setType(x, height, z, type);
        }
    }

    private void set(int x, int height, int z, BlockData block) {
        if (here(x, z)) {
            data.setBlockData(x, height, z, block);
        }
    }

    private long hash(int x, int z, int salt) {
        return ChinaCity.mix(tw.getSeed() + salt, x, z);
    }

    private int roll(int x, int z, int salt, int bound) {
        return (int) Math.floorMod(hash(x, z, salt), (long) bound);
    }

    private static Material pick(int roll, Material... materials) {
        return materials[roll % materials.length];
    }

    void ground() {
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int u = x - site.x;
                int v = z - site.z;
                District d = site.district(u, v);
                if (d == null) {
                    continue;
                }
                int y = yAt(x, z);
                for (int h = y + 1; h <= y + CLEAR_HEIGHT; h++) {
                    if (data.getType(x, h, z) != Material.AIR) {
                        data.setType(x, h, z, Material.AIR);
                    }
                }
                if (site.river && riverside(x, z, u, v, y)) {
                    continue;
                }
                data.setType(x, y - 1, z, Material.DIRT);
                if (d == District.PALACE && courtPool(x, z, u, v, y)) {
                    continue;
                }
                switch (layout.cell(u, v)) {
                    case CityLayout.WALL -> wall(x, z, u, v, y);
                    case CityLayout.STREET, CityLayout.EDGE, CityLayout.AVENUE -> paving(x, z, u, v, d, y);
                    case CityLayout.OPEN -> verge(x, z, d, y);
                    default -> data.setType(x, y, z, base(x, z, d));
                }
                // Scorched ground under a fire, flat so the way stays open
                if (d == District.SLUM && site.onFire(tw, u, v) && roll(x, z, 90, 3) == 0) {
                    data.setType(x, y, z, roll(x, z, 91, 2) == 0 ? Material.BLACKSTONE : Material.COARSE_DIRT);
                }
            }
        }
    }

    // Water is left as it is, but for bridges and water gates; the quays get a
    // stone face and a rail
    private boolean riverside(int x, int z, int u, int v, int y) {
        byte cell = layout.cell(u, v);
        if (cell == CityLayout.WATER) {
            return true;
        }
        if (cell == CityLayout.BRIDGE) {
            bridge(x, z, u, v, y);
            return true;
        }
        if (beside(u, v, CityLayout.WATER)) {
            for (int h = TerraformGenerator.seaLevel - 4; h <= y; h++) {
                data.setType(x, h, z, Material.STONE_BRICKS);
            }
            set(x, y + 1, z, Material.STONE_BRICK_WALL);
            return true;
        }
        return false;
    }

    // A thin deck, level with the streets, so boats go under. Only single posts
    // at its edges, far apart, reach the water, and can't dam it.
    private void bridge(int x, int z, int u, int v, int y) {
        data.setType(x, y, z, Material.STONE_BRICKS);
        // Whichever way the deck runs further is the way it crosses
        boolean alongV = run(u, v, 0, 1) >= run(u, v, 1, 0);
        int along = alongV ? v : u;
        boolean edge = alongV
                       ? layout.cell(u - 1, v) != CityLayout.BRIDGE || layout.cell(u + 1, v) != CityLayout.BRIDGE
                       : layout.cell(u, v - 1) != CityLayout.BRIDGE || layout.cell(u, v + 1) != CityLayout.BRIDGE;
        if (edge) {
            int post = Math.floorMod(along, 12);
            if (post == 0) {
                for (int h = TerraformGenerator.seaLevel - 10; h < y; h++) {
                    data.setType(x, h, z, Material.STONE_BRICKS);
                }
            }
            // The arches spring from the posts
            else if (post == 1 || post == 11) {
                slab(x, y - 1, z, Material.STONE_BRICK_SLAB, true);
            }
        }
        if (beside(u, v, CityLayout.WATER)) {
            set(x, y + 1, z, Material.DIORITE_WALL);
            if (Math.floorMod(along, 12) == 0) {
                set(x, y + 2, z, Material.DIORITE_WALL);
                set(x, y + 3, z, Material.LANTERN);
            }
        }
    }

    private int run(int u, int v, int du, int dv) {
        int length = 0;
        for (int way = -1; way <= 1; way += 2) {
            for (int i = 1; i <= 16 && layout.cell(u + way * i * du, v + way * i * dv) == CityLayout.BRIDGE; i++) {
                length++;
            }
        }
        return length;
    }

    private boolean beside(int u, int v, byte type) {
        return layout.cell(u + 1, v) == type || layout.cell(u - 1, v) == type
               || layout.cell(u, v + 1) == type || layout.cell(u, v - 1) == type;
    }

    // Both palaces are paved, walled and lit alike
    private static District style(District d) {
        return d == District.INNER_PALACE ? District.PALACE : d;
    }

    // Two long lotus pools in the gardens north of the inner palace, each
    // crossed by marble-white bridges
    private boolean courtPool(int x, int z, int u, int v, int y) {
        // Where gardens have been laid out, they have lakes of their own
        if (layout.palaceGardens) {
            return false;
        }
        int far = shape.half[1] - 64;
        int across = -v - (far - 30);
        int along = Math.abs(u) - 16;
        if (across < 0 || across > 60 || along < 0 || along > 78) {
            return false;
        }
        byte cell = layout.cell(u, v);
        if (cell == CityLayout.PLOT || cell == CityLayout.WALL) {
            return false;
        }
        boolean rim = across == 0 || across == 60 || along == 0 || along == 78;
        data.setType(x, y - 1, z, Material.CLAY);
        data.setType(x, y, z, rim ? Material.POLISHED_DIORITE : Material.WATER);
        int bridge = Math.floorMod(along - 13, 26);
        if (bridge <= 2) {
            slab(x, y + 1, z, Material.SMOOTH_QUARTZ_SLAB, false);
            if (bridge != 1) {
                set(x, y + 1, z, Material.SMOOTH_QUARTZ);
                set(x, y + 2, z, Material.DIORITE_WALL);
            }
        }
        else if (!rim && roll(x, z, 40, 9) == 0) {
            data.setType(x, y + 1, z, Material.LILY_PAD);
        }
        return true;
    }

    private Material base(int x, int z, District d) {
        int r = roll(x, z, 1, 10);
        return switch (style(d)) {
            case SLUM -> r < 6 ? Material.COARSE_DIRT : r < 9 ? Material.PACKED_MUD : Material.GRASS_BLOCK;
            case OUTSKIRTS -> r < 7 ? Material.GRASS_BLOCK : Material.COARSE_DIRT;
            case MIDDLE -> r < 8 ? Material.GRASS_BLOCK : Material.COARSE_DIRT;
            case RICH -> r < 8 ? Material.GRASS_BLOCK : Material.MOSS_BLOCK;
            case PALACE, INNER_PALACE -> Material.GRASS_BLOCK;
        };
    }

    private void verge(int x, int z, District d, int y) {
        // Ground too small or awkward to build on is planted
        if (d != District.RICH && style(d) != District.PALACE && vegetables(x, z, y)) {
            return;
        }
        Material soil = base(x, z, d);
        data.setType(x, y, z, soil);
        int r = roll(x, z, 2, 100);
        boolean grass = soil == Material.GRASS_BLOCK || soil == Material.MOSS_BLOCK;
        switch (style(d)) {
            case SLUM -> {
                // Every spare corner has something heaped in it
                if (r < 40) {
                    Material clutter = r < 8 ? Material.BARREL
                            : r < 12 ? Material.COMPOSTER
                            : r < 17 ? Material.HAY_BLOCK
                            : r < 27 ? Material.MUD_BRICK_WALL
                            : r < 37 ? Material.SPRUCE_FENCE : Material.OAK_LOG;
                    data.setType(x, y + 1, z, clutter);
                    // Lamps for the alleys, which have no room for posts
                    if (clutter == Material.SPRUCE_FENCE && r < 30) {
                        data.setType(x, y + 2, z, Material.LANTERN);
                    }
                }
                else if (r < 55 && soil != Material.PACKED_MUD) {
                    data.setType(x, y + 1, z, grass ? Material.GRASS : Material.DEAD_BUSH);
                }
            }
            case MIDDLE -> {
                if (grass && r < 20) {
                    data.setType(x, y + 1, z, r < 3 ? Material.POPPY : Material.GRASS);
                }
            }
            case RICH -> {
                if (grass && r >= 97) {
                    bamboo(x, z, y, 3 + roll(x, z, 8, 3));
                }
                else if (grass && r < 25) {
                    data.setType(x, y + 1, z, r < 4 ? Material.FLOWERING_AZALEA
                            : pick(r, Material.ALLIUM, Material.AZURE_BLUET, Material.GRASS));
                }
            }
            case OUTSKIRTS -> {
                if (grass && r < 18) {
                    data.setType(x, y + 1, z, Material.GRASS);
                }
                else if (r >= 99) {
                    data.setType(x, y + 1, z, Material.HAY_BLOCK);
                }
            }
            case PALACE -> {
                if (r < 15) {
                    data.setType(x, y + 1, z, r < 10 ? Material.LILY_OF_THE_VALLEY : Material.AZALEA);
                }
            }
        }
    }

    // A small plot of greens here and there, watered from the middle
    private boolean vegetables(int x, int z, int y) {
        int size = 11;
        int a = Math.floorDiv(x, size);
        int b = Math.floorDiv(z, size);
        long h = ChinaCity.mix(tw.getSeed() + 70, a, b);
        if (Math.floorMod(h, 3L) != 0) {
            return false;
        }
        // Rows of one crop, with a bare margin around the plot
        int across = x - a * size - 5;
        int down = z - b * size - 5;
        if (Math.abs(across) > 3 || Math.abs(down) > 4) {
            return false;
        }
        // Water only where nothing but open ground holds it and no side drops away
        int u = x - site.x;
        int v = z - site.z;
        if (across == 0 && down == 0 && layout.cell(u + 1, v) == CityLayout.OPEN
            && layout.cell(u - 1, v) == CityLayout.OPEN && layout.cell(u, v + 1) == CityLayout.OPEN
            && layout.cell(u, v - 1) == CityLayout.OPEN
            && yAt(x + 1, z) >= y && yAt(x - 1, z) >= y && yAt(x, z + 1) >= y && yAt(x, z - 1) >= y)
        {
            data.setType(x, y, z, Material.WATER);
            return true;
        }
        Farmland soil = (Farmland) Bukkit.createBlockData(Material.FARMLAND);
        soil.setMoisture(soil.getMaximumMoisture());
        data.setBlockData(x, y, z, soil);
        Material crop = switch ((int) Math.floorMod(h >>> 8, 3L)) {
            case 0 -> Material.WHEAT;
            case 1 -> Material.CARROTS;
            default -> Material.BEETROOTS;
        };
        Ageable plant = (Ageable) Bukkit.createBlockData(crop);
        plant.setAge(roll(x, z, 71, plant.getMaximumAge() + 1));
        data.setBlockData(x, y + 1, z, plant);
        return true;
    }

    // Slum tracks of trodden earth, cobbled middle streets with a stone gutter,
    // dressed stone with kerbs and drain grates where the money is
    private void paving(int x, int z, int u, int v, District d, int y) {
        boolean edge = layout.cell(u, v) == CityLayout.EDGE;
        boolean avenue = layout.cell(u, v) == CityLayout.AVENUE;
        // Distance from the middle of the avenue being stood on
        int off = shape.avenueOffset(u, v);
        int r = roll(x, z, 3, 100);
        switch (style(d)) {
            case SLUM -> data.setType(x, y, z, r < 60 ? Material.DIRT_PATH : r < 84 ? Material.COARSE_DIRT
                    : r < 97 ? Material.PACKED_MUD : Material.MUD);
            case OUTSKIRTS -> data.setType(x, y, z, r < 70 ? Material.DIRT_PATH : Material.COARSE_DIRT);
            case MIDDLE -> {
                if (edge || avenue && off == d.avenue) {
                    slab(x, y, z, Material.COBBLESTONE_SLAB, false);
                }
                else if (avenue) {
                    data.setType(x, y, z, r < 70 ? Material.STONE_BRICKS
                            : r < 85 ? Material.CRACKED_STONE_BRICKS : Material.COBBLESTONE);
                }
                else {
                    data.setType(x, y, z, r < 55 ? Material.COBBLESTONE : r < 80 ? Material.GRAVEL : Material.STONE);
                }
            }
            case RICH -> {
                if (avenue && off == d.avenue || edge) {
                    if (Math.floorMod(u + v, 6) == 0) {
                        grate(x, z, y);
                    }
                    else {
                        data.setType(x, y, z, Material.POLISHED_ANDESITE);
                    }
                }
                else {
                    data.setType(x, y, z, avenue && off <= 1 ? Material.SMOOTH_STONE : Material.STONE_BRICKS);
                }
            }
            case PALACE -> {
                if (avenue && off == d.avenue || edge) {
                    if (Math.floorMod(u + v, 5) == 0) {
                        grate(x, z, y);
                    }
                    else {
                        data.setType(x, y, z, Material.POLISHED_DEEPSLATE);
                    }
                }
                else if (avenue) {
                    data.setType(x, y, z, off == 0 ? Material.CHISELED_STONE_BRICKS
                            : off == 1 ? Material.POLISHED_DIORITE : Material.POLISHED_ANDESITE);
                }
                else {
                    data.setType(x, y, z, Math.floorMod(Math.floorDiv(u, 2) + Math.floorDiv(v, 2), 2) == 0
                            ? Material.POLISHED_ANDESITE : Material.STONE_BRICKS);
                }
            }
        }
    }

    private void grate(int x, int z, int y) {
        TrapDoor grate = (TrapDoor) Bukkit.createBlockData(Material.IRON_TRAPDOOR);
        grate.setHalf(Bisected.Half.TOP);
        data.setBlockData(x, y, z, grate);
    }

    private void column(int x, int z, int baseY, int from, int to, Material type) {
        for (int h = baseY + from; h <= baseY + to; h++) {
            set(x, h, z, type);
        }
    }

    private void slab(int x, int height, int z, Material type, boolean top) {
        Slab slab = (Slab) Bukkit.createBlockData(type);
        slab.setType(top ? Slab.Type.TOP : Slab.Type.BOTTOM);
        set(x, height, z, slab);
    }

    // A wall belongs to the district inside it, and is as fine as that district
    private void wall(int x, int z, int u, int v, int y) {
        int k = shape.wallAt(u, v);
        District d = style(shape.districts[k]);
        int along = alongGate(u, v);
        int depth = shape.depth(k, u, v);

        // Where this wall runs at this corner
        int corner = depth + Math.max(Math.abs(u), Math.abs(v));
        if (d == District.PALACE && Math.min(Math.abs(u), Math.abs(v)) > corner - 7) {
            tower(x, z, u, v, corner, y);
            return;
        }
        data.setType(x, y, z, d == District.SLUM ? Material.COARSE_DIRT : Material.STONE_BRICKS);
        if (site.hilly() && d != District.SLUM) {
            data.setType(x, y - 1, z, Material.STONE_BRICKS);
        }
        // Open for the avenues, and for the diagonal roads through a round wall
        if (along <= d.avenue || layout.isGate(u, v)) {
            gate(x, z, d, y);
            return;
        }
        boolean post = along <= d.avenue + 2;
        switch (style(d)) {
            case OUTSKIRTS -> {
            }
            case SLUM -> {
                // Only the outer row of the two stands everywhere, the inner one is patchy
                if (depth > 0 && !post && roll(x, z, 9, 3) == 0) {
                    return;
                }
                if (post) {
                    column(x, z, y, 1, 4, Material.SPRUCE_LOG);
                    return;
                }
                int r = roll(x, z, 4, 100);
                int height = depth > 0 ? 1 + r % 2 : r < 8 ? 2 : r < 55 ? 3 : 4;
                for (int h = 1; h <= height; h++) {
                    set(x, y + h, z, pick(roll(x, z, 4 + h, 3),
                            Material.PACKED_MUD, Material.MUD_BRICKS, Material.PACKED_MUD));
                }
            }
            case MIDDLE -> {
                set(x, y + 1, z, Material.COBBLESTONE);
                // Stretches of the wall have been rebuilt a course higher
                int top = post ? 6 : 4 + (int) Math.floorMod(ChinaCity.mix(tw.getSeed(), (u + v) >> 5, (u - v) >> 5), 2L);
                column(x, z, y, 2, top, Material.STONE_BRICKS);
                slab(x, y + top + 1, z, Material.DEEPSLATE_TILE_SLAB, false);
            }
            case RICH -> {
                set(x, y + 1, z, Material.STONE_BRICKS);
                if (post) {
                    column(x, z, y, 2, 6, Material.STRIPPED_MANGROVE_LOG);
                    set(x, y + 7, z, Material.DEEPSLATE_TILES);
                    return;
                }
                // Now and then a dark lattice panel
                for (int h = 2; h <= 4; h++) {
                    set(x, y + h, z, h == 3 && along % 9 < 2 ? Material.STRIPPED_DARK_OAK_WOOD : Material.CALCITE);
                }
                set(x, y + 5, z, Material.DEEPSLATE_TILES);
                slab(x, y + 6, z, Material.DEEPSLATE_TILE_SLAB, false);
            }
            case PALACE -> {
                column(x, z, y, 1, 2, Material.STONE_BRICKS);
                column(x, z, y, 3, post ? 9 : 6, post ? Material.STRIPPED_MANGROVE_LOG : Material.RED_TERRACOTTA);
                int top = post ? 10 : 7;
                set(x, y + top, z, Material.YELLOW_TERRACOTTA);
                if (depth == 1) {
                    slab(x, y + top + 1, z, Material.SMOOTH_SANDSTONE_SLAB, false);
                }
            }
        }
    }

    // How far along a wall this column is from the gate in it
    private int alongGate(int u, int v) {
        return Math.abs(v) >= Math.abs(u) ? Math.abs(u - shape.avenueU(v)) : Math.abs(v - shape.avenueV(u));
    }

    private void gate(int x, int z, District d, int y) {
        // The way through is paved like the avenue
        data.setType(x, y, z, switch (style(d)) {
            case SLUM, OUTSKIRTS -> Material.DIRT_PATH;
            case MIDDLE -> Material.STONE_BRICKS;
            case RICH -> Material.SMOOTH_STONE;
            case PALACE, INNER_PALACE -> Material.POLISHED_DIORITE;
        });
    }

    // Consistent roof height across a single avenue gate so its timber roof stays level
    private int gateHeight(int k, int u, int v, int reach) {
        if (!site.hilly()) {
            return site.ground;
        }
        if (Math.abs(v) >= Math.abs(u)) {
            int sign = v >= 0 ? 1 : -1;
            int approxV = sign * shape.half[k];
            int u0 = shape.avenueU(approxV);
            int v0 = sign * shape.reach(k, u0, approxV);
            int mid = yAt(site.x + u0, site.z + v0);
            int left = yAt(site.x + u0 - reach, site.z + v0);
            int right = yAt(site.x + u0 + reach, site.z + v0);
            return Math.max(mid, Math.max(left, right));
        }
        int sign = u >= 0 ? 1 : -1;
        int approxU = sign * shape.half[k];
        int v0 = shape.avenueV(approxU);
        int u0 = sign * shape.reach(k, approxU, v0);
        int mid = yAt(site.x + u0, site.z + v0);
        int left = yAt(site.x + u0, site.z + v0 - reach);
        int right = yAt(site.x + u0, site.z + v0 + reach);
        return Math.max(mid, Math.max(left, right));
    }

    /**
     * A gate tower over each place where an avenue goes through a wall: a timber
     * hall under a tiled roof with raised corners, grander the further in
     */
    private void gateTower(int x, int z, int u, int v) {
        int along = alongGate(u, v);
        for (int k = 0; k < shape.half.length; k++) {
            District d = style(shape.districts[k]);
            if (d.wall == 0) {
                continue;
            }
            int reach = d.avenue + (d == District.PALACE ? 4 : 3);
            // From one block outside the wall to one block inside it
            int depth = shape.depth(k, u, v);
            if (along > reach || depth < -1 || depth > d.wall) {
                continue;
            }
            int y = gateHeight(k, u, v, reach);
            int localY = yAt(x, z);
            boolean eave = depth == -1 || depth == d.wall || along == reach;
            boolean tip = along == reach && (depth == -1 || depth == d.wall);
            boolean ridge = depth == d.wall / 2 && along < reach;
            boolean post = (along == d.avenue + 1) && depth >= 0 && depth < d.wall;
            switch (style(d)) {
                case OUTSKIRTS -> {
                }
                case SLUM -> roof(x, z, y, 5, Material.MUD_BRICK_SLAB, Material.MUD_BRICKS, eave, tip, ridge);
                case MIDDLE -> {
                    if (post) {
                        for (int h = Math.min(localY + 5, y + 5); h <= y + 6; h++) {
                            set(x, h, z, Material.STRIPPED_SPRUCE_LOG);
                        }
                    }
                    roof(x, z, y, 7, Material.DEEPSLATE_TILE_SLAB, Material.DEEPSLATE_TILES, eave, tip, ridge);
                }
                case RICH -> {
                    if (post) {
                        for (int h = Math.min(localY + 6, y + 6); h <= y + 7; h++) {
                            set(x, h, z, Material.STRIPPED_MANGROVE_LOG);
                        }
                    }
                    if (!eave) {
                        set(x, y + 6, z, Material.STRIPPED_MANGROVE_WOOD);
                    }
                    else if (along == d.avenue - 1) {
                        hangingLantern(x, y + 7, z);
                    }
                    roof(x, z, y, 8, Material.DEEPSLATE_TILE_SLAB, Material.DEEPSLATE_TILES, eave, tip, ridge);
                }
                case PALACE -> {
                    // Two eaves, one over the other, with an open hall between
                    if (!eave) {
                        set(x, y + 7, z, Material.RED_TERRACOTTA);
                        set(x, y + 8, z, Material.STRIPPED_MANGROVE_WOOD);
                    }
                    else if (along == d.avenue - 1) {
                        hangingLantern(x, y + 8, z);
                    }
                    roof(x, z, y, 9, Material.SMOOTH_SANDSTONE_SLAB, Material.YELLOW_TERRACOTTA, eave, tip, false);
                    if (!eave && (post || along % 3 == 0)) {
                        column(x, z, y, 10, 11, Material.STRIPPED_MANGROVE_LOG);
                    }
                    if (along < reach && depth >= 0 && depth < d.wall) {
                        set(x, y + 12, z, Material.YELLOW_TERRACOTTA);
                        if (depth == 1) {
                            set(x, y + 13, z, Material.YELLOW_TERRACOTTA);
                            slab(x, y + 14, z, Material.SMOOTH_SANDSTONE_SLAB, false);
                        }
                    }
                    else {
                        slab(x, y + 12, z, Material.SMOOTH_SANDSTONE_SLAB, false);
                        if (tip) {
                            set(x, y + 13, z, Material.YELLOW_TERRACOTTA);
                        }
                    }
                }
            }
        }
    }

    // One layer of tiled roof: thin at the eaves, turned up at the corners
    private void roof(int x, int z, int y, int height, Material tileSlab, Material tile,
                      boolean eave, boolean tip, boolean ridge)
    {
        if (tip) {
            slab(x, y + height, z, tileSlab, true);
            slab(x, y + height + 1, z, tileSlab, false);
        }
        else if (eave) {
            slab(x, y + height, z, tileSlab, false);
        }
        else {
            set(x, y + height, z, tile);
            if (ridge) {
                slab(x, y + height + 1, z, tileSlab, false);
            }
        }
    }

    private void hangingLantern(int x, int height, int z) {
        Lantern lantern = (Lantern) Bukkit.createBlockData(Material.LANTERN);
        lantern.setHanging(true);
        set(x, height, z, lantern);
    }

    // The corner towers of the palace
    private void tower(int x, int z, int u, int v, int half, int y) {
        data.setType(x, y, z, Material.STONE_BRICKS);
        column(x, z, y, 1, 2, Material.STONE_BRICKS);
        column(x, z, y, 3, 10, Material.RED_TERRACOTTA);
        set(x, y + 11, z, Material.YELLOW_TERRACOTTA);
        if (half - Math.abs(u) == 1 || half - Math.abs(v) == 1) {
            set(x, y + 12, z, Material.YELLOW_TERRACOTTA);
        }
        else {
            slab(x, y + 12, z, Material.SMOOTH_SANDSTONE_SLAB, false);
        }
    }

    void furnish(@NotNull List<CityLayout.Plot> plots) {
        // Trees are a few blocks wide, so those just outside the chunk count too
        for (int x = startX - 3; x < startX + 19; x++) {
            for (int z = startZ - 3; z < startZ + 19; z++) {
                int u = x - site.x;
                int v = z - site.z;
                District d = site.district(u, v);
                if (d == null) {
                    continue;
                }
                if (here(x, z)) {
                    gateTower(x, z, u, v);
                }
                byte cell = layout.cell(u, v);
                if (cell == CityLayout.AVENUE && isTreeSpot(u, v, style(d))) {
                    tree(x, z, yAt(x, z), style(d));
                }
                else if (cell == CityLayout.OPEN && isGardenTree(u, v, style(d))) {
                    int y = yAt(x, z);
                    if (style(d) == District.PALACE) {
                        tree(x, z, y, style(d));
                    }
                    else {
                        willow(x, z, y);
                    }
                }
                else if (cell == CityLayout.EDGE) {
                    lamp(x, z, u, v, yAt(x, z), style(d));
                }
            }
        }
        for (CityLayout.Plot plot : plots) {
            if (plot.square()) {
                square(plot);
            }
        }
    }

    private boolean isTreeSpot(int u, int v, District d) {
        if (d != District.RICH && d != District.PALACE) {
            return false;
        }
        int row = d.avenue - 1;
        return Math.abs(u - shape.avenueU(v)) == row && Math.floorMod(v, 12) == 6
               || Math.abs(v - shape.avenueV(u)) == row && Math.floorMod(u, 12) == 6;
    }

    // One tree somewhere in each square of a rough grid, where there is open ground all round it
    private boolean isGardenTree(int u, int v, District d) {
        int size = d == District.RICH || d == District.PALACE ? 9 : 13;
        int a = Math.floorDiv(u, size);
        int b = Math.floorDiv(v, size);
        long h = ChinaCity.mix(tw.getSeed() + 60, site.x + a, site.z + b);
        if (u != a * size + (int) Math.floorMod(h, (long) size)
            || v != b * size + (int) Math.floorMod(h >>> 16, (long) size)
            || Math.floorMod(h >>> 32, 2L) != 0)
        {
            return false;
        }
        // Clear of the garden pools
        int far = shape.half[shape.half.length > 2 ? 1 : 0] - 64;
        if (d == District.PALACE && -v >= far - 33 && -v <= far + 33 && Math.abs(u) <= 97) {
            return false;
        }
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                if (layout.cell(u + i, v + j) != CityLayout.OPEN) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isSide(int u, int v) {
        byte cell = layout.cell(u, v);
        return cell == CityLayout.PLOT || cell == CityLayout.WALL || cell == CityLayout.OPEN
               || cell == CityLayout.SQUARE;
    }

    private void lamp(int x, int z, int u, int v, int y, District d) {
        // Nothing goes in a lane only a block wide
        if (isSide(u - 1, v) && isSide(u + 1, v) || isSide(u, v - 1) && isSide(u, v + 1)) {
            return;
        }
        // Spaced along whichever way the street runs
        boolean runsAlongV = isSide(u - 1, v) || isSide(u + 1, v);
        int along = runsAlongV ? v : u;
        // No one lights the tracks outside the walls
        if (d == District.OUTSKIRTS) {
            return;
        }
        int spacing = switch (style(d)) {
            case OUTSKIRTS -> 0;
            case SLUM -> 23;
            case MIDDLE -> 15;
            case RICH -> 11;
            case PALACE, INNER_PALACE -> 9;
        };
        if (Math.floorMod(along, spacing) != 0) {
            return;
        }
        int du = runsAlongV ? 0 : 1;
        int dv = runsAlongV ? 1 : 0;
        switch (style(d)) {
            case OUTSKIRTS -> {
            }
            case SLUM -> {
                // Bamboo poles, half of them without their lantern
                column(x, z, y, 1, 3, Material.BAMBOO_FENCE);
                if (roll(x, z, 20, 2) == 0) {
                    if (!blocked(x + du, z + dv)) {
                        arm(x, z, y, du, dv, 3, Material.BAMBOO_FENCE);
                        hangingLantern(x + du, y + 2, z + dv);
                    }
                }
            }
            case MIDDLE -> lampPost(x, z, y, du, dv, Material.DARK_OAK_FENCE, Material.DEEPSLATE_TILE_SLAB);
            case RICH -> lampPost(x, z, y, du, dv, Material.MANGROVE_FENCE, Material.DEEPSLATE_TILE_SLAB);
            case PALACE -> {
                lampPost(x, z, y, du, dv, Material.MANGROVE_FENCE, Material.SMOOTH_SANDSTONE_SLAB);
                arm(x, z, y, -du, -dv, 4, Material.MANGROVE_FENCE);
                if (!blocked(x - du, z - dv)) {
                    slab(x - du, y + 5, z - dv, Material.SMOOTH_SANDSTONE_SLAB, false);
                    hangingLantern(x - du, y + 3, z - dv);
                }
            }
        }
    }

    private boolean blocked(int x, int z) {
        byte cell = layout.cell(x - site.x, z - site.z);
        return cell == CityLayout.PLOT || cell == CityLayout.WALL;
    }

    private void lampPost(int x, int z, int y, int du, int dv, Material wood, Material cap) {
        column(x, z, y, 1, 4, wood);
        slab(x, y + 5, z, cap, false);
        if (!blocked(x + du, z + dv)) {
            arm(x, z, y, du, dv, 4, wood);
            slab(x + du, y + 5, z + dv, cap, false);
            hangingLantern(x + du, y + 3, z + dv);
        }
    }

    // A rail out from a post, joined on to it
    private void arm(int x, int z, int y, int du, int dv, int height, Material wood) {
        if (blocked(x + du, z + dv)) {
            return;
        }
        BlockFace out = du > 0 ? BlockFace.EAST : du < 0 ? BlockFace.WEST : dv > 0 ? BlockFace.SOUTH : BlockFace.NORTH;
        MultipleFacing post = (here(x, z) && data.getBlockData(x, y + height, z) instanceof MultipleFacing existing
                               && existing.getMaterial() == wood)
                ? existing : (MultipleFacing) Bukkit.createBlockData(wood);
        MultipleFacing rail = (MultipleFacing) Bukkit.createBlockData(wood);
        post.setFace(out, true);
        rail.setFace(out.getOppositeFace(), true);
        set(x, y + height, z, post);
        set(x + du, y + height, z + dv, rail);
    }

    private void leaves(int x, int height, int z, Material type) {
        if (here(x, z) && data.getType(x, height, z) == Material.AIR) {
            Leaves leaves = (Leaves) Bukkit.createBlockData(type);
            leaves.setPersistent(true);
            data.setBlockData(x, height, z, leaves);
        }
    }

    private void bamboo(int x, int z, int y, int height) {
        for (int h = 1; h <= height; h++) {
            Bamboo cane = (Bamboo) Bukkit.createBlockData(Material.BAMBOO);
            cane.setAge(1);
            cane.setLeaves(h == height ? Bamboo.Leaves.LARGE : h == height - 1 ? Bamboo.Leaves.SMALL
                    : Bamboo.Leaves.NONE);
            set(x, y + h, z, cane);
        }
    }

    // A weeping willow for the water's edge
    private void willow(int x, int z, int y) {
        set(x, y, z, Material.ROOTED_DIRT);
        column(x, z, y, 1, 4, Material.OAK_LOG);
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                int ring = Math.max(Math.abs(a), Math.abs(b));
                if (Math.abs(a) + Math.abs(b) <= 3) {
                    leaves(x + a, y + 5, z + b, Material.OAK_LEAVES);
                }
                if (ring == 2 && roll(x + a, z + b, 50, 3) > 0) {
                    for (int h = 4; h >= 3 - roll(x + a, z + b, 51, 2); h--) {
                        leaves(x + a, y + h, z + b, Material.OAK_LEAVES);
                    }
                }
            }
        }
        leaves(x, y + 6, z, Material.OAK_LEAVES);
    }

    // Cherries along the rich avenues, pines within the palace walls
    private void tree(int x, int z, int y, District d) {
        set(x, y, z, Material.ROOTED_DIRT);
        boolean pine = d == District.PALACE;
        column(x, z, y, 1, pine ? 6 : 4, pine ? Material.SPRUCE_LOG : Material.CHERRY_LOG);
        Material foliage = pine ? Material.SPRUCE_LEAVES : Material.CHERRY_LEAVES;
        int bottom = pine ? 3 : 4;
        int top = pine ? 7 : 6;
        for (int h = bottom; h <= top; h++) {
            int r;
            if (pine) {
                r = h == 7 ? 0 : h == 6 || h % 2 == 0 ? 1 : 2;
            }
            else {
                r = h == 6 ? 1 : 2;
            }
            for (int a = -r; a <= r; a++) {
                for (int b = -r; b <= r; b++) {
                    if (Math.abs(a) + Math.abs(b) <= r + (pine ? 0 : 1)) {
                        leaves(x + a, y + h, z + b, foliage);
                    }
                }
            }
        }
    }

    // Public squares: a plain well, a covered well with stalls, or a lotus pond
    private void square(CityLayout.Plot plot) {
        int minX = site.x + plot.minU();
        int minZ = site.z + plot.minV();
        int maxX = minX + plot.sizeU() - 1;
        int maxZ = minZ + plot.sizeV() - 1;
        int cx = (minX + maxX) / 2;
        int cz = (minZ + maxZ) / 2;
        int y = site.plotBase(tw, plot);
        if (site.hilly()) {
            terraceSquare(minX, minZ, maxX, maxZ, y, plot.district());
        }
        switch (plot.district()) {
            case SLUM -> {
                well(cx, cz, y, Material.COBBLESTONE, Material.MOSSY_COBBLESTONE);
                set(cx + 2, y + 1, cz + 1, Material.BARREL);
                set(cx - 2, y + 1, cz - 2, Material.COMPOSTER);
            }
            case MIDDLE -> {
                for (int x = minX; x <= maxX; x++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        set(x, y, z, roll(x, z, 30, 4) == 0 ? Material.COBBLESTONE : Material.STONE_BRICKS);
                    }
                }
                well(cx, cz, y, Material.STONE_BRICKS, Material.STONE_BRICKS);
                // A little pavilion over the well
                for (int a : new int[] {-2, 2}) {
                    for (int b : new int[] {-2, 2}) {
                        column(cx + a, cz + b, y, 1, 3, Material.MANGROVE_FENCE);
                    }
                }
                for (int a = -3; a <= 3; a++) {
                    for (int b = -3; b <= 3; b++) {
                        int ring = Math.max(Math.abs(a), Math.abs(b));
                        boolean tip = Math.abs(a) == 3 && Math.abs(b) == 3;
                        roof(cx + a, cz + b, y, ring <= 1 ? 5 : 4, Material.DEEPSLATE_TILE_SLAB,
                                Material.DEEPSLATE_TILES, ring == 3 || ring == 1, tip, ring == 0);
                    }
                }
                stall(minX, minZ, y);
                stall(maxX - 2, maxZ - 1, y);
            }
            case RICH -> pond(minX, minZ, maxX, maxZ, y);
            default -> {
            }
        }
    }

    private void terraceSquare(int minX, int minZ, int maxX, int maxZ, int y, District d) {
        int x0 = Math.max(startX, minX);
        int x1 = Math.min(startX + 15, maxX);
        int z0 = Math.max(startZ, minZ);
        int z1 = Math.min(startZ + 15, maxZ);
        Material edge = d == District.RICH ? Material.STONE_BRICKS
                : d == District.MIDDLE ? Material.COBBLESTONE : Material.PACKED_MUD;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int localY = yAt(x, z);
                boolean rim = x == minX || z == minZ || x == maxX || z == maxZ;
                if (localY > y) {
                    for (int h = y + 1; h <= localY; h++) {
                        data.setType(x, h, z, Material.AIR);
                    }
                    data.setType(x, y - 1, z, Material.DIRT);
                    data.setType(x, y, z, base(x, z, d));
                }
                else if (localY < y) {
                    Material fill = rim ? edge : Material.DIRT;
                    int bottom = rim ? localY - 1 : localY;
                    for (int h = bottom; h < y; h++) {
                        data.setType(x, h, z, fill);
                    }
                    data.setType(x, y, z, rim ? edge : base(x, z, d));
                }
            }
        }
    }

    private void well(int x, int z, int y, Material rim, Material worn) {
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                set(x + a, y - 1, z + b, Material.STONE);
                if (a != 0 || b != 0) {
                    set(x + a, y, z + b, rim);
                    set(x + a, y + 1, z + b, (a + b) % 2 == 0 ? rim : worn);
                }
            }
        }
        set(x, y, z, Material.WATER);
    }

    // A market stall under a bamboo mat, with a strip of red cloth
    private void stall(int x, int z, int y) {
        for (int a = 0; a <= 2; a++) {
            for (int b = 0; b <= 1; b++) {
                if (a != 1) {
                    column(x + a, z + b, y, 1, 2, Material.BAMBOO_FENCE);
                }
                if (b == 0) {
                    set(x + a, y + 3, z + b, Material.RED_WOOL);
                }
                else {
                    slab(x + a, y + 3, z + b, Material.BAMBOO_MOSAIC_SLAB, false);
                }
            }
        }
        set(x + 1, y + 1, z, Material.BARREL);
        set(x + 1, y + 1, z + 1, Material.COMPOSTER);
    }

    // A lotus pond crossed by a zigzag bridge, with willows and bamboo around it
    private void pond(int minX, int minZ, int maxX, int maxZ, int y) {
        int middle = (minZ + maxZ) / 2;
        for (int x = minX + 3; x <= maxX - 3; x++) {
            // The bridge turns every four blocks, overlapping so it can be walked
            int leg = Math.floorDiv(x - minX - 3, 4);
            for (int z = minZ + 3; z <= maxZ - 3; z++) {
                boolean rim = x == minX + 3 || x == maxX - 3 || z == minZ + 3 || z == maxZ - 3;
                set(x, y - 1, z, Material.CLAY);
                set(x, y, z, rim ? Material.POLISHED_ANDESITE : Material.WATER);
                int off = z - middle - (leg % 2 == 0 ? 0 : 2);
                boolean turn = Math.floorMod(x - minX - 3, 4) == 0 && z - middle >= 0 && z - middle <= 3;
                if (off >= 0 && off <= 1 || turn) {
                    slab(x, y + 1, z, Material.STONE_BRICK_SLAB, false);
                }
                else if (!rim && roll(x, z, 31, 7) == 0) {
                    set(x, y + 1, z, Material.LILY_PAD);
                }
            }
        }
        willow(minX + 2, minZ + 2, y);
        willow(maxX - 2, maxZ - 2, y);
        for (int a = 0; a < 3; a++) {
            bamboo(maxX - a, minZ + a % 2, y, 4 + a);
            bamboo(minX + a, maxZ - a % 2, y, 4 + a);
        }
    }
}

package org.terraform.structure.chinacity;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.block.data.type.Wall;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.version.V_1_19;
import org.terraform.utils.version.V_1_21_6;
import org.terraform.utils.version.V_26_2;

import java.util.List;

/**
 * Streets, walls, gate towers, lamps, squares, dome support columns, hanging
 * lantern chains, cavern-wall blending, and variant-specific overgrowth for an
 * underground Chinese cave city.
 */
final class CaveCityStreets {
    private static final int COLUMN_SPACING = 36;

    private final TerraformWorld tw;
    private final PopulatorDataAbstract data;
    private final ChinaCaveCity.CaveSite cave;
    private final CaveCityVariant variant;
    private final CityLayout layout;
    private final CityShape shape;
    private final int startX, startZ, y;

    CaveCityStreets(@NotNull TerraformWorld tw,
                    @NotNull PopulatorDataAbstract data,
                    ChinaCaveCity.@NotNull CaveSite cave,
                    @NotNull CityLayout layout,
                    int startX,
                    int startZ)
    {
        this.tw = tw;
        this.data = data;
        this.cave = cave;
        this.variant = cave.variant;
        this.layout = layout;
        this.shape = cave.shape;
        this.startX = startX;
        this.startZ = startZ;
        this.y = cave.floorY;
    }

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

    private void setClamped(int x, int height, int z, Material type, int maxY) {
        if (height <= maxY && here(x, z)) {
            data.setType(x, height, z, type);
        }
    }

    private void setClamped(int x, int height, int z, BlockData block, int maxY) {
        if (height <= maxY && here(x, z)) {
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

    private static District style(District d) {
        return d == District.INNER_PALACE ? District.PALACE : d;
    }

    private Material lanternMaterial() {
        return variant == CaveCityVariant.DEEP_DARK ? Material.SOUL_LANTERN : Material.LANTERN;
    }

    void ground() {
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int u = x - cave.x;
                int v = z - cave.z;
                District d = cave.district(u, v);
                if (d == null) {
                    continue;
                }
                int ceilY = cave.ceilY(tw, x, z);
                int maxY = ceilY - 2;
                if (maxY <= y + 1) {
                    continue;
                }
                // Clear stray cave rubble inside city headroom while preserving ceiling decorations
                int clearTop = Math.min(y + 18, ceilY - 4);
                for (int h = y + 1; h <= clearTop; h++) {
                    if (data.getType(x, h, z) != Material.AIR) {
                        data.setType(x, h, z, Material.AIR);
                    }
                }
                data.setType(x, y - 1, z, Material.DEEPSLATE);
                switch (layout.cell(u, v)) {
                    case CityLayout.WALL -> wall(x, z, u, v, maxY);
                    case CityLayout.STREET, CityLayout.EDGE, CityLayout.AVENUE -> paving(x, z, u, v, d);
                    case CityLayout.OPEN -> verge(x, z, d, maxY);
                    default -> data.setType(x, y, z, base(x, z, d));
                }
            }
        }
    }

    private Material base(int x, int z, District d) {
        int r = roll(x, z, 11, 10);
        return switch (variant) {
            case LUSH -> r < 6 ? Material.MOSS_BLOCK : r < 9 ? Material.GRASS_BLOCK : Material.ROOTED_DIRT;
            case DRIPSTONE -> r < 5 ? Material.DRIPSTONE_BLOCK : r < 8 ? Material.CALCITE : Material.COARSE_DIRT;
            case DEEP_DARK -> (V_1_19.SCULK != null && r < 5) ? V_1_19.SCULK : Material.DEEPSLATE;
            case BLUESHROOM -> r < 7 ? Material.GRASS_BLOCK : Material.WARPED_NYLIUM;
            case CRYSTALLINE -> r < 5 ? Material.CALCITE : r < 8 ? Material.AMETHYST_BLOCK : Material.STONE;
            case SULFUR -> r < 4 ? Material.TUFF : r < 7 ? Material.GRANITE : V_26_2.SULFUR;
            case CLASSIC -> switch (style(d)) {
                case SLUM -> r < 5 ? Material.COARSE_DIRT : r < 8 ? Material.PACKED_MUD : Material.COBBLED_DEEPSLATE;
                case OUTSKIRTS, MIDDLE -> r < 6 ? Material.STONE : Material.COARSE_DIRT;
                case RICH, PALACE, INNER_PALACE -> r < 7 ? Material.MOSS_BLOCK : Material.STONE_BRICKS;
            };
        };
    }

    private void verge(int x, int z, District d, int maxY) {
        Material soil = base(x, z, d);
        data.setType(x, y, z, soil);
        int r = roll(x, z, 12, 100);
        if (y + 1 > maxY) {
            return;
        }
        // Variant-specific open ground accents
        switch (variant) {
            case LUSH -> {
                if (r < 10) {
                    data.setType(x, y + 1, z, r < 4 ? Material.FLOWERING_AZALEA : Material.AZALEA);
                }
                else if (r < 34) {
                    data.setType(x, y + 1, z, Material.MOSS_CARPET);
                }
                return;
            }
            case DRIPSTONE -> {
                if (r < 8 && soil == Material.DRIPSTONE_BLOCK) {
                    data.setType(x, y + 1, z, Material.POINTED_DRIPSTONE);
                }
                else if (r < 14) {
                    data.setType(x, y + 1, z, Material.CALCITE);
                }
                return;
            }
            case DEEP_DARK -> {
                // Never place sculk shriekers
                if (r < 5 && V_1_19.SCULK_CATALYST != null) {
                    data.setType(x, y + 1, z, V_1_19.SCULK_CATALYST);
                }
                else if (r < 9 && V_1_19.SCULK_SENSOR != null) {
                    data.setType(x, y + 1, z, V_1_19.SCULK_SENSOR);
                }
                else if (r < 22 && V_1_19.SCULK_VEIN != null) {
                    MultipleFacing vein = (MultipleFacing) Bukkit.createBlockData(V_1_19.SCULK_VEIN);
                    vein.setFace(BlockFace.DOWN, true);
                    data.setBlockData(x, y + 1, z, vein);
                }
                return;
            }
            case BLUESHROOM -> {
                if (r < 14) {
                    data.setType(x, y + 1, z, r < 5 ? Material.WARPED_FUNGUS : Material.WARPED_ROOTS);
                }
                else if (r < 18) {
                    data.setType(x, y + 1, z, Material.BROWN_MUSHROOM);
                }
                else if (r == 99) {
                    data.setType(x, y + 1, z, Material.SHROOMLIGHT);
                }
                return;
            }
            case CRYSTALLINE -> {
                if (r < 10 && soil == Material.AMETHYST_BLOCK) {
                    Directional cluster = (Directional) Bukkit.createBlockData(Material.AMETHYST_CLUSTER);
                    cluster.setFacing(BlockFace.UP);
                    data.setBlockData(x, y + 1, z, cluster);
                }
                else if (r < 20) {
                    MultipleFacing lichen = (MultipleFacing) Bukkit.createBlockData(Material.GLOW_LICHEN);
                    lichen.setFace(BlockFace.DOWN, true);
                    data.setBlockData(x, y + 1, z, lichen);
                }
                return;
            }
            case SULFUR -> {
                if (r < 8 && soil == V_26_2.SULFUR) {
                    data.setBlockData(x, y + 1, z, V_26_2.sulfurSpikeTip());
                }
                else if (r < 13) {
                    data.setType(x, y, z, Material.WATER);
                    data.setType(x, y - 1, z, V_26_2.SULFUR);
                }
                return;
            }
            case CLASSIC -> {
                if (style(d) == District.SLUM && r < 24) {
                    Material clutter = r < 6 ? Material.BARREL
                            : r < 12 ? Material.MUD_BRICK_WALL
                            : r < 18 ? Material.SPRUCE_FENCE : Material.COBBLED_DEEPSLATE_WALL;
                    data.setType(x, y + 1, z, clutter);
                    if (clutter == Material.SPRUCE_FENCE && r < 15 && y + 2 <= maxY) {
                        data.setType(x, y + 2, z, lanternMaterial());
                    }
                }
                else if (r < 14) {
                    data.setType(x, y + 1, z, r < 7 ? Material.BROWN_MUSHROOM : Material.RED_MUSHROOM);
                }
            }
        }
    }

    private void paving(int x, int z, int u, int v, District d) {
        boolean edge = layout.cell(u, v) == CityLayout.EDGE;
        boolean avenue = layout.cell(u, v) == CityLayout.AVENUE;
        int off = shape.avenueOffset(u, v);
        int r = roll(x, z, 13, 100);
        switch (style(d)) {
            case SLUM, OUTSKIRTS -> data.setType(x, y, z, r < 50 ? Material.COBBLED_DEEPSLATE
                    : r < 80 ? Material.COARSE_DIRT : Material.PACKED_MUD);
            case MIDDLE -> {
                if (edge || avenue && off == d.avenue) {
                    slab(x, y, z, Material.DEEPSLATE_BRICK_SLAB, false);
                }
                else if (avenue) {
                    data.setType(x, y, z, r < 70 ? Material.STONE_BRICKS
                            : r < 85 ? Material.CRACKED_STONE_BRICKS : Material.COBBLED_DEEPSLATE);
                }
                else {
                    data.setType(x, y, z, r < 55 ? Material.COBBLESTONE : r < 80 ? Material.GRAVEL : Material.DEEPSLATE_BRICKS);
                }
            }
            case RICH -> {
                if (avenue && off == d.avenue || edge) {
                    if (Math.floorMod(u + v, 6) == 0) {
                        grate(x, z);
                    }
                    else {
                        data.setType(x, y, z, Material.POLISHED_DEEPSLATE);
                    }
                }
                else {
                    data.setType(x, y, z, avenue && off <= 1 ? Material.SMOOTH_STONE : Material.STONE_BRICKS);
                }
            }
            case PALACE -> {
                if (avenue && off == d.avenue || edge) {
                    if (Math.floorMod(u + v, 5) == 0) {
                        grate(x, z);
                    }
                    else {
                        data.setType(x, y, z, Material.POLISHED_DEEPSLATE);
                    }
                }
                else if (avenue) {
                    data.setType(x, y, z, off == 0 ? Material.CHISELED_DEEPSLATE
                            : off == 1 ? Material.POLISHED_DIORITE : Material.POLISHED_ANDESITE);
                }
                else {
                    data.setType(x, y, z, Math.floorMod(Math.floorDiv(u, 2) + Math.floorDiv(v, 2), 2) == 0
                            ? Material.POLISHED_ANDESITE : Material.DEEPSLATE_BRICKS);
                }
            }
        }
        // Subtle variant overgrowth creeping into street edges
        applyStreetOvergrowth(x, z, r);
    }

    private void applyStreetOvergrowth(int x, int z, int r) {
        if (r >= 94) {
            switch (variant) {
                case LUSH -> data.setType(x, y, z, Material.MOSS_BLOCK);
                case DRIPSTONE -> data.setType(x, y, z, r >= 97 ? Material.CALCITE : Material.DRIPSTONE_BLOCK);
                case DEEP_DARK -> {
                    if (V_1_19.SCULK != null) {
                        data.setType(x, y, z, V_1_19.SCULK);
                    }
                }
                case BLUESHROOM -> data.setType(x, y, z, Material.WARPED_PLANKS);
                case CRYSTALLINE -> data.setType(x, y, z, r >= 97 ? Material.AMETHYST_BLOCK : Material.CALCITE);
                case SULFUR -> data.setType(x, y, z, r >= 97 ? Material.GRANITE : Material.TUFF);
                case CLASSIC -> {
                }
            }
        }
    }

    private void grate(int x, int z) {
        TrapDoor grate = (TrapDoor) Bukkit.createBlockData(Material.IRON_TRAPDOOR);
        grate.setHalf(Bisected.Half.TOP);
        data.setBlockData(x, y, z, grate);
    }

    private void column(int x, int z, int from, int to, Material type, int maxY) {
        int top = Math.min(y + to, maxY);
        for (int h = y + from; h <= top; h++) {
            set(x, h, z, type);
        }
    }

    private void slab(int x, int height, int z, Material type, boolean top) {
        Slab slab = (Slab) Bukkit.createBlockData(type);
        slab.setType(top ? Slab.Type.TOP : Slab.Type.BOTTOM);
        set(x, height, z, slab);
    }

    private void slabClamped(int x, int height, int z, Material type, boolean top, int maxY) {
        if (height <= maxY) {
            slab(x, height, z, type, top);
        }
    }

    private void wall(int x, int z, int u, int v, int maxY) {
        int k = shape.wallAt(u, v);
        District d = style(shape.districts[k]);
        int along = alongGate(u, v);
        int depth = shape.depth(k, u, v);

        int corner = depth + Math.max(Math.abs(u), Math.abs(v));
        if (d == District.PALACE && Math.min(Math.abs(u), Math.abs(v)) > corner - 7) {
            tower(x, z, u, v, corner, maxY);
            return;
        }
        data.setType(x, y, z, d == District.SLUM ? Material.COBBLED_DEEPSLATE : Material.STONE_BRICKS);
        if (along <= d.avenue || layout.isGate(u, v)) {
            gate(x, z, d);
            return;
        }
        boolean post = along <= d.avenue + 2;
        switch (style(d)) {
            case OUTSKIRTS -> {
            }
            case SLUM -> {
                if (depth > 0 && !post && roll(x, z, 19, 3) == 0) {
                    return;
                }
                if (post) {
                    column(x, z, 1, 4, variant == CaveCityVariant.BLUESHROOM ? Material.WARPED_STEM : Material.SPRUCE_LOG, maxY);
                    return;
                }
                int r = roll(x, z, 14, 100);
                int height = depth > 0 ? 1 + r % 2 : r < 8 ? 2 : r < 55 ? 3 : 4;
                for (int h = 1; h <= height && y + h <= maxY; h++) {
                    set(x, y + h, z, pick(roll(x, z, 14 + h, 3),
                            Material.PACKED_MUD, Material.MUD_BRICKS, Material.COBBLED_DEEPSLATE));
                }
            }
            case MIDDLE -> {
                setClamped(x, y + 1, z, Material.COBBLED_DEEPSLATE, maxY);
                int top = post ? 6 : 4 + (int) Math.floorMod(ChinaCity.mix(tw.getSeed(), (u + v) >> 5, (u - v) >> 5), 2L);
                column(x, z, 2, top, Material.STONE_BRICKS, maxY);
                slabClamped(x, y + top + 1, z, Material.DEEPSLATE_TILE_SLAB, false, maxY);
            }
            case RICH -> {
                setClamped(x, y + 1, z, Material.STONE_BRICKS, maxY);
                if (post) {
                    column(x, z, 2, 6, variant == CaveCityVariant.BLUESHROOM ? Material.STRIPPED_WARPED_STEM : Material.STRIPPED_MANGROVE_LOG, maxY);
                    setClamped(x, y + 7, z, Material.DEEPSLATE_TILES, maxY);
                    return;
                }
                for (int h = 2; h <= 4 && y + h <= maxY; h++) {
                    set(x, y + h, z, h == 3 && along % 9 < 2 ? Material.STRIPPED_DARK_OAK_WOOD : Material.CALCITE);
                }
                setClamped(x, y + 5, z, Material.DEEPSLATE_TILES, maxY);
                slabClamped(x, y + 6, z, Material.DEEPSLATE_TILE_SLAB, false, maxY);
            }
            case PALACE -> {
                column(x, z, 1, 2, Material.DEEPSLATE_BRICKS, maxY);
                column(x, z, 3, post ? 9 : 6, post ? Material.STRIPPED_MANGROVE_LOG : Material.RED_TERRACOTTA, maxY);
                int top = post ? 10 : 7;
                setClamped(x, y + top, z, Material.YELLOW_TERRACOTTA, maxY);
                if (depth == 1) {
                    slabClamped(x, y + top + 1, z, Material.SMOOTH_SANDSTONE_SLAB, false, maxY);
                }
            }
        }
    }

    private int alongGate(int u, int v) {
        return Math.abs(v) >= Math.abs(u) ? Math.abs(u - shape.avenueU(v)) : Math.abs(v - shape.avenueV(u));
    }

    private void gate(int x, int z, District d) {
        data.setType(x, y, z, switch (style(d)) {
            case SLUM, OUTSKIRTS -> Material.COBBLED_DEEPSLATE;
            case MIDDLE -> Material.STONE_BRICKS;
            case RICH -> Material.SMOOTH_STONE;
            case PALACE, INNER_PALACE -> Material.POLISHED_DIORITE;
        });
    }

    private void tower(int x, int z, int u, int v, int half, int maxY) {
        data.setType(x, y, z, Material.DEEPSLATE_BRICKS);
        column(x, z, 1, 2, Material.STONE_BRICKS, maxY);
        column(x, z, 3, 10, Material.RED_TERRACOTTA, maxY);
        setClamped(x, y + 11, z, Material.YELLOW_TERRACOTTA, maxY);
        if (half - Math.abs(u) == 1 || half - Math.abs(v) == 1) {
            setClamped(x, y + 12, z, Material.YELLOW_TERRACOTTA, maxY);
        }
        else {
            slabClamped(x, y + 12, z, Material.SMOOTH_SANDSTONE_SLAB, false, maxY);
        }
    }

    void furnish(@NotNull List<CityLayout.Plot> plots) {
        for (int x = startX - 3; x < startX + 19; x++) {
            for (int z = startZ - 3; z < startZ + 19; z++) {
                int u = x - cave.x;
                int v = z - cave.z;
                District d = cave.district(u, v);
                if (d == null) {
                    continue;
                }
                int maxY = cave.ceilY(tw, x, z) - 2;
                if (maxY <= y + 3) {
                    continue;
                }
                if (here(x, z)) {
                    gateTower(x, z, u, v, maxY);
                }
                byte cell = layout.cell(u, v);
                if (cell == CityLayout.EDGE) {
                    lamp(x, z, u, v, style(d), maxY);
                }
                else if (cell == CityLayout.AVENUE && isAvenueAccent(u, v, style(d))) {
                    avenueAccent(x, z, maxY);
                }
            }
        }
        for (CityLayout.Plot plot : plots) {
            if (plot.square()) {
                square(plot);
            }
        }
    }

    private void gateTower(int x, int z, int u, int v, int maxY) {
        int along = alongGate(u, v);
        for (int k = 0; k < shape.half.length; k++) {
            District d = style(shape.districts[k]);
            if (d.wall == 0) {
                continue;
            }
            int reach = d.avenue + (d == District.PALACE ? 4 : 3);
            int depth = shape.depth(k, u, v);
            if (along > reach || depth < -1 || depth > d.wall) {
                continue;
            }
            boolean eave = depth == -1 || depth == d.wall || along == reach;
            boolean tip = along == reach && (depth == -1 || depth == d.wall);
            boolean ridge = depth == d.wall / 2 && along < reach;
            boolean post = (along == d.avenue + 1) && depth >= 0 && depth < d.wall;
            switch (style(d)) {
                case OUTSKIRTS -> {
                }
                case SLUM -> roof(x, z, 5, Material.MUD_BRICK_SLAB, Material.MUD_BRICKS, eave, tip, ridge, maxY);
                case MIDDLE -> {
                    if (post) {
                        column(x, z, 5, 6, Material.STRIPPED_SPRUCE_LOG, maxY);
                    }
                    roof(x, z, 7, Material.DEEPSLATE_TILE_SLAB, Material.DEEPSLATE_TILES, eave, tip, ridge, maxY);
                }
                case RICH -> {
                    if (post) {
                        column(x, z, 6, 7, Material.STRIPPED_MANGROVE_LOG, maxY);
                    }
                    if (!eave) {
                        setClamped(x, y + 6, z, Material.STRIPPED_MANGROVE_WOOD, maxY);
                    }
                    else if (along == d.avenue - 1 && y + 8 <= maxY) {
                        hangingLantern(x, y + 7, z, maxY);
                    }
                    roof(x, z, 8, Material.DEEPSLATE_TILE_SLAB, Material.DEEPSLATE_TILES, eave, tip, ridge, maxY);
                }
                case PALACE -> {
                    if (!eave) {
                        setClamped(x, y + 7, z, Material.RED_TERRACOTTA, maxY);
                        setClamped(x, y + 8, z, Material.STRIPPED_MANGROVE_WOOD, maxY);
                    }
                    else if (along == d.avenue - 1 && y + 9 <= maxY) {
                        hangingLantern(x, y + 8, z, maxY);
                    }
                    roof(x, z, 9, Material.SMOOTH_SANDSTONE_SLAB, Material.YELLOW_TERRACOTTA, eave, tip, false, maxY);
                    if (!eave && (post || along % 3 == 0)) {
                        column(x, z, 10, 11, Material.STRIPPED_MANGROVE_LOG, maxY);
                    }
                    if (along < reach && depth >= 0 && depth < d.wall) {
                        setClamped(x, y + 12, z, Material.YELLOW_TERRACOTTA, maxY);
                        if (depth == 1) {
                            setClamped(x, y + 13, z, Material.YELLOW_TERRACOTTA, maxY);
                            slabClamped(x, y + 14, z, Material.SMOOTH_SANDSTONE_SLAB, false, maxY);
                        }
                    }
                    else {
                        slabClamped(x, y + 12, z, Material.SMOOTH_SANDSTONE_SLAB, false, maxY);
                        if (tip) {
                            setClamped(x, y + 13, z, Material.YELLOW_TERRACOTTA, maxY);
                        }
                    }
                }
            }
        }
    }

    private void roof(int x, int z, int height, Material tileSlab, Material tile,
                      boolean eave, boolean tip, boolean ridge, int maxY)
    {
        if (tip) {
            slabClamped(x, y + height, z, tileSlab, true, maxY);
            slabClamped(x, y + height + 1, z, tileSlab, false, maxY);
        }
        else if (eave) {
            slabClamped(x, y + height, z, tileSlab, false, maxY);
        }
        else {
            setClamped(x, y + height, z, tile, maxY);
            if (ridge) {
                slabClamped(x, y + height + 1, z, tileSlab, false, maxY);
            }
        }
    }

    private void hangingLantern(int x, int height, int z, int maxY) {
        if (height > maxY) {
            return;
        }
        Lantern lantern = (Lantern) Bukkit.createBlockData(lanternMaterial());
        lantern.setHanging(true);
        set(x, height, z, lantern);
    }

    private boolean isSide(int u, int v) {
        byte cell = layout.cell(u, v);
        return cell == CityLayout.PLOT || cell == CityLayout.WALL || cell == CityLayout.OPEN
               || cell == CityLayout.SQUARE;
    }

    private boolean blocked(int x, int z) {
        byte cell = layout.cell(x - cave.x, z - cave.z);
        return cell == CityLayout.PLOT || cell == CityLayout.WALL;
    }

    private void lamp(int x, int z, int u, int v, District d, int maxY) {
        if (isSide(u - 1, v) && isSide(u + 1, v) || isSide(u, v - 1) && isSide(u, v + 1)) {
            return;
        }
        boolean runsAlongV = isSide(u - 1, v) || isSide(u + 1, v);
        int along = runsAlongV ? v : u;
        if (d == District.OUTSKIRTS) {
            return;
        }
        int spacing = switch (style(d)) {
            case OUTSKIRTS -> 0;
            case SLUM -> 19;
            case MIDDLE -> 13;
            case RICH -> 10;
            case PALACE, INNER_PALACE -> 8;
        };
        if (Math.floorMod(along, spacing) != 0) {
            return;
        }
        int du = runsAlongV ? 0 : 1;
        int dv = runsAlongV ? 1 : 0;
        Material wood = variant == CaveCityVariant.BLUESHROOM ? Material.WARPED_FENCE
                : style(d) == District.SLUM ? Material.BAMBOO_FENCE
                : style(d) == District.MIDDLE ? Material.DARK_OAK_FENCE : Material.MANGROVE_FENCE;
        Material cap = style(d) == District.PALACE ? Material.SMOOTH_SANDSTONE_SLAB : Material.DEEPSLATE_TILE_SLAB;
        column(x, z, 1, 4, wood, maxY);
        slabClamped(x, y + 5, z, cap, false, maxY);
        if (!blocked(x + du, z + dv)) {
            arm(x, z, du, dv, 4, wood, maxY);
            slabClamped(x + du, y + 5, z + dv, cap, false, maxY);
            hangingLantern(x + du, y + 3, z + dv, maxY);
        }
    }

    private void arm(int x, int z, int du, int dv, int height, Material wood, int maxY) {
        if (y + height > maxY || blocked(x + du, z + dv)) {
            return;
        }
        BlockFace out = du > 0 ? BlockFace.EAST : du < 0 ? BlockFace.WEST : dv > 0 ? BlockFace.SOUTH : BlockFace.NORTH;
        MultipleFacing post = (MultipleFacing) Bukkit.createBlockData(wood);
        MultipleFacing rail = (MultipleFacing) Bukkit.createBlockData(wood);
        post.setFace(out, true);
        rail.setFace(out.getOppositeFace(), true);
        set(x, y + height, z, post);
        set(x + du, y + height, z + dv, rail);
    }

    private boolean isAvenueAccent(int u, int v, District d) {
        if (d != District.RICH && d != District.PALACE) {
            return false;
        }
        int row = d.avenue - 1;
        return Math.abs(u - shape.avenueU(v)) == row && Math.floorMod(v, 14) == 7
               || Math.abs(v - shape.avenueV(u)) == row && Math.floorMod(u, 14) == 7;
    }

    private void avenueAccent(int x, int z, int maxY) {
        if (y + 5 > maxY) {
            return;
        }
        switch (variant) {
            case LUSH -> {
                // Underground azalea planter
                set(x, y, z, Material.MOSS_BLOCK);
                column(x, z, 1, 3, Material.OAK_LOG, maxY);
                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) {
                        leaves(x + a, y + 4, z + b, (a + b) % 2 == 0 ? Material.FLOWERING_AZALEA_LEAVES : Material.AZALEA_LEAVES);
                    }
                }
                leaves(x, y + 5, z, Material.FLOWERING_AZALEA_LEAVES);
            }
            case BLUESHROOM -> {
                set(x, y, z, Material.WARPED_NYLIUM);
                column(x, z, 1, 3, Material.WARPED_STEM, maxY);
                set(x, y + 4, z, Material.SHROOMLIGHT);
                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) {
                        if (a != 0 || b != 0) {
                            setClamped(x + a, y + 4, z + b, Material.WARPED_WART_BLOCK, maxY);
                        }
                    }
                }
            }
            case CRYSTALLINE -> {
                set(x, y, z, Material.CALCITE);
                set(x, y + 1, z, Material.AMETHYST_BLOCK);
                set(x, y + 2, z, Material.AMETHYST_CLUSTER);
            }
            case DEEP_DARK -> {
                set(x, y, z, Material.POLISHED_DEEPSLATE);
                column(x, z, 1, 2, Material.DEEPSLATE_BRICK_WALL, maxY);
                set(x, y + 3, z, Material.SOUL_LANTERN);
            }
            case SULFUR -> {
                set(x, y, z, Material.POLISHED_GRANITE);
                column(x, z, 1, 2, Material.TUFF, maxY);
                set(x, y + 3, z, Material.LANTERN);
            }
            default -> {
                set(x, y, z, Material.POLISHED_DEEPSLATE);
                column(x, z, 1, 2, Material.STONE_BRICK_WALL, maxY);
                set(x, y + 3, z, lanternMaterial());
            }
        }
    }

    private void leaves(int x, int height, int z, Material type) {
        if (here(x, z) && data.getType(x, height, z) == Material.AIR) {
            Leaves leaves = (Leaves) Bukkit.createBlockData(type);
            leaves.setPersistent(true);
            data.setBlockData(x, height, z, leaves);
        }
    }

    private void square(CityLayout.Plot plot) {
        int minX = cave.x + plot.minU();
        int minZ = cave.z + plot.minV();
        int maxX = minX + plot.sizeU() - 1;
        int maxZ = minZ + plot.sizeV() - 1;
        int cx = (minX + maxX) / 2;
        int cz = (minZ + maxZ) / 2;
        int maxY = cave.ceilY(tw, cx, cz) - 2;
        if (maxY <= y + 4) {
            return;
        }
        switch (plot.district()) {
            case SLUM -> {
                well(cx, cz, Material.COBBLED_DEEPSLATE, Material.MOSSY_COBBLESTONE);
                set(cx + 2, y + 1, cz + 1, Material.BARREL);
            }
            case MIDDLE -> {
                for (int x = minX; x <= maxX; x++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        set(x, y, z, roll(x, z, 30, 4) == 0 ? Material.COBBLED_DEEPSLATE : Material.STONE_BRICKS);
                    }
                }
                well(cx, cz, Material.STONE_BRICKS, Material.DEEPSLATE_BRICKS);
                if (variant == CaveCityVariant.SULFUR) {
                    set(cx, y - 1, cz, V_26_2.WET_POTENT_SULFUR);
                }
            }
            case RICH -> basin(minX, minZ, maxX, maxZ);
            default -> {
            }
        }
    }

    private void well(int x, int z, Material rim, Material worn) {
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                set(x + a, y - 1, z + b, Material.DEEPSLATE);
                if (a != 0 || b != 0) {
                    set(x + a, y, z + b, rim);
                    set(x + a, y + 1, z + b, (a + b) % 2 == 0 ? rim : worn);
                }
            }
        }
        set(x, y, z, Material.WATER);
    }

    private void basin(int minX, int minZ, int maxX, int maxZ) {
        Material rimMat = variant == CaveCityVariant.CRYSTALLINE ? Material.CALCITE
                : variant == CaveCityVariant.SULFUR ? Material.POLISHED_GRANITE
                : Material.POLISHED_DEEPSLATE;
        Material bedMat = variant == CaveCityVariant.SULFUR ? V_26_2.SULFUR
                : variant == CaveCityVariant.LUSH ? Material.CLAY : Material.DEEPSLATE;
        for (int x = minX + 3; x <= maxX - 3; x++) {
            for (int z = minZ + 3; z <= maxZ - 3; z++) {
                boolean rim = x == minX + 3 || x == maxX - 3 || z == minZ + 3 || z == maxZ - 3;
                set(x, y - 1, z, bedMat);
                set(x, y, z, rim ? rimMat : Material.WATER);
                if (variant == CaveCityVariant.SULFUR && !rim && roll(x, z, 88, 6) == 0) {
                    set(x, y - 1, z, V_26_2.WET_POTENT_SULFUR);
                }
                else if (variant == CaveCityVariant.LUSH && !rim && roll(x, z, 89, 7) == 0) {
                    set(x, y + 1, z, Material.LILY_PAD);
                }
            }
        }
    }

    /**
     * Subterranean architectural features: dome support columns, hanging lantern
     * chains from the vaulted ceiling, and cavern-wall blending around the outskirts.
     */
    void caveFeatures() {
        domeColumns();
        hangingLanternChains();
        blendCavernRim();
    }

    // Grand vaulted support pillars on a regular lattice, placed only on wide avenues or open ground
    private void domeColumns() {
        int minGridX = Math.floorDiv(startX - 2 - cave.x, COLUMN_SPACING);
        int maxGridX = Math.floorDiv(startX + 17 - cave.x, COLUMN_SPACING);
        int minGridZ = Math.floorDiv(startZ - 2 - cave.z, COLUMN_SPACING);
        int maxGridZ = Math.floorDiv(startZ + 17 - cave.z, COLUMN_SPACING);

        for (int gx = minGridX; gx <= maxGridX; gx++) {
            for (int gz = minGridZ; gz <= maxGridZ; gz++) {
                if (gx == 0 && gz == 0) {
                    continue;
                }
                int u = gx * COLUMN_SPACING;
                int v = gz * COLUMN_SPACING;
                if (cave.district(u, v) == null) {
                    continue;
                }
                byte cell = layout.cell(u, v);
                if (cell != CityLayout.OPEN && cell != CityLayout.AVENUE) {
                    continue;
                }
                // Keep clear of plot footprints and walls
                if (!clearForColumn(u, v)) {
                    continue;
                }
                int cx = cave.x + u;
                int cz = cave.z + v;
                int ceilY = cave.ceilY(tw, cx, cz);
                if (ceilY - y < 14) {
                    continue;
                }
                buildDomeColumn(cx, cz, ceilY);
            }
        }
    }

    private boolean clearForColumn(int u, int v) {
        for (int du = -2; du <= 2; du++) {
            for (int dv = -2; dv <= 2; dv++) {
                byte c = layout.cell(u + du, v + dv);
                if (c == CityLayout.PLOT || c == CityLayout.WALL || c == CityLayout.SQUARE) {
                    return false;
                }
            }
        }
        return true;
    }

    private void buildDomeColumn(int cx, int cz, int ceilY) {
        Material shaft = switch (variant) {
            case DRIPSTONE -> Material.DRIPSTONE_BLOCK;
            case CRYSTALLINE -> Material.CALCITE;
            case SULFUR -> Material.TUFF;
            case DEEP_DARK -> Material.DEEPSLATE_BRICKS;
            default -> Material.DEEPSLATE_BRICKS;
        };
        Material trim = switch (variant) {
            case LUSH -> Material.MOSSY_STONE_BRICKS;
            case DRIPSTONE -> Material.CALCITE;
            case DEEP_DARK -> Material.POLISHED_DEEPSLATE;
            case BLUESHROOM -> Material.WARPED_HYPHAE;
            case CRYSTALLINE -> Material.AMETHYST_BLOCK;
            case SULFUR -> Material.POLISHED_GRANITE;
            case CLASSIC -> Material.POLISHED_DEEPSLATE;
        };
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                int px = cx + dx;
                int pz = cz + dz;
                int localCeil = cave.ceilY(tw, px, pz);
                if (localCeil <= y + 6) {
                    continue;
                }
                if (here(px, pz)) {
                    for (int h = y; h <= localCeil + 1; h++) {
                        boolean baseOrCap = h <= y + 2 || h >= localCeil - 2;
                        if (corner && !baseOrCap) {
                            continue;
                        }
                        data.setType(px, h, pz, baseOrCap ? trim : shaft);
                    }
                }
                // Warm accent lantern hung from a wall bracket on column cardinal sides
                if (!corner && (dx != 0 || dz != 0) && y + 6 < localCeil - 3) {
                    int lx = px + dx;
                    int lz = pz + dz;
                    if (here(lx, lz) && y + 6 < cave.ceilY(tw, lx, lz) - 2
                        && data.getType(lx, y + 5, lz) == Material.AIR
                        && data.getType(lx, y + 6, lz) == Material.AIR)
                    {
                        Wall bracket = (Wall) Bukkit.createBlockData(Material.DEEPSLATE_BRICK_WALL);
                        BlockFace back = dx > 0 ? BlockFace.WEST : dx < 0 ? BlockFace.EAST
                                : dz > 0 ? BlockFace.NORTH : BlockFace.SOUTH;
                        bracket.setHeight(back, Wall.Height.LOW);
                        bracket.setUp(true);
                        data.setBlockData(lx, y + 6, lz, bracket);

                        Lantern lantern = (Lantern) Bukkit.createBlockData(lanternMaterial());
                        lantern.setHanging(true);
                        data.setBlockData(lx, y + 5, lz, lantern);
                    }
                }
            }
        }
    }

    // Hanging iron chains with lanterns suspended from the vaulted dome over streets and squares
    private void hangingLanternChains() {
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                if (Math.floorMod(x, 11) != 5 || Math.floorMod(z, 11) != 5) {
                    continue;
                }
                int u = x - cave.x;
                int v = z - cave.z;
                if (cave.district(u, v) == null) {
                    continue;
                }
                byte cell = layout.cell(u, v);
                if (cell != CityLayout.AVENUE && cell != CityLayout.STREET && cell != CityLayout.SQUARE) {
                    continue;
                }
                int ceilY = cave.ceilY(tw, x, z);
                if (ceilY - y < 16) {
                    continue;
                }
                int chainLen = 4 + roll(x, z, 77, 6);
                int lanternY = ceilY - chainLen - 1;
                if (lanternY <= y + 10) {
                    continue;
                }
                // Ensure the whole drop is clear air
                boolean clear = true;
                for (int h = lanternY; h < ceilY; h++) {
                    if (data.getType(x, h, z) != Material.AIR) {
                        clear = false;
                        break;
                    }
                }
                if (!clear) {
                    continue;
                }
                for (int h = ceilY - 1; h > lanternY; h--) {
                    data.setType(x, h, z, V_1_21_6.IRON_CHAIN);
                }
                if (variant == CaveCityVariant.BLUESHROOM && roll(x, z, 78, 3) == 0) {
                    data.setType(x, lanternY, z, Material.SHROOMLIGHT);
                }
                else {
                    Lantern lantern = (Lantern) Bukkit.createBlockData(lanternMaterial());
                    lantern.setHanging(true);
                    data.setBlockData(x, lanternY, z, lantern);
                }
            }
        }
    }

    // Soften the transition between the outer city outskirts and the natural cavern wall
    private void blendCavernRim() {
        int last = shape.half.length - 1;
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int u = x - cave.x;
                int v = z - cave.z;
                int out = -shape.depth(last, u, v);
                if (out <= 0 || out > ChinaCaveCity.WALL_MARGIN) {
                    continue;
                }
                int ceilY = cave.ceilY(tw, x, z);
                int floor = cave.localFloorY(tw, x, z);
                if (ceilY <= floor + 1) {
                    continue;
                }
                int r = roll(x, z, 95, 100);
                // Scattered retaining stones and variant rubble near the city edge
                if (out <= 4 && r < 30) {
                    data.setType(x, floor, z, r < 15 ? Material.COBBLED_DEEPSLATE : Material.STONE_BRICKS);
                }
            }
        }
    }
}

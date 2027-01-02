package org.terraform.structure.japancity;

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

import java.util.List;

/**
 * Everything in a town that is not on a plot: the ground, streets, walls, the
 * castle's ramparts and moat, bridges, lanterns, trees, gates and squares
 */
final class CityStreets {
    // How high anything from the land around is cleared away
    private static final int CLEAR_HEIGHT = 24;

    private final TerraformWorld tw;
    private final PopulatorDataAbstract data;
    private final JapanCity.Site site;
    private final CityLayout layout;
    private final CityShape shape;
    private final int startX, startZ, y;

    CityStreets(TerraformWorld tw, PopulatorDataAbstract data, JapanCity.Site site, CityLayout layout,
                int startX, int startZ)
    {
        this.tw = tw;
        this.data = data;
        this.site = site;
        this.layout = layout;
        this.shape = site.shape;
        this.startX = startX;
        this.startZ = startZ;
        this.y = site.ground;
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
        return JapanCity.mix(tw.getSeed() + salt, x, z);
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
                for (int h = y + 1; h <= y + CLEAR_HEIGHT; h++) {
                    if (data.getType(x, h, z) != Material.AIR) {
                        data.setType(x, h, z, Material.AIR);
                    }
                }
                if (site.river && riverside(x, z, u, v)) {
                    continue;
                }
                data.setType(x, y - 1, z, Material.DIRT);
                byte cell = layout.cell(u, v);
                // The moat is walled and floored with stone, so it can't drain
                if (cell == CityLayout.MOAT || cell == CityLayout.MOAT_BRIDGE) {
                    moat(x, z, u, v, cell);
                    continue;
                }
                if (beside(u, v, CityLayout.MOAT) || beside(u, v, CityLayout.MOAT_BRIDGE)) {
                    for (int h = y - 4; h < y; h++) {
                        data.setType(x, h, z, stone(x, h, z));
                    }
                }
                switch (cell) {
                    case CityLayout.WALL -> wall(x, z, u, v);
                    case CityLayout.RAMPART -> rampart(x, z, u, v);
                    case CityLayout.STREET, CityLayout.EDGE, CityLayout.AVENUE -> paving(x, z, u, v, d);
                    case CityLayout.OPEN -> verge(x, z, d);
                    default -> data.setType(x, y, z, base(x, z, d));
                }
            }
        }
    }

    private Material stone(int x, int h, int z) {
        return pick(roll(x, z, 60 + h, 6), Material.STONE, Material.COBBLESTONE, Material.ANDESITE,
                Material.STONE, Material.MOSSY_COBBLESTONE, Material.STONE_BRICKS);
    }

    private void moat(int x, int z, int u, int v, byte cell) {
        data.setType(x, y - 3, z, Material.STONE);
        data.setType(x, y - 2, z, Material.WATER);
        data.setType(x, y - 1, z, Material.WATER);
        if (cell == CityLayout.MOAT_BRIDGE) {
            data.setType(x, y, z, Material.DARK_OAK_PLANKS);
            // Vermilion rails down the sides
            if (beside(u, v, CityLayout.MOAT)) {
                set(x, y + 1, z, Material.MANGROVE_FENCE);
                if (Math.floorMod(u + v, 5) == 0) {
                    set(x, y + 2, z, Material.LANTERN);
                }
            }
        }
        else {
            data.setType(x, y, z, Material.AIR);
        }
    }

    // Water is left as it is, but for bridges and water gates; the quays get a
    // stone face and a rail
    private boolean riverside(int x, int z, int u, int v) {
        byte cell = layout.cell(u, v);
        if (cell == CityLayout.WATER) {
            if (shape.wallAt(u, v) >= 0) {
                // A water gate: the wall carries on overhead and boats go under
                for (int h = 4; h <= 5; h++) {
                    set(x, y + h, z, Material.CALCITE);
                }
                slab(x, y + 6, z, Material.DEEPSLATE_TILE_SLAB, false);
            }
            return true;
        }
        if (cell == CityLayout.BRIDGE) {
            bridge(x, z, u, v);
            return true;
        }
        if (beside(u, v, CityLayout.WATER)) {
            for (int h = TerraformGenerator.seaLevel - 4; h <= y; h++) {
                data.setType(x, h, z, stone(x, h, z));
            }
            set(x, y + 1, z, Material.SPRUCE_FENCE);
            return true;
        }
        return false;
    }

    // A timber deck level with the streets, on single posts far apart, so that
    // the river and boats pass under it
    private void bridge(int x, int z, int u, int v) {
        data.setType(x, y, z, Material.SPRUCE_PLANKS);
        boolean alongV = run(u, v, 0, 1) >= run(u, v, 1, 0);
        int along = alongV ? v : u;
        boolean edge = alongV
                       ? layout.cell(u - 1, v) != CityLayout.BRIDGE || layout.cell(u + 1, v) != CityLayout.BRIDGE
                       : layout.cell(u, v - 1) != CityLayout.BRIDGE || layout.cell(u, v + 1) != CityLayout.BRIDGE;
        if (edge) {
            int post = Math.floorMod(along, 12);
            if (post == 0) {
                for (int h = TerraformGenerator.seaLevel - 10; h < y; h++) {
                    data.setType(x, h, z, Material.DARK_OAK_LOG);
                }
            }
            else if (post == 1 || post == 11) {
                slab(x, y - 1, z, Material.SPRUCE_SLAB, true);
            }
        }
        if (beside(u, v, CityLayout.WATER)) {
            set(x, y + 1, z, Material.DARK_OAK_FENCE);
            if (Math.floorMod(along, 12) == 0) {
                set(x, y + 2, z, Material.DARK_OAK_FENCE);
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

    private Material base(int x, int z, District d) {
        int r = roll(x, z, 1, 10);
        return switch (d) {
            case SLUM -> r < 4 ? Material.PACKED_MUD : r < 7 ? Material.COARSE_DIRT : r < 9 ? Material.MUD
                    : Material.ROOTED_DIRT;
            case COMMONER -> r < 5 ? Material.COARSE_DIRT : r < 8 ? Material.PACKED_MUD : Material.GRASS_BLOCK;
            case OUTSKIRTS -> r < 9 ? Material.GRASS_BLOCK : Material.COARSE_DIRT;
            case MERCHANT -> r < 7 ? Material.GRASS_BLOCK : Material.GRAVEL;
            case SAMURAI -> r < 8 ? Material.GRASS_BLOCK : Material.MOSS_BLOCK;
            case CASTLE -> r < 6 ? Material.GRASS_BLOCK : r < 8 ? Material.MOSS_BLOCK : Material.GRAVEL;
        };
    }

    private void verge(int x, int z, District d) {
        Material soil = base(x, z, d);
        data.setType(x, y, z, soil);
        if (d == District.SLUM) {
            int r = roll(x, z, 2, 100);
            if (r == 0) {
                data.setType(x, y + 1, z, Material.BARREL);
            }
            else if (r == 1) {
                data.setType(x, y + 1, z, Material.COMPOSTER);
            }
            return;
        }
        if (soil != Material.GRASS_BLOCK && soil != Material.MOSS_BLOCK) {
            return;
        }
        int r = roll(x, z, 2, 100);
        switch (d) {
            case SAMURAI, CASTLE -> {
                if (r >= 98) {
                    bamboo(x, z, 3 + roll(x, z, 8, 3));
                }
                else if (r < 12) {
                    data.setType(x, y + 1, z, r < 3 ? Material.AZALEA : Material.GRASS);
                }
            }
            default -> {
                if (r < 15) {
                    data.setType(x, y + 1, z, Material.GRASS);
                }
            }
        }
    }

    private void paving(int x, int z, int u, int v, District d) {
        boolean edge = layout.cell(u, v) == CityLayout.EDGE;
        boolean avenue = layout.cell(u, v) == CityLayout.AVENUE;
        int r = roll(x, z, 3, 100);
        Material m = switch (d) {
            case OUTSKIRTS -> r < 75 ? Material.DIRT_PATH : Material.COARSE_DIRT;
            case SLUM -> edge ? (r < 50 ? Material.COARSE_DIRT : Material.MOSSY_COBBLESTONE)
                    : r < 35 ? Material.PACKED_MUD : r < 65 ? Material.COARSE_DIRT
                    : r < 85 ? Material.MUD : Material.COBBLESTONE;
            case COMMONER -> r < 60 ? Material.DIRT_PATH : r < 85 ? Material.PACKED_MUD : Material.GRAVEL;
            case MERCHANT -> edge ? Material.COBBLESTONE : avenue && shape.avenueOffset(u, v) <= 1 ? Material.STONE
                    : r < 70 ? Material.GRAVEL : Material.COBBLESTONE;
            case SAMURAI, CASTLE -> edge ? Material.STONE_BRICKS
                    : avenue && shape.avenueOffset(u, v) <= 1 ? Material.POLISHED_ANDESITE
                    : r < 85 ? Material.GRAVEL : Material.ANDESITE;
        };
        data.setType(x, y, z, m);
    }

    private void column(int x, int z, int from, int to, Material type) {
        for (int h = y + from; h <= y + to; h++) {
            set(x, h, z, type);
        }
    }

    private void slab(int x, int height, int z, Material type, boolean top) {
        Slab slab = (Slab) Bukkit.createBlockData(type);
        slab.setType(top ? Slab.Type.TOP : Slab.Type.BOTTOM);
        set(x, height, z, slab);
    }

    // White plaster between dark posts on a stone footing, capped with tile
    private void wall(int x, int z, int u, int v) {
        int k = shape.wallAt(u, v);
        District d = shape.districts[k];
        int along = alongGate(u, v);
        data.setType(x, y, z, Material.STONE_BRICKS);
        if (along <= d.avenue) {
            data.setType(x, y, z, Material.POLISHED_ANDESITE);
            return;
        }
        if (along <= d.avenue + 2) {
            column(x, z, 1, 5, Material.DARK_OAK_LOG);
            slab(x, y + 6, z, Material.DEEPSLATE_TILE_SLAB, false);
            return;
        }
        set(x, y + 1, z, Material.COBBLESTONE);
        column(x, z, 2, 3, Math.floorMod(along, 6) == 0 ? Material.STRIPPED_DARK_OAK_LOG : Material.CALCITE);
        set(x, y + 4, z, Material.DEEPSLATE_TILES);
        slab(x, y + 5, z, Material.DEEPSLATE_TILE_SLAB, false);
    }

    // The castle's stone rampart, with a plastered parapet and corner turrets
    private void rampart(int x, int z, int u, int v) {
        int m = Math.max(Math.abs(u), Math.abs(v));
        int least = Math.min(Math.abs(u), Math.abs(v));
        int out = CityLayout.OUTER_MOAT - m;
        for (int h = y; h <= y + 4; h++) {
            data.setType(x, h, z, stone(x, h, z));
        }
        if (least > CityLayout.RAMPART_IN - 1) {
            // A turret in white, with two roofs
            column(x, z, 5, 8, Material.CALCITE);
            slab(x, y + 9, z, Material.DEEPSLATE_TILE_SLAB, false);
            boolean inner = out > 0 && least > CityLayout.RAMPART_IN;
            if (inner) {
                column(x, z, 9, 11, Material.CALCITE);
                set(x, y + 12, z, Material.DEEPSLATE_TILES);
                slab(x, y + 13, z, Material.DEEPSLATE_TILE_SLAB, false);
            }
            return;
        }
        if (out == 0 || m == CityLayout.RAMPART_IN + 1) {
            set(x, y + 5, z, Material.CALCITE);
            set(x, y + 6, z, Material.CALCITE);
            slab(x, y + 7, z, Material.DEEPSLATE_TILE_SLAB, false);
        }
    }

    // How far along a wall this column is from the gate in it
    private int alongGate(int u, int v) {
        return Math.abs(v) >= Math.abs(u) ? Math.abs(u - shape.avenueU(v)) : Math.abs(v - shape.avenueV(u));
    }

    // A roofed gate over each place where an avenue goes through a wall or the rampart
    private void gateTower(int x, int z, int u, int v) {
        int along = alongGate(u, v);
        int m = Math.max(Math.abs(u), Math.abs(v));
        int least = Math.min(Math.abs(u), Math.abs(v));
        District castle = District.CASTLE;
        if (shape.districts[0] == castle && least <= castle.avenue + 2 && m > CityLayout.RAMPART_IN - 1
            && m <= CityLayout.OUTER_MOAT + 1)
        {
            boolean eave = m == CityLayout.RAMPART_IN || m == CityLayout.OUTER_MOAT + 1
                           || least == castle.avenue + 2;
            if (least == castle.avenue + 1 && !eave) {
                column(x, z, 1, 7, Material.DARK_OAK_LOG);
            }
            if (!eave) {
                set(x, y + 6, z, Material.DARK_OAK_PLANKS);
                set(x, y + 7, z, Material.CALCITE);
            }
            roof(x, z, 8, Material.DEEPSLATE_TILE_SLAB, Material.DEEPSLATE_TILES, eave, false,
                    m == CityLayout.RAMPART_IN + 3);
            return;
        }
        for (int k = 0; k < shape.half.length; k++) {
            District d = shape.districts[k];
            if (d.wall == 0) {
                continue;
            }
            int reach = d.avenue + 3;
            int depth = shape.depth(k, u, v);
            if (along > reach || depth < -1 || depth > d.wall) {
                continue;
            }
            boolean eave = depth == -1 || depth == d.wall || along == reach;
            if (!eave) {
                set(x, y + 5, z, Material.DARK_OAK_PLANKS);
            }
            roof(x, z, 6, Material.DEEPSLATE_TILE_SLAB, Material.DEEPSLATE_TILES, eave, false,
                    depth == d.wall / 2 && along < reach);
        }
    }

    // One layer of tiled roof: thin at the eaves, turned up at the corners
    private void roof(int x, int z, int height, Material tileSlab, Material tile,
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
                torii(x, z, u, v, d);
                byte cell = layout.cell(u, v);
                if (cell == CityLayout.OPEN && isGardenTree(u, v, d)) {
                    tree(x, z, u, v);
                }
                else if (cell == CityLayout.EDGE) {
                    lamp(x, z, u, v, d);
                }
            }
        }
        for (CityLayout.Plot plot : plots) {
            if (plot.square()) {
                square(plot);
            }
        }
    }

    // Vermilion gates standing over the roads through the farmland
    private void torii(int x, int z, int u, int v, District d) {
        if (d != District.OUTSKIRTS || layout.cell(u, v) == CityLayout.WATER
            || layout.cell(u, v) == CityLayout.BRIDGE)
        {
            return;
        }
        boolean northSouth = Math.abs(v) > Math.abs(u);
        int along = northSouth ? v : u;
        int across = northSouth ? u - shape.avenueU(v) : v - shape.avenueV(u);
        if (Math.floorMod(along, 40) != 20 || Math.abs(across) > 3) {
            return;
        }
        if (Math.abs(across) == 2) {
            column(x, z, 1, 5, Material.STRIPPED_MANGROVE_LOG);
        }
        if (Math.abs(across) <= 2) {
            set(x, y + 4, z, Material.MANGROVE_PLANKS);
        }
        set(x, y + 6, z, Material.MANGROVE_PLANKS);
        slab(x, y + 7, z, Material.DARK_OAK_SLAB, false);
    }

    // One tree somewhere in each square of a rough grid, where there is open ground all round it
    private boolean isGardenTree(int u, int v, District d) {
        if (d == District.SLUM) {
            return false;
        }
        int size = d == District.SAMURAI || d == District.CASTLE ? 9 : 14;
        int a = Math.floorDiv(u, size);
        int b = Math.floorDiv(v, size);
        long h = JapanCity.mix(tw.getSeed() + 60, site.x + a, site.z + b);
        if (u != a * size + (int) Math.floorMod(h, (long) size)
            || v != b * size + (int) Math.floorMod(h >>> 16, (long) size)
            || Math.floorMod(h >>> 32, 2L) != 0)
        {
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

    // Cherries, with the odd pine
    private void tree(int x, int z, int u, int v) {
        boolean pine = roll(site.x + u, site.z + v, 61, 3) == 0;
        set(x, y, z, Material.ROOTED_DIRT);
        column(x, z, 1, 4, pine ? Material.SPRUCE_LOG : Material.CHERRY_LOG);
        Material foliage = pine ? Material.SPRUCE_LEAVES : Material.CHERRY_LEAVES;
        for (int h = pine ? 3 : 4; h <= 6; h++) {
            int r = h == 6 ? 1 : 2;
            for (int a = -r; a <= r; a++) {
                for (int b = -r; b <= r; b++) {
                    if (Math.abs(a) + Math.abs(b) <= r + (pine ? 0 : 1)) {
                        leaves(x + a, y + h, z + b, foliage);
                    }
                }
            }
        }
    }

    private boolean isSide(int u, int v) {
        byte cell = layout.cell(u, v);
        return cell == CityLayout.PLOT || cell == CityLayout.WALL || cell == CityLayout.OPEN
               || cell == CityLayout.SQUARE || cell == CityLayout.RAMPART || cell == CityLayout.MOAT;
    }

    // Stone lanterns by the great houses, paper lanterns on posts among the shops
    private void lamp(int x, int z, int u, int v, District d) {
        if (d == District.OUTSKIRTS
            || isSide(u - 1, v) && isSide(u + 1, v) || isSide(u, v - 1) && isSide(u, v + 1))
        {
            return;
        }
        boolean runsAlongV = isSide(u - 1, v) || isSide(u + 1, v);
        int spacing = d == District.SLUM ? 31 : d == District.COMMONER ? 23 : 13;
        if (Math.floorMod(runsAlongV ? v : u, spacing) != 0) {
            return;
        }
        int du = runsAlongV ? 0 : 1;
        int dv = runsAlongV ? 1 : 0;
        switch (d) {
            case SAMURAI, CASTLE -> {
                set(x, y + 1, z, Material.COBBLESTONE_WALL);
                set(x, y + 2, z, Material.LANTERN);
                slab(x, y + 3, z, Material.STONE_SLAB, false);
            }
            case MERCHANT -> lampPost(x, z, du, dv, Material.DARK_OAK_FENCE, Material.DARK_OAK_SLAB);
            default -> {
                column(x, z, 1, 2, Material.SPRUCE_FENCE);
                set(x, y + 3, z, Material.LANTERN);
            }
        }
    }

    private boolean blocked(int x, int z) {
        byte cell = layout.cell(x - site.x, z - site.z);
        return cell == CityLayout.PLOT || cell == CityLayout.WALL || cell == CityLayout.RAMPART;
    }

    private void lampPost(int x, int z, int du, int dv, Material wood, Material cap) {
        column(x, z, 1, 4, wood);
        slab(x, y + 5, z, cap, false);
        if (!blocked(x + du, z + dv)) {
            arm(x, z, du, dv, 4, wood);
            slab(x + du, y + 5, z + dv, cap, false);
            hangingLantern(x + du, y + 3, z + dv);
        }
    }

    // A rail out from a post, joined on to it
    private void arm(int x, int z, int du, int dv, int height, Material wood) {
        if (blocked(x + du, z + dv)) {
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

    private void leaves(int x, int height, int z, Material type) {
        if (here(x, z) && data.getType(x, height, z) == Material.AIR) {
            Leaves leaves = (Leaves) Bukkit.createBlockData(type);
            leaves.setPersistent(true);
            data.setBlockData(x, height, z, leaves);
        }
    }

    private void bamboo(int x, int z, int height) {
        for (int h = 1; h <= height; h++) {
            Bamboo cane = (Bamboo) Bukkit.createBlockData(Material.BAMBOO);
            cane.setAge(1);
            cane.setLeaves(h == height ? Bamboo.Leaves.LARGE : h == height - 1 ? Bamboo.Leaves.SMALL
                    : Bamboo.Leaves.NONE);
            set(x, y + h, z, cane);
        }
    }

    // Gardens among the residences, a market well among the shops
    private void square(CityLayout.Plot plot) {
        int minX = site.x + plot.minU();
        int minZ = site.z + plot.minV();
        int maxX = minX + plot.sizeU() - 1;
        int maxZ = minZ + plot.sizeV() - 1;
        if (plot.district() == District.SAMURAI) {
            pond(minX, minZ, maxX, maxZ);
        }
        else {
            well((minX + maxX) / 2, (minZ + maxZ) / 2, Material.STONE_BRICKS, Material.MOSSY_STONE_BRICKS);
        }
    }

    // A weeping willow for the water's edge
    private void willow(int x, int z) {
        set(x, y, z, Material.ROOTED_DIRT);
        column(x, z, 1, 4, Material.OAK_LOG);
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

    private void well(int x, int z, Material rim, Material worn) {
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

    // A garden pond crossed by a zigzag bridge, with willows and bamboo around it
    private void pond(int minX, int minZ, int maxX, int maxZ) {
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
                    slab(x, y + 1, z, Material.SPRUCE_SLAB, false);
                }
                else if (!rim && roll(x, z, 31, 7) == 0) {
                    set(x, y + 1, z, Material.LILY_PAD);
                }
            }
        }
        willow(minX + 2, minZ + 2);
        willow(maxX - 2, maxZ - 2);
        for (int a = 0; a < 3; a++) {
            bamboo(maxX - a, minZ + a % 2, 4 + a);
            bamboo(minX + a, maxZ - a % 2, 4 + a);
        }
    }
}

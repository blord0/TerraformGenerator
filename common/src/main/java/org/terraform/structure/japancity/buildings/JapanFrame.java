package org.terraform.structure.japancity.buildings;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.type.Bamboo;
import org.bukkit.block.data.type.Lantern;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Stairs;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.coregen.TerraLootTable;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.blockdata.ChestBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates local to one plot. r runs across the plot, h up from the surface
 * block and d back from the street. Directions are local too: SOUTH is the
 * street, NORTH the back, EAST towards higher r and WEST towards lower r.
 * Anything outside the plot is silently dropped.
 */
final class JapanFrame {
    static final BlockFace FRONT = BlockFace.SOUTH;
    static final BlockFace BACK = BlockFace.NORTH;
    static final BlockFace RIGHT = BlockFace.EAST;
    static final BlockFace LEFT = BlockFace.WEST;

    record Tiles(Material block, Material stairs, Material slab, Material ridge) {
        Tiles(Material block, Material stairs, Material slab) {
            this(block, stairs, slab, block);
        }
    }

    record WallPalette(Material plaster, Material timber, Material base, Material floor,
                       Material shoji, Material lattice, Material shutter, Material door) {
    }

    // Authentic roof material sets: kawara tiles, blackstone, patinated bronze, bark, cedar, thatch
    static final Tiles DARK = new Tiles(Material.DEEPSLATE_TILES,
            Material.DEEPSLATE_TILE_STAIRS,
            Material.DEEPSLATE_TILE_SLAB,
            Material.POLISHED_DEEPSLATE);
    static final Tiles GREY = new Tiles(Material.POLISHED_DEEPSLATE,
            Material.POLISHED_DEEPSLATE_STAIRS,
            Material.POLISHED_DEEPSLATE_SLAB,
            Material.DEEPSLATE_TILES);
    static final Tiles BLACK = new Tiles(Material.POLISHED_BLACKSTONE_BRICKS,
            Material.POLISHED_BLACKSTONE_BRICK_STAIRS,
            Material.POLISHED_BLACKSTONE_BRICK_SLAB,
            Material.POLISHED_BLACKSTONE);
    static final Tiles VERDIGRIS = new Tiles(Material.OXIDIZED_CUT_COPPER,
            Material.OXIDIZED_CUT_COPPER_STAIRS,
            Material.OXIDIZED_CUT_COPPER_SLAB,
            Material.DEEPSLATE_TILES);
    static final Tiles WEATHERED = new Tiles(Material.WEATHERED_CUT_COPPER,
            Material.WEATHERED_CUT_COPPER_STAIRS,
            Material.WEATHERED_CUT_COPPER_SLAB,
            Material.POLISHED_DEEPSLATE);
    static final Tiles BARK = new Tiles(Material.DARK_OAK_PLANKS,
            Material.DARK_OAK_STAIRS,
            Material.DARK_OAK_SLAB,
            Material.SPRUCE_PLANKS);
    static final Tiles CEDAR = new Tiles(Material.SPRUCE_PLANKS,
            Material.SPRUCE_STAIRS,
            Material.SPRUCE_SLAB,
            Material.DARK_OAK_PLANKS);
    static final Tiles THATCH = new Tiles(Material.MUD_BRICKS,
            Material.MUD_BRICK_STAIRS,
            Material.MUD_BRICK_SLAB,
            Material.DARK_OAK_PLANKS);
    static final Tiles SLUM_SLATE = new Tiles(Material.COBBLED_DEEPSLATE,
            Material.COBBLED_DEEPSLATE_STAIRS,
            Material.COBBLED_DEEPSLATE_SLAB,
            Material.COBBLESTONE);

    static final Material PLASTER = Material.CALCITE;
    static final Material TIMBER = Material.STRIPPED_DARK_OAK_LOG;
    static final Material PLANKS = Material.DARK_OAK_PLANKS;
    static final Material FLOOR = Material.SPRUCE_PLANKS;
    static final Material SHOJI = Material.WHITE_STAINED_GLASS_PANE;
    static final Material LATTICE = Material.DARK_OAK_FENCE;

    // Wall palettes for variety across districts and individual buildings
    static final WallPalette CLASSIC_WHITE = new WallPalette(
            Material.CALCITE, Material.STRIPPED_DARK_OAK_LOG, Material.DARK_OAK_PLANKS,
            Material.SPRUCE_PLANKS, Material.WHITE_STAINED_GLASS_PANE, Material.DARK_OAK_FENCE,
            Material.DARK_OAK_TRAPDOOR, Material.SPRUCE_DOOR);
    static final WallPalette WARM_PLASTER = new WallPalette(
            Material.WHITE_TERRACOTTA, Material.STRIPPED_SPRUCE_LOG, Material.SPRUCE_PLANKS,
            Material.OAK_PLANKS, Material.WHITE_STAINED_GLASS_PANE, Material.SPRUCE_FENCE,
            Material.SPRUCE_TRAPDOOR, Material.SPRUCE_DOOR);
    static final WallPalette DARK_CEDAR = new WallPalette(
            Material.SPRUCE_PLANKS, Material.STRIPPED_DARK_OAK_LOG, Material.POLISHED_ANDESITE,
            Material.SPRUCE_PLANKS, Material.WHITE_STAINED_GLASS_PANE, Material.DARK_OAK_FENCE,
            Material.DARK_OAK_TRAPDOOR, Material.DARK_OAK_DOOR);
    static final WallPalette BAMBOO_CREAM = new WallPalette(
            Material.CALCITE, Material.STRIPPED_SPRUCE_LOG, Material.BAMBOO_PLANKS,
            Material.BIRCH_PLANKS, Material.WHITE_STAINED_GLASS_PANE, Material.BAMBOO_FENCE,
            Material.BAMBOO_TRAPDOOR, Material.BAMBOO_DOOR);
    static final WallPalette EARTH_PLASTER = new WallPalette(
            Material.LIGHT_GRAY_TERRACOTTA, Material.STRIPPED_DARK_OAK_LOG, Material.COBBLESTONE,
            Material.SPRUCE_PLANKS, Material.LIGHT_GRAY_STAINED_GLASS_PANE, Material.SPRUCE_FENCE,
            Material.SPRUCE_TRAPDOOR, Material.DARK_OAK_DOOR);
    static final WallPalette RUSTIC_MUD = new WallPalette(
            Material.PACKED_MUD, Material.SPRUCE_LOG, Material.COBBLESTONE,
            Material.SPRUCE_PLANKS, Material.WHITE_STAINED_GLASS_PANE, Material.SPRUCE_FENCE,
            Material.SPRUCE_TRAPDOOR, Material.SPRUCE_DOOR);

    // Solid dyed banners for shopfront noren curtains (no patterns or text)
    static final Material[] NOREN_BANNERS = {
            Material.BLUE_WALL_BANNER,
            Material.RED_WALL_BANNER,
            Material.CYAN_WALL_BANNER,
            Material.WHITE_WALL_BANNER,
            Material.BROWN_WALL_BANNER
    };

    static final Material[] POTTED_PLANTS = {
            Material.POTTED_CHERRY_SAPLING,
            Material.POTTED_BAMBOO,
            Material.POTTED_AZALEA_BUSH,
            Material.POTTED_FERN
    };

    // Size across and front to back
    final int width;
    final int depth;

    private final PopulatorDataAbstract data;
    private final int originX;
    private final int originY;
    private final int originZ;
    private final BlockFace front;
    private final BlockFace right;
    // Fences and panes, joined up once everything is standing
    private final List<int[]> joints = new ArrayList<>();

    JapanFrame(@NotNull PopulatorDataAbstract data,
               int minX,
               int minZ,
               int sizeX,
               int sizeZ,
               int groundY,
               @NotNull BlockFace front)
    {
        this.data = data;
        this.originY = groundY;
        this.front = front;
        int maxX = minX + sizeX - 1;
        int maxZ = minZ + sizeZ - 1;
        switch (front) {
            case NORTH -> {
                right = BlockFace.WEST;
                originX = maxX;
                originZ = minZ;
            }
            case EAST -> {
                right = BlockFace.NORTH;
                originX = maxX;
                originZ = maxZ;
            }
            case WEST -> {
                right = BlockFace.SOUTH;
                originX = minX;
                originZ = minZ;
            }
            default -> {
                right = BlockFace.EAST;
                originX = minX;
                originZ = maxZ;
            }
        }
        boolean acrossX = right.getModX() != 0;
        this.width = acrossX ? sizeX : sizeZ;
        this.depth = acrossX ? sizeZ : sizeX;
    }

    private boolean inside(int r, int d) {
        return r >= 0 && r < width && d >= 0 && d < depth;
    }

    private BlockFace world(BlockFace local) {
        return switch (local) {
            case SOUTH -> front;
            case NORTH -> front.getOppositeFace();
            case EAST -> right;
            case WEST -> right.getOppositeFace();
            default -> local;
        };
    }

    private SimpleBlock at(int r, int h, int d) {
        return new SimpleBlock(data,
                originX + right.getModX() * r - front.getModX() * d,
                originY + h,
                originZ + right.getModZ() * r - front.getModZ() * d);
    }

    private void put(int r, int h, int d, BlockData blockData) {
        if (inside(r, d)) {
            at(r, h, d).setBlockData(blockData);
        }
    }

    void set(int r, int h, int d, Material type) {
        if (inside(r, d)) {
            at(r, h, d).setType(type);
        }
    }

    void fill(int r0, int r1, int h0, int h1, int d0, int d1, Material type) {
        for (int r = r0; r <= r1; r++) {
            for (int h = h0; h <= h1; h++) {
                for (int d = d0; d <= d1; d++) {
                    set(r, h, d, type);
                }
            }
        }
    }

    // Levels the whole plot and empties the space above it
    void ground(Material surface, int clearance) {
        fill(0, width - 1, 0, 0, 0, depth - 1, surface);
        fill(0, width - 1, 1, clearance, 0, depth - 1, Material.AIR);
    }

    // A block that points some way, such as a barrel or a ladder
    void facing(int r, int h, int d, Material type, BlockFace local) {
        BlockData blockData = Bukkit.createBlockData(type);
        if (blockData instanceof Directional directional && directional.getFaces().contains(world(local))) {
            directional.setFacing(world(local));
        }
        put(r, h, d, blockData);
    }

    void data(int r, int h, int d, String blockData) {
        put(r, h, d, Bukkit.createBlockData(blockData));
    }

    // uphill is the side of the stair that is a full block high
    void stair(int r, int h, int d, Material type, BlockFace uphill) {
        Stairs stairs = (Stairs) Bukkit.createBlockData(type);
        stairs.setFacing(world(uphill));
        put(r, h, d, stairs);
    }

    // Upside-down stair for carved eave brackets, sills, and curved soffits
    void topStair(int r, int h, int d, Material type, BlockFace uphill) {
        Stairs stairs = (Stairs) Bukkit.createBlockData(type);
        stairs.setFacing(world(uphill));
        stairs.setHalf(Bisected.Half.TOP);
        put(r, h, d, stairs);
    }

    void slab(int r, int h, int d, Material type, boolean top) {
        Slab slab = (Slab) Bukkit.createBlockData(type);
        slab.setType(top ? Slab.Type.TOP : Slab.Type.BOTTOM);
        put(r, h, d, slab);
    }

    void trapdoor(int r, int h, int d, Material type, BlockFace local, boolean open, boolean top) {
        TrapDoor td = (TrapDoor) Bukkit.createBlockData(type);
        td.setFacing(world(local));
        td.setOpen(open);
        td.setHalf(top ? Bisected.Half.TOP : Bisected.Half.BOTTOM);
        put(r, h, d, td);
    }

    // Solid dyed noren banner hanging on a wall or beam
    void noren(int r, int h, int d, Material wallBanner, BlockFace local) {
        facing(r, h, d, wallBanner, local);
    }

    // A fence or pane that should join its neighbours
    void joined(int r, int h, int d, Material type) {
        if (inside(r, d)) {
            set(r, h, d, type);
            joints.add(new int[] {r, h, d});
        }
    }

    void lantern(int r, int h, int d, boolean hanging) {
        Lantern lantern = (Lantern) Bukkit.createBlockData(Material.LANTERN);
        lantern.setHanging(hanging);
        put(r, h, d, lantern);
    }

    // Bracket arm with a hanging lantern suspended below it
    void lanternBracket(int r, int h, int d, Material bracketWood) {
        set(r, h, d, bracketWood);
        lantern(r, h - 1, d, true);
    }

    void door(int r, int h, int d, Material type, BlockFace local) {
        if (inside(r, d)) {
            SimpleBlock b = at(r, h, d);
            BlockUtils.placeDoor(data, type, b.getX(), b.getY(), b.getZ(), world(local));
        }
    }

    // The head goes at the given block and the foot one step towards the front
    void bed(int r, int h, int d) {
        if (inside(r, d) && inside(r, d - 1)) {
            BlockUtils.placeBed(at(r, h, d), Material.WHITE_BED, world(FRONT));
        }
    }

    void chest(int r, int h, int d, BlockFace local, TerraLootTable table) {
        if (inside(r, d)) {
            new ChestBuilder(Material.CHEST).setFacing(world(local)).setLootTable(table).apply(at(r, h, d));
        }
    }

    void villager(int r, int h, int d) {
        if (inside(r, d)) {
            SimpleBlock b = at(r, h, d);
            data.addEntity(b.getX(), b.getY(), b.getZ(), EntityType.VILLAGER);
        }
    }

    /**
     * Timber frame with plaster between the posts. h0 is the first wall block
     * and h1 the beam on top. Shoji windows are set between the posts.
     */
    void walls(int r0, int r1, int d0, int d1, int h0, int h1) {
        walls(r0, r1, d0, d1, h0, h1, CLASSIC_WHITE, false);
    }

    /**
     * Palette-driven timber-framed walls with optional stone footing,
     * intermediate horizontal rail, shoji bays, and corner post accents.
     */
    void walls(int r0, int r1, int d0, int d1, int h0, int h1, WallPalette p, boolean stoneBase) {
        int span = h1 - h0;
        for (int r = r0; r <= r1; r++) {
            for (int d = d0; d <= d1; d++) {
                boolean rEdge = r == r0 || r == r1;
                boolean dEdge = d == d0 || d == d1;
                if (!rEdge && !dEdge) {
                    continue;
                }
                int along = dEdge ? r - r0 : d - d0;
                boolean corner = rEdge && dEdge;
                boolean post = corner || along % 4 == 0;
                for (int h = h0; h <= h1; h++) {
                    if (post || h == h1) {
                        set(r, h, d, p.timber());
                    }
                    else if (h == h0) {
                        set(r, h, d, stoneBase ? Material.STONE_BRICKS : p.base());
                    }
                    else if (span >= 3 && along % 4 == 2 && h < h0 + 3) {
                        joined(r, h, d, p.shoji());
                    }
                    else if (span >= 4 && h == h0 + 3 && along % 4 == 2) {
                        // Transom bar above the shoji window
                        set(r, h, d, p.timber());
                    }
                    else {
                        set(r, h, d, p.plaster());
                    }
                }
            }
        }
    }

    /**
     * Sloped pent roof (hisashi) projecting in front of a facade, with timber
     * rafters/brackets underneath.
     */
    void pentRoof(int r0, int r1, int dFront, int y, Tiles tiles, Material bracketWood) {
        for (int r = r0; r <= r1; r++) {
            boolean end = r == r0 || r == r1;
            stair(r, y, dFront, tiles.stairs(), BACK);
            if (end) {
                slab(r, y, dFront - 1, tiles.slab(), true);
            }
            else {
                slab(r, y - 1, dFront - 1, tiles.slab(), true);
            }
            if ((r - r0) % 3 == 0) {
                trapdoor(r, y - 1, dFront, bracketWood, FRONT, false, true);
            }
        }
    }

    /**
     * A hipped roof whose corners sweep upwards, overhang included in the bounds.
     *
     * @param y height of the eaves
     * @param rings how many courses to lay from the eaves inwards, for the
     *              skirt roofs between storeys. Pass a large number for all.
     */
    void hipRoof(int r0, int r1, int d0, int d1, int y, Tiles tiles, int rings) {
        int last = Math.min(r1 - r0, d1 - d0) / 2;
        for (int r = r0; r <= r1; r++) {
            for (int d = d0; d <= d1; d++) {
                int across = Math.min(r - r0, r1 - r);
                int back = Math.min(d - d0, d1 - d);
                int ring = Math.min(across, back);
                if (ring > rings) {
                    continue;
                }
                if (ring == 0) {
                    int corner = Math.max(across, back);
                    if (corner == 0) {
                        // Swept-up corner tip
                        set(r, y, d, tiles.block());
                        slab(r, y + 1, d, tiles.slab(), false);
                    }
                    else {
                        slab(r, y, d, tiles.slab(), corner == 1);
                    }
                    continue;
                }
                int h = y + ring - 1;
                if (ring == last) {
                    set(r, h, d, tiles.ridge());
                    // Upturned ridge end finials
                    boolean ridgeEnd = (across == last && back == last);
                    if (ridgeEnd) {
                        set(r, h + 1, d, tiles.block());
                        slab(r, h + 2, d, tiles.slab(), false);
                    }
                    else {
                        slab(r, h + 1, d, tiles.slab(), false);
                    }
                }
                else if (across == back) {
                    set(r, h, d, tiles.block());
                    slab(r, h + 1, d, tiles.slab(), false);
                }
                else if (across < back) {
                    stair(r, h, d, tiles.stairs(), r - r0 < r1 - r ? RIGHT : LEFT);
                }
                else {
                    stair(r, h, d, tiles.stairs(), d - d0 < d1 - d ? BACK : FRONT);
                }
            }
        }
    }

    /**
     * Iconic Japanese irimoya (hip-and-gable) roof: sweeping hipped lower eaves
     * all round with upturned corners, transitioning into a timber-framed
     * plastered gable upper roof and a raised ornamented ridge.
     */
    void irimoyaRoof(int r0, int r1, int d0, int d1, int y, Tiles tiles, WallPalette p) {
        int spanR = r1 - r0;
        int spanD = d1 - d0;
        if (spanR < 6 || spanD < 5) {
            hipRoof(r0, r1, d0, d1, y, tiles, 99);
            return;
        }
        // Lower hipped skirt (eave + 1 sloped course all round)
        hipRoof(r0, r1, d0, d1, y, tiles, 1);

        // Upper gabled section inset 2 blocks from the sides so the hips flare out
        int gr0 = r0 + 2;
        int gr1 = r1 - 2;
        int gd0 = d0 + 1;
        int gd1 = d1 - 1;
        int gSpan = gd1 - gd0;
        int gBase = y + 1;

        for (int r = gr0; r <= gr1; r++) {
            boolean verge = r == gr0 || r == gr1;
            boolean gableWall = r == gr0 + 1 || r == gr1 - 1;
            for (int d = gd0; d <= gd1; d++) {
                int rise = Math.min(d - gd0, gd1 - d);
                if (rise == 0) {
                    if (verge) {
                        set(r, gBase, d, tiles.block());
                        slab(r, gBase + 1, d, tiles.slab(), false);
                    }
                    continue;
                }
                int top = gBase + rise - 1;
                if (gableWall) {
                    int midD = (gd0 + gd1) / 2;
                    for (int h = gBase; h <= top - 1; h++) {
                        boolean frame = (d == midD) || (h == gBase);
                        set(r, h, d, frame ? p.timber() : p.plaster());
                    }
                }
                boolean ridge = rise == gSpan / 2;
                if (ridge && gSpan % 2 == 0) {
                    set(r, top, d, tiles.ridge());
                }
                else if (verge) {
                    set(r, top, d, tiles.block());
                }
                else {
                    stair(r, top, d, tiles.stairs(), d - gd0 < gd1 - d ? BACK : FRONT);
                }
                if (ridge) {
                    if (verge) {
                        // Upturned onigawara ridge ends
                        set(r, top + 1, d, tiles.ridge());
                        slab(r, top + 2, d, tiles.slab(), false);
                    }
                    else {
                        slab(r, top + 1, d, tiles.slab(), false);
                    }
                }
            }
        }
    }

    /**
     * A gabled roof (kirizuma) with its ridge across the plot, timber-framed
     * plaster gables, overhanging eaves, and upturned ridge finials.
     */
    void gableRoof(int r0, int r1, int d0, int d1, int y, Tiles tiles) {
        gableRoof(r0, r1, d0, d1, y, tiles, CLASSIC_WHITE);
    }

    void gableRoof(int r0, int r1, int d0, int d1, int y, Tiles tiles, WallPalette p) {
        int span = d1 - d0;
        int midD = (d0 + d1) / 2;
        for (int r = r0; r <= r1; r++) {
            boolean end = r == r0 || r == r1;
            boolean gable = r == r0 + 1 || r == r1 - 1;
            for (int d = d0; d <= d1; d++) {
                int rise = Math.min(d - d0, d1 - d);
                if (rise == 0) {
                    if (end) {
                        set(r, y, d, tiles.block());
                        slab(r, y + 1, d, tiles.slab(), false);
                    }
                    else {
                        slab(r, y, d, tiles.slab(), false);
                    }
                    continue;
                }
                if (gable) {
                    for (int h = y; h <= y + rise - 2; h++) {
                        boolean timberFrame = (d == midD) || (h == y);
                        set(r, h, d, timberFrame ? p.timber() : p.plaster());
                    }
                }
                int top = y + rise - 1;
                boolean ridge = rise == span / 2;
                if (ridge && span % 2 == 0) {
                    set(r, top, d, tiles.ridge());
                }
                else if (end) {
                    set(r, top, d, tiles.block());
                }
                else {
                    stair(r, top, d, tiles.stairs(), d - d0 < d1 - d ? BACK : FRONT);
                }
                if (ridge) {
                    if (end) {
                        set(r, top + 1, d, tiles.ridge());
                        slab(r, top + 2, d, tiles.slab(), false);
                    }
                    else {
                        slab(r, top + 1, d, tiles.slab(), false);
                    }
                }
            }
        }
    }

    /**
     * Small triangular front dormer (chidori-hafu) accent on a wide roof face.
     */
    void frontDormer(int midR, int dFront, int y, Tiles tiles, WallPalette p) {
        for (int off = -2; off <= 2; off++) {
            int abs = Math.abs(off);
            if (abs == 2) {
                slab(midR + off, y, dFront, tiles.slab(), true);
            }
            else if (abs == 1) {
                set(midR + off, y, dFront + 1, p.plaster());
                stair(midR + off, y + 1, dFront, tiles.stairs(), off < 0 ? RIGHT : LEFT);
                stair(midR + off, y + 1, dFront + 1, tiles.stairs(), off < 0 ? RIGHT : LEFT);
            }
            else {
                set(midR, y, dFront + 1, p.timber());
                set(midR, y + 1, dFront + 1, p.plaster());
                set(midR, y + 2, dFront, tiles.ridge());
                set(midR, y + 2, dFront + 1, tiles.ridge());
                slab(midR, y + 3, dFront, tiles.slab(), false);
            }
        }
    }

    // A stone lantern (toro), three blocks tall
    void stoneLantern(int r, int d) {
        set(r, 1, d, Material.COBBLESTONE_WALL);
        lantern(r, 2, d, false);
        slab(r, 3, d, Material.STONE_BRICK_SLAB, false);
    }

    void bamboo(int r, int d, int height) {
        for (int h = 1; h <= height; h++) {
            Bamboo cane = (Bamboo) Bukkit.createBlockData(Material.BAMBOO);
            cane.setAge(1);
            cane.setLeaves(h == height ? Bamboo.Leaves.LARGE
                    : h == height - 1 ? Bamboo.Leaves.SMALL : Bamboo.Leaves.NONE);
            put(r, h, d, cane);
        }
    }

    private void leaf(int r, int h, int d, Material type) {
        if (inside(r, d) && BlockUtils.isAir(at(r, h, d).getType())) {
            if (type == Material.NETHER_WART_BLOCK) {
                set(r, h, d, type);
            }
            else {
                data(r, h, d, type.getKey() + "[persistent=true]");
            }
        }
    }

    private void crown(int r, int h, int d, int radius, Material type) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (Math.abs(x) + Math.abs(z) <= radius + radius / 2) {
                    leaf(r + x, h, d + z, type);
                }
            }
        }
    }

    // Flat tiers of needles up a bare trunk
    void pine(int r, int d) {
        fill(r, r, 1, 5, d, d, Material.SPRUCE_LOG);
        crown(r, 3, d, 2, Material.SPRUCE_LEAVES);
        crown(r, 5, d, 1, Material.SPRUCE_LEAVES);
        crown(r, 6, d, 1, Material.SPRUCE_LEAVES);
        leaf(r, 7, d, Material.SPRUCE_LEAVES);
    }

    private void broadTree(int r, int d, Material log, Material leaves) {
        fill(r, r, 1, 3, d, d, log);
        crown(r, 3, d, 1, leaves);
        crown(r, 4, d, 2, leaves);
        crown(r, 5, d, 1, leaves);
    }

    void cherry(int r, int d) {
        broadTree(r, d, Material.CHERRY_LOG, Material.CHERRY_LEAVES);
    }

    void maple(int r, int d) {
        broadTree(r, d, Material.STRIPPED_SPRUCE_LOG, Material.NETHER_WART_BLOCK);
    }

    // One of the three, for gardens
    void tree(int r, int d, int kind) {
        switch (Math.floorMod(kind, 3)) {
            case 0 -> pine(r, d);
            case 1 -> cherry(r, d);
            default -> maple(r, d);
        }
    }

    // Joins fences and panes to their neighbours without looking past the plot
    void finish() {
        for (int[] joint : joints) {
            SimpleBlock block = at(joint[0], joint[1], joint[2]);
            if (!(Bukkit.createBlockData(block.getType()) instanceof MultipleFacing fence)) {
                continue;
            }
            for (BlockFace local : new BlockFace[] {FRONT, BACK, RIGHT, LEFT}) {
                int r = joint[0] + (local == RIGHT ? 1 : local == LEFT ? -1 : 0);
                int d = joint[2] + (local == BACK ? 1 : local == FRONT ? -1 : 0);
                if (!inside(r, d) || !fence.getAllowedFaces().contains(world(local))) {
                    continue;
                }
                Material next = at(r, joint[1], d).getType();
                if (next == block.getType() || next.isOccluding()) {
                    fence.setFace(world(local), true);
                }
            }
            block.setBlockData(fence);
        }
    }
}

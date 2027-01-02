package org.terraform.structure.chinacity;

import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Fills a city with plots and then wears streets between them. Works in offsets
 * from the city centre and uses nothing but the shape and the seed, so it can be
 * checked without a server.
 * <br>
 * Outside the palaces every ring has streets that run round it and spokes that
 * cross it from one such street to another, so no street stops short. Diagonal
 * roads and the avenues go through the walls and tie the rings together. Plots
 * are then packed along the streets, each with its door on one.
 */
public final class CityLayout {
    public static final byte OPEN = 0, STREET = 1, EDGE = 2, AVENUE = 3, PLOT = 4, SQUARE = 5, WALL = 6,
            WATER = 7, BRIDGE = 8;
    // Width of the riverside street
    public static final int QUAY = 6;

    /**
     * Blocks from an offset in the city to the water's edge, negative in it
     */
    public interface River {
        double edge(int u, int v);
    }

    /**
     * @param raise blocks the plot stands above the street
     */
    public record Plot(int minU, int minV, int sizeU, int sizeV, District district, BlockFace front, boolean square,
                       int raise, Ward ward)
    {
    }

    // How many blocks square the emperor's compound and each government one are
    public static final int INNER_SIDE = 117;
    public static final int OFFICE_SIDE = 84;

    private static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};

    public final int radius;
    public final List<Plot> plots = new ArrayList<>();
    private final CityShape shape;
    private final int width;
    private final byte[] cells;
    private final Web[] webs;

    private final River river;
    // How far apart the lesser bridges are, and the most water they span
    private static final int BRIDGES = 150, SPAN = 96;

    public CityLayout(@NotNull CityShape shape, long seed) {
        this(shape, seed, null);
    }

    // Whether any of the palace's open ground has been laid out as gardens
    boolean palaceGardens;

    public CityLayout(@NotNull CityShape shape, long seed, River river) {
        this(shape, seed, river, false);
    }

    /**
     * @param wards whether to set aside gardens, markets and the like
     */
    public CityLayout(@NotNull CityShape shape, long seed, River river, boolean wards) {
        this.shape = shape;
        this.radius = shape.radius();
        this.width = 2 * radius + 1;
        this.cells = new byte[width * width];

        this.webs = new Web[shape.half.length];
        Random web = new Random(seed ^ 0x57454253L);
        for (int k = 0; k < webs.length; k++) {
            webs[k] = shape.square(k) ? null : new Web(k, web);
        }

        this.river = river;
        // 1 for water and 2 for the quay beside it, where a river runs through
        byte[] wet = river == null ? null : new byte[cells.length];
        if (river != null) {
            soak(river, wet);
        }

        // District of every column, and -1 outside
        byte[] owner = new byte[cells.length];
        for (int u = -radius; u <= radius; u++) {
            for (int v = -radius; v <= radius; v++) {
                int k = shape.index(u, v);
                owner[at(u, v)] = (byte) k;
                if (k >= 0) {
                    cells[at(u, v)] = base(k, u, v, seed, wet);
                }
            }
        }

        edgeStreets(owner);

        Random rand = new Random(seed);
        List<int[]> placed = new ArrayList<>();
        // Ground already spoken for, including the space kept around each plot
        boolean[] taken = new boolean[cells.length];
        // Before any plot is put beside one of them
        clearCutOffStreets();
        Random chance = new Random(seed ^ 0x57415244L);
        for (int k = 0; k < shape.half.length; k++) {
            if (shape.districts[k] == District.INNER_PALACE) {
                compound(-INNER_SIDE / 2, -INNER_SIDE / 2, INNER_SIDE, k, BlockFace.SOUTH, placed, wet);
            }
            else if (shape.districts[k] == District.PALACE) {
                offices(k, placed, wet);
                if (wards) {
                    palaceWards(k, owner, taken, placed, wet, chance);
                }
            }
            else {
                if (wards) {
                    streetWards(k, owner, taken, placed, wet, chance);
                }
                pack(k, owner, taken, placed, rand);
            }
        }
        lanes(placed, seed, rand);
        edges();
    }

    public static int minSize(@NotNull District d) {
        return switch (d) {
            case INNER_PALACE, PALACE -> 80;
            case RICH -> 24;
            case MIDDLE -> 12;
            case SLUM, OUTSKIRTS -> 7;
        };
    }

    public static int maxSize(@NotNull District d) {
        return switch (d) {
            case INNER_PALACE, PALACE -> 112;
            case RICH -> 32;
            case MIDDLE -> 18;
            case SLUM, OUTSKIRTS -> 11;
        };
    }

    private int at(int u, int v) {
        return (u + radius) * width + v + radius;
    }

    private boolean inGrid(int u, int v) {
        return Math.abs(u) <= radius && Math.abs(v) <= radius;
    }

    public byte cell(int u, int v) {
        return inGrid(u, v) ? cells[at(u, v)] : OPEN;
    }

    private void set(int u, int v, byte type) {
        if (inGrid(u, v)) {
            cells[at(u, v)] = type;
        }
    }

    // Marks the water and the quays. Looked at coarsely first, as the river is
    // far from most of a city.
    private void soak(River river, byte[] wet) {
        int step = 8;
        for (int a = -radius; a <= radius; a += step) {
            for (int b = -radius; b <= radius; b += step) {
                if (river.edge(a + step / 2, b + step / 2) > QUAY + step) {
                    continue;
                }
                for (int u = a; u < a + step && u <= radius; u++) {
                    for (int v = b; v < b + step && v <= radius; v++) {
                        double d = river.edge(u, v);
                        wet[at(u, v)] = (byte) (d <= 0 ? 1 : d <= QUAY ? 2 : 0);
                    }
                }
            }
        }
    }

    // The lesser bridges, on lines across the city, wherever the water is narrow
    // enough that way for the bridge to reach the far bank
    private boolean bridged(int u, int v) {
        boolean alongV = Math.abs(Math.floorMod(u, BRIDGES) - BRIDGES / 2) <= 2;
        boolean alongU = Math.abs(Math.floorMod(v, BRIDGES) - BRIDGES / 2) <= 2;
        return alongV && span(u, v, 0, 1) || alongU && span(u, v, 1, 0);
    }

    private boolean span(int u, int v, int du, int dv) {
        int near = 1, far = 1;
        while (near <= SPAN && river.edge(u - du * near, v - dv * near) <= 0) {
            near++;
        }
        while (near + far <= SPAN && river.edge(u + du * far, v + dv * far) <= 0) {
            far++;
        }
        return near + far <= SPAN;
    }

    // Where the streets of one round ring go
    private final class Web {
        // How many strips the ring's streets cut it into, and how wide they are
        private final int strips;
        private final double wide;
        private final double[] spokes;
        // The slum's edge is too uneven to be cut into a set number of strips,
        // so its streets are a set distance apart instead, or 0
        private final int every;
        // How far apart the cross streets are where they make a grid, or 0
        private final int grid;
        private final double wander;

        private Web(int k, Random rand) {
            District d = shape.districts[k];
            int outer = shape.half[k];
            int inner = k == 0 ? 0 : shape.half[k - 1];
            // The first ring past the palace starts at its walls, on average
            int from = inner;
            int deep = switch (d) {
                case RICH -> 62;
                case MIDDLE -> 34;
                case OUTSKIRTS -> 40;
                default -> 19;
            };
            int apart = switch (d) {
                case RICH -> 80;
                case MIDDLE -> 55;
                case OUTSKIRTS -> 50;
                default -> 56;
            };
            this.every = d == District.SLUM ? deep : 0;
            // Gridded within, crooked without
            this.grid = d == District.RICH ? 66 : d == District.MIDDLE ? 46 : 0;
            this.wander = switch (d) {
                case RICH -> 0;
                case MIDDLE -> 0.8;
                case OUTSKIRTS -> 6;
                default -> 3.5;
            };
            this.strips = Math.max(1, Math.round((float) (outer - from) / deep));
            this.wide = switch (d) {
                case RICH -> 1.8;
                case MIDDLE -> 1.3;
                case OUTSKIRTS -> 1.1;
                // Alleys just wide enough to squeeze down
                default -> 1.05;
            };
            this.spokes = new double[Math.max(8, (int) Math.round(Math.PI * (outer + from) / apart))];
            for (int i = 0; i < spokes.length; i++) {
                spokes[i] = (i + (rand.nextDouble() - 0.5) * (d == District.OUTSKIRTS ? 0.8 : 0.55)) * 2 * Math.PI / spokes.length;
            }
        }

        private boolean street(int k, int u, int v) {
            int from = Math.max(Math.abs(u), Math.abs(v));
            double outside = shape.reach(k, u, v) - from;
            double inside = k > 0 ? from - shape.reach(k - 1, u, v) : from;
            double angle = Math.atan2(v, u);
            if (angle < 0) {
                angle += 2 * Math.PI;
            }
            double depth = Math.max(1, inside + outside);
            // Wandering a little, and smoothly, so a street never breaks
            double step = every > 0 ? every : depth / strips;
            double at = (inside + wander * Math.sin(angle * (spokes.length / 3) + k)) / step;
            long nearest = Math.round(at);
            if (nearest >= 1 && (every > 0 || nearest < strips) && Math.abs(at - nearest) * step <= wide) {
                return true;
            }
            // In the middle of a city the spokes only start at the first street
            // round it, rather than crowding in on one another
            if (k == 0 && at < 1) {
                return false;
            }
            if (grid > 0) {
                // Straight across from side to side of the ring
                int along = Math.abs(v) >= Math.abs(u) ? u : v;
                int past = Math.floorMod(along + (int) Math.round(wander * Math.sin(from / 17.0 + k)), grid);
                return Math.min(past, grid - past) <= wide;
            }
            double bent = angle + wander * Math.sin(from / 23.0 + k) / Math.max(1, from);
            int i = (int) Math.floor(bent / (2 * Math.PI) * spokes.length);
            for (int n = i - 1; n <= i + 1; n++) {
                int m = Math.floorMod(n, spokes.length);
                double off = Math.abs(bent - spokes[m]) % (2 * Math.PI);
                if (Math.min(off, 2 * Math.PI - off) * from <= wide) {
                    return true;
                }
            }
            return false;
        }
    }

    // Where there is no wall, a street follows the edge of the district however
    // sharply it turns, for the streets that reach it to join
    private void edgeStreets(byte[] owner) {
        for (int u = -radius + 3; u <= radius - 3; u++) {
            for (int v = -radius + 3; v <= radius - 3; v++) {
                int i = at(u, v);
                int k = owner[i];
                if (k < 0 || shape.districts[k].wall > 0 || cells[i] != OPEN) {
                    continue;
                }
                for (int j : new int[] {i - 3, i + 3, i - 3 * width, i + 3 * width}) {
                    if (owner[j] < 0 || owner[j] > k) {
                        cells[i] = STREET;
                        break;
                    }
                }
            }
        }
    }

    // On the line of one of the side gates in the wall round district k
    private boolean postern(int k, int u, int v) {
        District d = shape.districts[k];
        if (d.wall == 0 || d == District.INNER_PALACE) {
            return false;
        }
        int along = Math.min(Math.abs(u), Math.abs(v));
        int half = shape.half[k];
        if (d == District.PALACE) {
            return Math.abs(along - half / 2) <= 2;
        }
        return Math.abs(along - half * 3 / 10) <= 2 || Math.abs(along - half * 3 / 5) <= 2;
    }

    // The four roads that run out to the corners of the compass
    private static boolean diagonal(int u, int v, int half) {
        return Math.abs(Math.abs(u) - Math.abs(v)) <= half;
    }

    // Walls, avenues and streets
    private byte base(int k, int u, int v, long seed, byte[] wet) {
        District d = shape.districts[k];
        if (wet != null && wet[at(u, v)] > 0) {
            // Walls stop at the quays; the avenues and diagonals are bridged
            if (wet[at(u, v)] == 2) {
                return STREET;
            }
            boolean road = Math.abs(u - shape.avenueU(v)) <= d.avenue || Math.abs(v - shape.avenueV(u)) <= d.avenue
                           || !shape.square(k) && diagonal(u, v, d == District.RICH ? 3 : 2);
            return road || bridged(u, v) ? BRIDGE : WATER;
        }
        if (shape.wallAt(u, v) >= 0) {
            return WALL;
        }
        int depth = shape.depth(k, u, v);
        // Side gates, and the way through them from one wall street to the other
        if (postern(k, u, v) && depth <= d.wall + d.lane + 2 || k > 0 && postern(k - 1, u, v)
            && shape.depth(k - 1, u, v) >= -d.lane - 3)
        {
            return STREET;
        }
        if (Math.abs(u - shape.avenueU(v)) <= d.avenue || Math.abs(v - shape.avenueV(u)) <= d.avenue) {
            return AVENUE;
        }
        // Beside the wall on both sides of it, and round the edge of the outskirts
        int beside = d.wall > 0 ? d.wall + d.lane : 3;
        if (depth < beside || k > 0 && shape.depth(k - 1, u, v) >= -d.lane - 1) {
            return STREET;
        }
        int across = switch (d) {
            case RICH -> 3;
            case MIDDLE -> 2;
            default -> 1;
        };
        if (webs[k] != null && (diagonal(u, v, across) || webs[k].street(k, u, v))) {
            return STREET;
        }
        return OPEN;
    }

    // Government compounds: pairs flanking the ways in from the south, east and
    // west, and one in each corner. The north is left as gardens and water.
    private void offices(int k, List<int[]> placed, byte[] wet) {
        int far = shape.half[k] - 64;
        int flank = 56;
        int half = OFFICE_SIDE / 2;
        compound(-flank - half, far - half, OFFICE_SIDE, k, BlockFace.EAST, placed, wet);
        compound(flank - half, far - half, OFFICE_SIDE, k, BlockFace.WEST, placed, wet);
        for (int v : new int[] {-flank, flank}) {
            BlockFace inwards = v < 0 ? BlockFace.SOUTH : BlockFace.NORTH;
            compound(-far - half, v - half, OFFICE_SIDE, k, inwards, placed, wet);
            compound(far - half, v - half, OFFICE_SIDE, k, inwards, placed, wet);
        }
        for (int u : new int[] {-far, far}) {
            compound(u - half, -far - half, OFFICE_SIDE, k, BlockFace.SOUTH, placed, wet);
            compound(u - half, far - half, OFFICE_SIDE, k, BlockFace.NORTH, placed, wet);
        }
    }

    private void compound(int u, int v, int size, int k, BlockFace front, List<int[]> placed, byte[] wet) {
        // Nothing is built out over the water
        for (int a = u - 6; wet != null && a < u + size + 6; a++) {
            for (int b = v - 6; b < v + size + 6; b++) {
                if (inGrid(a, b) && wet[at(a, b)] > 0) {
                    return;
                }
            }
        }
        for (int a = u; a < u + size; a++) {
            for (int b = v; b < v + size; b++) {
                set(a, b, PLOT);
            }
        }
        placed.add(new int[] {u, v, size, size, k, Arrays.asList(SIDES).indexOf(front)});
    }

    // Gardens and the sanctum take up the open ground between the compounds
    private void palaceWards(int k, byte[] owner, boolean[] taken, List<int[]> placed, byte[] wet, Random rand) {
        int far = shape.half[k] - 64;
        boolean east = rand.nextBoolean();
        // The sanctum and the great garden face one another north of the inner palace.
        // There is only ever the one sanctum.
        for (int size : new int[] {61, 53}) {
            if (palaceWard(k, east ? 18 : -18 - size, -far - size / 2, size, size, Ward.SANCTUM, BlockFace.SOUTH,
                    owner, taken, placed, wet))
            {
                break;
            }
        }
        for (int[] size : new int[][] {{74, 60}, {60, 52}, {44, 40}}) {
            if (palaceWard(k, east ? -18 - size[0] : 18, -far - size[1] / 2, size[0], size[1], Ward.GARDEN,
                    BlockFace.SOUTH, owner, taken, placed, wet))
            {
                palaceGardens = true;
                break;
            }
        }
        int reach = shape.half[k];
        int more = 0;
        for (int i = 0; i < 4000 && more < 3; i++) {
            int sizeU = 32 + rand.nextInt(13);
            int sizeV = 32 + rand.nextInt(13);
            int u = rand.nextInt(2 * reach - sizeU) - reach;
            int v = rand.nextInt(2 * reach - sizeV) - reach;
            BlockFace front = Math.abs(u + sizeU / 2) > Math.abs(v + sizeV / 2)
                    ? (u > 0 ? BlockFace.WEST : BlockFace.EAST) : (v > 0 ? BlockFace.NORTH : BlockFace.SOUTH);
            if (apart(placed, Ward.GARDEN, u + sizeU / 2, v + sizeV / 2, 100)
                && palaceWard(k, u, v, sizeU, sizeV, Ward.GARDEN, front, owner, taken, placed, wet))
            {
                more++;
                palaceGardens = true;
            }
        }
    }

    private boolean palaceWard(int k, int u, int v, int sizeU, int sizeV, Ward ward, BlockFace front, byte[] owner,
                               boolean[] taken, List<int[]> placed, byte[] wet)
    {
        int around = 5;
        for (int a = u - around; a < u + sizeU + around; a++) {
            for (int b = v - around; b < v + sizeV + around; b++) {
                if (!open(k, a, b, owner, taken) || wet != null && wet[at(a, b)] > 0) {
                    return false;
                }
            }
        }
        for (int a = u; a < u + sizeU; a++) {
            for (int b = v; b < v + sizeV; b++) {
                set(a, b, PLOT);
                taken[at(a, b)] = true;
            }
        }
        placed.add(new int[] {u, v, sizeU, sizeV, k, Arrays.asList(SIDES).indexOf(front), ward.ordinal() + 1});
        return true;
    }

    // Whether no other ward of this kind is centred close to here
    private static boolean apart(List<int[]> placed, Ward ward, int u, int v, int distance) {
        for (int[] p : placed) {
            if (p.length > 6 && p[6] == ward.ordinal() + 1
                && Math.hypot(p[0] + p[2] / 2.0 - u, p[1] + p[3] / 2.0 - v) < distance)
            {
                return false;
            }
        }
        return true;
    }

    // Canal markets in the better rings and garrisons in the slum, each ringed by
    // a street of its own that takes up the ones it interrupts
    private void streetWards(int k, byte[] owner, boolean[] taken, List<int[]> placed, byte[] wet, Random rand) {
        District d = shape.districts[k];
        Ward ward;
        int wanted;
        int[][] sizes;
        switch (d) {
            case RICH -> {
                ward = Ward.MARKET;
                wanted = 2;
                sizes = new int[][] {{52, 44}, {44, 38}, {36, 32}};
            }
            case MIDDLE -> {
                ward = Ward.MARKET;
                wanted = 2;
                sizes = new int[][] {{44, 38}, {38, 32}, {32, 28}};
            }
            case SLUM -> {
                ward = Ward.GARRISON;
                wanted = 3;
                sizes = new int[][] {{42, 38}, {36, 32}, {30, 28}};
            }
            default -> {
                return;
            }
        }
        int reach = Math.min(radius, shape.maxReach(k));
        int made = 0;
        for (int[] size : sizes) {
            for (int i = 0; i < 3000 && made < wanted; i++) {
                int u = rand.nextInt(2 * reach) - reach;
                int v = rand.nextInt(2 * reach) - reach;
                if (apart(placed, ward, u + size[0] / 2, v + size[1] / 2, 120)
                    && streetWard(k, u, v, size[0], size[1], ward, owner, taken, placed, wet, rand))
                {
                    made++;
                }
            }
        }
    }

    // Clear of walls, gates, water and the great roads
    private boolean buildable(int k, int u, int v, byte[] owner, boolean[] taken, byte[] wet) {
        if (!inGrid(u, v)) {
            return false;
        }
        int i = at(u, v);
        if (owner[i] != k || taken[i] || cells[i] != OPEN && cells[i] != STREET || wet != null && wet[i] > 0) {
            return false;
        }
        District d = shape.districts[k];
        int beside = (d.wall > 0 ? d.wall + d.lane : 3) + 3;
        return shape.depth(k, u, v) >= beside && (k == 0 || shape.depth(k - 1, u, v) < -d.lane - 4)
               && (shape.square(k) || !diagonal(u, v, 4));
    }

    private boolean streetWard(int k, int u, int v, int sizeU, int sizeV, Ward ward, byte[] owner, boolean[] taken,
                               List<int[]> placed, byte[] wet, Random rand)
    {
        int around = 3;
        int u0 = u - around, u1 = u + sizeU + around - 1;
        int v0 = v - around, v1 = v + sizeV + around - 1;
        if (!buildable(k, u0, v0, owner, taken, wet) || !buildable(k, u1, v0, owner, taken, wet)
            || !buildable(k, u0, v1, owner, taken, wet) || !buildable(k, u1, v1, owner, taken, wet))
        {
            return false;
        }
        boolean met = false;
        for (int a = u0; a <= u1; a++) {
            for (int b = v0; b <= v1; b++) {
                if (!buildable(k, a, b, owner, taken, wet)) {
                    return false;
                }
                met |= cells[at(a, b)] == STREET;
            }
        }
        // It has to be somewhere that can be walked to
        if (!met) {
            return false;
        }
        for (int a = u0; a <= u1; a++) {
            for (int b = v0; b <= v1; b++) {
                boolean inside = a >= u && a < u + sizeU && b >= v && b < v + sizeV;
                set(a, b, inside ? PLOT : STREET);
                taken[at(a, b)] = true;
            }
        }
        placed.add(new int[] {u, v, sizeU, sizeV, k, rand.nextInt(SIDES.length), ward.ordinal() + 1});
        return true;
    }

    // Space kept around a plot: {least, most}
    private static int[] margin(@NotNull District d) {
        return switch (d) {
            // Slum houses lean on one another
            case SLUM -> new int[] {0, 0};
            case INNER_PALACE, PALACE, MIDDLE -> new int[] {1, 1};
            case RICH -> new int[] {1, 3};
            case OUTSKIRTS -> new int[] {3, 11};
        };
    }

    // Packs plots along the streets of one ring
    private void pack(int k, byte[] owner, boolean[] taken, List<int[]> placed, Random rand) {
        District d = shape.districts[k];
        int reach = Math.min(radius, shape.maxReach(k));
        int min = minSize(d);
        if (d == District.OUTSKIRTS) {
            // Only thinly settled, here and there
            int inner = k == 0 ? 0 : shape.half[k - 1];
            double ring = Math.PI * ((double) shape.half[k] * shape.half[k] - (double) inner * inner);
            int tries = (int) (ring / 200 * (4.0 * reach * reach / ring));
            for (int i = 0; i < tries; i++) {
                place(k, -reach + rand.nextInt(2 * reach - min), -reach + rand.nextInt(2 * reach - min),
                        false, owner, taken, placed, rand);
            }
            return;
        }
        // Then once more with the smallest that will do, for the corners left over
        for (int pass = 0; pass < 2; pass++) {
            for (int u = -reach; u <= reach - min; u++) {
                for (int v = -reach; v <= reach - min; v++) {
                    place(k, u, v, pass > 0, owner, taken, placed, rand);
                }
            }
        }
        if (d == District.SLUM) {
            for (int[] p : placed) {
                if (p[4] == k && p.length == 6) {
                    swell(p, owner, taken);
                }
            }
        }
    }

    // Builds a slum house out over whatever ground is left beside and behind it
    private void swell(int[] p, byte[] owner, boolean[] taken) {
        BlockFace front = SIDES[p[5]];
        boolean grown = true;
        while (grown) {
            grown = false;
            for (BlockFace side : SIDES) {
                boolean acrossX = side.getModX() != 0;
                if (side == front || p[acrossX ? 2 : 3] >= 14) {
                    continue;
                }
                int u = acrossX ? (side.getModX() > 0 ? p[0] + p[2] : p[0] - 1) : p[0];
                int v = acrossX ? p[1] : (side.getModZ() > 0 ? p[1] + p[3] : p[1] - 1);
                int sizeU = acrossX ? 1 : p[2];
                int sizeV = acrossX ? p[3] : 1;
                if (!free(p[4], u, v, sizeU, sizeV, owner, taken)) {
                    continue;
                }
                for (int a = u; a < u + sizeU; a++) {
                    for (int b = v; b < v + sizeV; b++) {
                        set(a, b, PLOT);
                        taken[at(a, b)] = true;
                    }
                }
                p[0] = Math.min(p[0], u);
                p[1] = Math.min(p[1], v);
                p[acrossX ? 2 : 3]++;
                grown = true;
            }
        }
    }

    private boolean open(int k, int u, int v, byte[] owner, boolean[] taken) {
        if (!inGrid(u, v)) {
            return false;
        }
        int i = at(u, v);
        return owner[i] == k && cells[i] == OPEN && !taken[i];
    }

    private boolean free(int k, int u, int v, int sizeU, int sizeV, byte[] owner, boolean[] taken) {
        // The far corners rule most places out at once
        if (!open(k, u, v, owner, taken) || !open(k, u + sizeU - 1, v, owner, taken)
            || !open(k, u, v + sizeV - 1, owner, taken) || !open(k, u + sizeU - 1, v + sizeV - 1, owner, taken))
        {
            return false;
        }
        for (int a = u; a < u + sizeU; a++) {
            for (int b = v; b < v + sizeV; b++) {
                if (!open(k, a, b, owner, taken)) {
                    return false;
                }
            }
        }
        return true;
    }

    // How many blocks from the middle of this side the nearest street is, or 0
    // if there is none within reach
    private int streetFrom(int u, int v, int sizeU, int sizeV, BlockFace side, int most) {
        int a = side.getModX() > 0 ? u + sizeU - 1 : side.getModX() < 0 ? u : u + sizeU / 2;
        int b = side.getModZ() > 0 ? v + sizeV - 1 : side.getModZ() < 0 ? v : v + sizeV / 2;
        for (int out = 1; out <= most; out++) {
            byte type = cell(a + side.getModX() * out, b + side.getModZ() * out);
            if (type == STREET || type == AVENUE) {
                return out;
            }
            if (type != OPEN) {
                break;
            }
        }
        return 0;
    }

    private void place(int k, int u, int v, boolean small, byte[] owner, boolean[] taken, List<int[]> placed,
                       Random rand)
    {
        if (!open(k, u, v, owner, taken)) {
            return;
        }
        District d = shape.districts[k];
        int min = minSize(d);
        int range = maxSize(d) - min + 1;
        // Smaller than any other, to fill a corner of the slum
        if (d == District.SLUM && small) {
            min = 5;
        }
        int sizeU = small ? min : min + rand.nextInt(range);
        int sizeV = small ? min : min + rand.nextInt(range);
        // What will fit here, trimming one side or the other if need be
        if (!free(k, u, v, sizeU, sizeV, owner, taken)) {
            if (free(k, u, v, sizeU, min, owner, taken)) {
                sizeV = min;
            }
            else if (free(k, u, v, min, sizeV, owner, taken)) {
                sizeU = min;
            }
            else if (free(k, u, v, min, min, owner, taken)) {
                sizeU = min;
                sizeV = min;
            }
            else {
                return;
            }
        }
        // Streets cross at a slant over much of a round ring, so a door may be a
        // little way off one
        int most = d == District.RICH || d == District.OUTSKIRTS ? 12 : 8;

        // The door goes on any side with a street close by
        int front = -1;
        int gap = 0;
        int found = 0;
        for (int n = 0; n < SIDES.length; n++) {
            int out = streetFrom(u, v, sizeU, sizeV, SIDES[n], most);
            if (out > 0 && rand.nextInt(++found) == 0) {
                front = n;
                gap = out;
            }
        }
        if (front < 0) {
            return;
        }
        int[] margin = margin(d);
        int around = margin[0] + rand.nextInt(margin[1] - margin[0] + 1);
        for (int a = u - around; a < u + sizeU + around; a++) {
            for (int b = v - around; b < v + sizeV + around; b++) {
                if (inGrid(a, b)) {
                    taken[at(a, b)] = true;
                }
            }
        }
        for (int a = u; a < u + sizeU; a++) {
            for (int b = v; b < v + sizeV; b++) {
                set(a, b, PLOT);
            }
        }
        // Paved straight away, so that no later plot can be built across the way
        // to the door
        doorstep(u, v, sizeU, sizeV, SIDES[front], gap, d);
        placed.add(new int[] {u, v, sizeU, sizeV, k, front});
    }

    // How hard the going is here. Smooth enough that lanes wander rather than jitter.
    private static int roughness(long seed, int u, int v) {
        int cu = Math.floorDiv(u, 9);
        int cv = Math.floorDiv(v, 9);
        double fu = (u - cu * 9) / 9.0;
        double fv = (v - cv * 9) / 9.0;
        double top = knot(seed, cu, cv) * (1 - fu) + knot(seed, cu + 1, cv) * fu;
        double bottom = knot(seed, cu, cv + 1) * (1 - fu) + knot(seed, cu + 1, cv + 1) * fu;
        return 1 + (int) (top * (1 - fv) + bottom * fv);
    }

    private static int knot(long seed, int a, int b) {
        return (int) Math.floorMod(ChinaCity.mix(seed ^ 0x524F5547L, a, b), 9L);
    }

    private static final class IntList {
        int[] values = new int[64];
        int size;

        void add(int value) {
            if (size == values.length) {
                values = Arrays.copyOf(values, size * 2);
            }
            values[size++] = value;
        }
    }

    // Cheapest way from every open column in the palace box to a street, as the column to step to next
    private int[] waysOut(int box, int[] cost, long seed) {
        int bw = 2 * box + 1;
        int[] next = new int[bw * bw];
        Arrays.fill(cost, Integer.MAX_VALUE);
        // Steps cost 1 to 9, so a ring of buckets does for a queue
        IntList[] buckets = new IntList[10];
        for (int i = 0; i < buckets.length; i++) {
            buckets[i] = new IntList();
        }
        int waiting = 0;
        for (int u = -box; u <= box; u++) {
            for (int v = -box; v <= box; v++) {
                byte type = cells[at(u, v)];
                if (type == STREET || type == AVENUE) {
                    int idx = (u + box) * bw + (v + box);
                    cost[idx] = 0;
                    next[idx] = -1;
                    buckets[0].add(idx);
                    waiting++;
                }
            }
        }
        for (int now = 0; waiting > 0; now++) {
            IntList bucket = buckets[now % buckets.length];
            for (int n = 0; n < bucket.size; n++) {
                int i = bucket.values[n];
                waiting--;
                if (cost[i] != now) {
                    continue;
                }
                int u = i / bw - box;
                int v = i % bw - box;
                for (BlockFace side : SIDES) {
                    int a = u + side.getModX();
                    int b = v + side.getModZ();
                    if (Math.abs(a) > box || Math.abs(b) > box || cells[at(a, b)] != OPEN) {
                        continue;
                    }
                    int j = (a + box) * bw + (b + box);
                    int through = now + roughness(seed, a, b);
                    if (through < cost[j]) {
                        cost[j] = through;
                        next[j] = i;
                        buckets[through % buckets.length].add(j);
                        waiting++;
                    }
                }
            }
            bucket.size = 0;
        }
        return next;
    }

    // Widens a lane over open ground only
    private void wear(int u, int v, int wide) {
        for (int a = u - (wide - 1) / 2; a <= u + wide / 2; a++) {
            for (int b = v - (wide - 1) / 2; b <= v + wide / 2; b++) {
                if (inGrid(a, b) && cells[at(a, b)] == OPEN) {
                    cells[at(a, b)] = STREET;
                }
            }
        }
    }

    // Paves from each door to the street, and finds the ways to the palace compounds
    private void lanes(List<int[]> placed, long seed, Random rand) {
        int[] cost = null;
        int[] next = null;
        int box = 0;
        for (int[] p : placed) {
            if (shape.square(p[4])) {
                int maxHalf = 0;
                for (int k = 0; k < shape.half.length; k++) {
                    if (shape.square(k)) {
                        maxHalf = Math.max(maxHalf, shape.half[k]);
                    }
                }
                box = Math.min(radius, maxHalf + 16);
                int bw = 2 * box + 1;
                cost = new int[bw * bw];
                next = waysOut(box, cost, seed);
                break;
            }
        }
        for (int[] p : placed) {
            int u = p[0], v = p[1], sizeU = p[2], sizeV = p[3];
            District d = shape.districts[p[4]];
            BlockFace front = SIDES[p[5]];
            Ward ward = p.length > 6 ? Ward.values()[p[6] - 1] : null;
            if (ward != null && shape.square(p[4])) {
                for (BlockFace side : SIDES) {
                    apron(u, v, sizeU, sizeV, side, 3);
                }
                way(u, v, sizeU, sizeV, front, box, cost, next);
            }
            else if (shape.square(p[4])) {
                // Government compounds have ways out at the back too
                way(u, v, sizeU, sizeV, front, box, cost, next);
                if (d == District.INNER_PALACE) {
                    // A bridge crosses the moat on every side, so the street
                    // goes all the way round
                    for (BlockFace side : SIDES) {
                        apron(u, v, sizeU, sizeV, side, 5);
                        way(u, v, sizeU, sizeV, side, box, cost, next);
                    }
                }
                if (d == District.PALACE) {
                    apron(u, v, sizeU, sizeV, front.getOppositeFace(), 4);
                    way(u, v, sizeU, sizeV, front.getOppositeFace(), box, cost, next);
                }
                apron(u, v, sizeU, sizeV, front, 1);
            }

            boolean square = ward == null && d.squares > 0 && rand.nextInt(d.squares) == 0;
            int raise = ward == null && !square && d != District.OUTSKIRTS
                        && rand.nextInt(100) < (d == District.RICH ? 50 : 30) ? 1 : 0;
            if (square) {
                for (int a = u; a < u + sizeU; a++) {
                    for (int b = v; b < v + sizeV; b++) {
                        set(a, b, SQUARE);
                    }
                }
            }
            plots.add(new Plot(u, v, sizeU, sizeV, d, front, square, raise, ward));
        }
    }

    // A doorstep along the front, joined to the street
    private void doorstep(int u, int v, int sizeU, int sizeV, BlockFace front, int gap, District d) {
        if (gap <= 1) {
            return;
        }
        int across = front.getModX() == 0 ? sizeU : sizeV;
        if (d != District.SLUM) {
            apron(u, v, sizeU, sizeV, front, 1);
        }
        if (d == District.SLUM) {
            // One narrow way in is all a slum house gets
            link(u, v, sizeU, sizeV, front, across / 2, 1);
            return;
        }
        // From both ends too, so that the doorstep leads somewhere
        for (int t : new int[] {0, across / 2, across - 1}) {
            link(u, v, sizeU, sizeV, front, t, d == District.RICH ? 3 : 2);
        }
    }

    // Paves straight out from a point on a plot's side, if there is a street to meet
    private void link(int u, int v, int sizeU, int sizeV, BlockFace side, int t, int wide) {
        int a = side.getModX() > 0 ? u + sizeU : side.getModX() < 0 ? u - 1 : u + t;
        int b = side.getModZ() > 0 ? v + sizeV : side.getModZ() < 0 ? v - 1 : v + (side.getModX() == 0 ? 0 : t);
        for (int length = 1; length <= 16; length++) {
            byte type = cell(a + side.getModX() * length, b + side.getModZ() * length);
            if (type == STREET || type == AVENUE) {
                // From the doorstep itself
                for (int out = 0; out < length; out++) {
                    wear(a + side.getModX() * out, b + side.getModZ() * out, wide);
                }
                return;
            }
            if (type != OPEN) {
                return;
            }
        }
    }

    private void way(int u, int v, int sizeU, int sizeV, BlockFace side, int box, int[] cost, int[] next) {
        int a = side.getModX() > 0 ? u + sizeU : side.getModX() < 0 ? u - 1 : u + sizeU / 2;
        int b = side.getModZ() > 0 ? v + sizeV : side.getModZ() < 0 ? v - 1 : v + sizeV / 2;
        int bw = 2 * box + 1;
        if (Math.abs(a) <= box && Math.abs(b) <= box) {
            int start = (a + box) * bw + (b + box);
            if (cost[start] < Integer.MAX_VALUE) {
                for (int i = start; i >= 0 && next[i] >= 0; i = next[i]) {
                    wear(i / bw - box, i % bw - box, 8);
                }
            }
        }
    }

    // Any stretch of street that the avenues don't lead to, through the gates,
    // goes back to open ground, so that every lane worn from here on starts
    // somewhere that can be walked to
    private void clearCutOffStreets() {
        boolean[] reached = new boolean[cells.length];
        IntList todo = new IntList();
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == AVENUE) {
                reached[i] = true;
                todo.add(i);
            }
        }
        for (int n = 0; n < todo.size; n++) {
            int u = todo.values[n] / width - radius;
            int v = todo.values[n] % width - radius;
            for (BlockFace side : SIDES) {
                int a = u + side.getModX();
                int b = v + side.getModZ();
                if (!inGrid(a, b) || reached[at(a, b)]) {
                    continue;
                }
                byte type = cells[at(a, b)];
                if (type == STREET || type == BRIDGE || type == WALL && isGate(a, b)) {
                    reached[at(a, b)] = true;
                    todo.add(at(a, b));
                }
            }
        }
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] == STREET && !reached[i]) {
                cells[i] = OPEN;
            }
        }
    }

    /**
     * @return true for a column of wall that an avenue goes through
     */
    public boolean isGate(int u, int v) {
        int k = shape.wallAt(u, v);
        if (k < 0) {
            return false;
        }
        int along = Math.abs(v) >= Math.abs(u) ? Math.abs(u - shape.avenueU(v)) : Math.abs(v - shape.avenueV(u));
        // Avenues, and posterns where the diagonal roads meet a round wall
        return along <= shape.districts[k].avenue || !shape.square(k) && diagonal(u, v, 3) || postern(k, u, v);
    }

    // Street along one whole side of a plot
    private void apron(int u, int v, int sizeU, int sizeV, BlockFace side, int deep) {
        boolean alongU = side.getModX() == 0;
        for (int t = 0; t < (alongU ? sizeU : sizeV); t++) {
            for (int out = 0; out < deep; out++) {
                int a = alongU ? u + t : side.getModX() > 0 ? u + sizeU + out : u - 1 - out;
                int b = alongU ? (side.getModZ() > 0 ? v + sizeV + out : v - 1 - out) : v + t;
                wear(a, b, 1);
            }
        }
    }

    private void edges() {
        for (int u = -radius; u <= radius; u++) {
            for (int v = -radius; v <= radius; v++) {
                if (cell(u, v) == STREET && (isSide(u + 1, v) || isSide(u - 1, v)
                                             || isSide(u, v + 1) || isSide(u, v - 1)))
                {
                    set(u, v, EDGE);
                }
            }
        }
    }

    private boolean isSide(int u, int v) {
        byte type = cell(u, v);
        return type == OPEN || type == PLOT || type == SQUARE || type == WALL;
    }
}

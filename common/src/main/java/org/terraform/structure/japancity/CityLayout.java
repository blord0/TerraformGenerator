package org.terraform.structure.japancity;

import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * The ground plan of one town: streets on a square grid, walls, the castle's
 * moats and ramparts, bridges over any river, and the plots between them.
 */
public final class CityLayout {
    public static final byte OPEN = 0, STREET = 1, EDGE = 2, AVENUE = 3, PLOT = 4, SQUARE = 5, WALL = 6,
            WATER = 7, BRIDGE = 8,
            MOAT = 9, MOAT_BRIDGE = 10, RAMPART = 11;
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
                       int raise)
    {
    }

    // How many blocks square the emperor's compound and each government one are
    // Half width of the keep's compound, which has its own moat, then the rings
    // of the castle around it, as distances from its centre
    public static final int KEEP_HALF = 22;
    public static final int RAMPART_IN = JapanCity.CASTLE_HALF - 22, OUTER_MOAT = JapanCity.CASTLE_HALF - 16,
            OUTER_MOAT_END = JapanCity.CASTLE_HALF - 5;

    private static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};

    public final int radius;
    public final List<Plot> plots = new ArrayList<>();
    private final CityShape shape;
    private final int width;
    private final byte[] cells;

    // 1 for water and 2 for the quay beside it, where a river runs through
    private final byte[] wet;
    private final River river;
    // How far apart the lesser bridges are, and the most water they span
    private static final int BRIDGES = 150, SPAN = 96;

    public CityLayout(@NotNull CityShape shape, long seed) {
        this(shape, seed, null);
    }

    public CityLayout(@NotNull CityShape shape, long seed, River river) {
        this.shape = shape;
        this.radius = shape.radius();
        this.width = 2 * radius + 1;
        this.cells = new byte[width * width];


        this.river = river;
        this.wet = river == null ? null : new byte[cells.length];
        if (river != null) {
            soak(river);
        }

        // District of every column, and -1 outside
        byte[] owner = new byte[cells.length];
        for (int u = -radius; u <= radius; u++) {
            for (int v = -radius; v <= radius; v++) {
                int k = shape.index(u, v);
                owner[at(u, v)] = (byte) k;
                if (k >= 0) {
                    cells[at(u, v)] = base(k, u, v, seed);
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
        for (int k = 0; k < shape.half.length; k++) {
            if (shape.districts[k] == District.CASTLE) {
                keep(k, owner, taken, placed);
            }
            pack(k, owner, taken, placed, rand);
        }
        lanes(placed, rand);
        edges();
    }

    public static int minSize(@NotNull District d) {
        return switch (d) {
            case CASTLE -> 19;
            case SAMURAI -> 24;
            case MERCHANT -> 10;
            case COMMONER -> 7;
            case SLUM -> 6;
            case OUTSKIRTS -> 10;
        };
    }

    public static int maxSize(@NotNull District d) {
        return switch (d) {
            case CASTLE -> 31;
            case SAMURAI -> 32;
            case MERCHANT -> 17;
            case COMMONER -> 12;
            case SLUM -> 10;
            case OUTSKIRTS -> 15;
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
    private void soak(River river) {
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
    // Streets on a square grid, which drifts a little further out
    private static boolean gridStreet(District d, int u, int v) {
        int alongU, alongV;
        double wide, wander;
        switch (d) {
            case SAMURAI -> {
                alongU = 66;
                alongV = 66;
                wide = 2.2;
                wander = 0;
            }
            case MERCHANT -> {
                alongU = 48;
                alongV = 38;
                wide = 1.6;
                wander = 0;
            }
            case COMMONER -> {
                alongU = 40;
                alongV = 30;
                wide = 1.1;
                wander = 2;
            }
            case SLUM -> {
                alongU = 28;
                alongV = 24;
                wide = 0.85;
                wander = 3.5;
            }
            default -> {
                alongU = 58;
                alongV = 50;
                wide = 1.1;
                wander = 5;
            }
        }
        // Half a step off the avenues, so no street runs alongside one
        int a = Math.floorMod(u + alongU / 2 + (int) Math.round(wander * Math.sin(v / 23.0)), alongU);
        int b = Math.floorMod(v + alongV / 2 + (int) Math.round(wander * Math.sin(u / 19.0)), alongV);
        return Math.min(a, alongU - a) <= wide || Math.min(b, alongV - b) <= wide;
    }

    // The castle is concentric squares: keep, court, bailey, rampart, moat
    private byte castle(int u, int v) {
        int m = Math.max(Math.abs(u), Math.abs(v));
        boolean road = Math.min(Math.abs(u), Math.abs(v)) <= District.CASTLE.avenue;
        if (m > OUTER_MOAT && m <= OUTER_MOAT_END) {
            return road ? MOAT_BRIDGE : MOAT;
        }
        if (m > RAMPART_IN && m <= OUTER_MOAT) {
            return road ? AVENUE : RAMPART;
        }
        if (road) {
            return AVENUE;
        }
        if (m <= KEEP_HALF + 8 || m > OUTER_MOAT_END || m > RAMPART_IN - 4)
        {
            return STREET;
        }
        return OPEN;
    }

    private void keep(int k, byte[] owner, boolean[] taken, List<int[]> placed) {
        for (int a = -KEEP_HALF; a <= KEEP_HALF; a++) {
            for (int b = -KEEP_HALF; b <= KEEP_HALF; b++) {
                set(a, b, PLOT);
                taken[at(a, b)] = true;
            }
        }
        int side = 2 * KEEP_HALF + 1;
        placed.add(new int[] {-KEEP_HALF, -KEEP_HALF, side, side, k, Arrays.asList(SIDES).indexOf(BlockFace.SOUTH)});
    }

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
    private byte base(int k, int u, int v, long seed) {
        District d = shape.districts[k];
        if (wet != null && wet[at(u, v)] > 0) {
            if (wet[at(u, v)] == 2) {
                return STREET;
            }
            boolean road = Math.abs(u - shape.avenueU(v)) <= d.avenue || Math.abs(v - shape.avenueV(u)) <= d.avenue;
            return road || bridged(u, v) ? BRIDGE : WATER;
        }
        if (d == District.CASTLE) {
            return castle(u, v);
        }
        if (shape.wallAt(u, v) >= 0) {
            return WALL;
        }
        int depth = shape.depth(k, u, v);
        if (Math.abs(u - shape.avenueU(v)) <= d.avenue || Math.abs(v - shape.avenueV(u)) <= d.avenue) {
            return AVENUE;
        }
        int beside = d.wall > 0 ? d.wall + d.lane : 3;
        if (depth < beside || k > 0 && shape.depth(k - 1, u, v) >= -d.lane - 1) {
            return STREET;
        }
        return gridStreet(d, u, v) ? STREET : OPEN;
    }

    private static int[] margin(@NotNull District d) {
        return switch (d) {
            // Row houses and shanties stand wall to wall
            case COMMONER, SLUM -> new int[] {0, 0};
            case CASTLE, MERCHANT -> new int[] {1, 1};
            case SAMURAI -> new int[] {1, 2};
            case OUTSKIRTS -> new int[] {2, 9};
        };
    }

    // Packs plots along the streets of one ring
    private void pack(int k, byte[] owner, boolean[] taken, List<int[]> placed, Random rand) {
        District d = shape.districts[k];
        int reach = Math.min(radius, (int) Math.ceil(shape.half[k] * 1.12) + 40);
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
        if (d == District.COMMONER || d == District.SLUM) {
            int cap = d == District.SLUM ? 11 : 14;
            for (int[] p : placed) {
                if (p[4] == k) {
                    swell(p, owner, taken, cap);
                }
            }
        }
    }

    // Builds a row house out over whatever ground is left beside and behind it
    private void swell(int[] p, byte[] owner, boolean[] taken, int maxSpan) {
        BlockFace front = SIDES[p[5]];
        boolean grown = true;
        while (grown) {
            grown = false;
            for (BlockFace side : SIDES) {
                boolean acrossX = side.getModX() != 0;
                if (side == front || p[acrossX ? 2 : 3] >= maxSpan) {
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
        // Smaller than any other, to fill a corner of the quarter
        if (d == District.COMMONER && small) {
            min = 6;
        }
        else if (d == District.SLUM && small) {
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
        int most = d == District.MERCHANT || d == District.COMMONER || d == District.SLUM ? 8 : 12;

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

    // Cheapest way from every open column to a street, as the column to step to next
    private void wear(int u, int v, int wide) {
        for (int a = u - (wide - 1) / 2; a <= u + wide / 2; a++) {
            for (int b = v - (wide - 1) / 2; b <= v + wide / 2; b++) {
                if (inGrid(a, b) && cells[at(a, b)] == OPEN) {
                    cells[at(a, b)] = STREET;
                }
            }
        }
    }

    // Paves from each door to the street, and marks the public squares
    private void lanes(List<int[]> placed, Random rand) {
        for (int[] p : placed) {
            int u = p[0], v = p[1], sizeU = p[2], sizeV = p[3];
            District d = shape.districts[p[4]];
            BlockFace front = SIDES[p[5]];

            boolean square = d.squares > 0 && rand.nextInt(d.squares) == 0;
            int raise = !square && (d == District.SAMURAI || d == District.MERCHANT)
                        && rand.nextInt(100) < 35 ? 1 : 0;
            if (square) {
                for (int a = u; a < u + sizeU; a++) {
                    for (int b = v; b < v + sizeV; b++) {
                        set(a, b, SQUARE);
                    }
                }
            }
            plots.add(new Plot(u, v, sizeU, sizeV, d, front, square, raise));
        }
    }

    // A doorstep along the front, joined to the street
    private void doorstep(int u, int v, int sizeU, int sizeV, BlockFace front, int gap, District d) {
        if (gap <= 1) {
            return;
        }
        int across = front.getModX() == 0 ? sizeU : sizeV;
        if (d != District.COMMONER && d != District.SLUM) {
            apron(u, v, sizeU, sizeV, front, 1);
        }
        if (d == District.COMMONER || d == District.SLUM) {
            // One narrow way in is all a row house or shanty gets
            link(u, v, sizeU, sizeV, front, across / 2, 1);
            return;
        }
        // From both ends too, so that the doorstep leads somewhere
        for (int t : new int[] {0, across / 2, across - 1}) {
            link(u, v, sizeU, sizeV, front, t, d == District.SAMURAI ? 3 : 2);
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
                if (type == STREET || type == BRIDGE || type == MOAT_BRIDGE || type == WALL && isGate(a, b)) {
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
        // Where the avenues pass through
        return along <= shape.districts[k].avenue;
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
        return type == OPEN || type == PLOT || type == SQUARE || type == WALL || type == RAMPART || type == MOAT;
    }
}

package org.terraform.structure.chinacity;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.BubbleColumn;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.block.data.type.Lantern;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.coregen.YellowRiver;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Pairs of bubble column shafts joining a city to the cave city beneath it. There
 * is at least one pair for every district of both cities. Where a district above
 * lies beyond the cave city, the shafts end in a chamber with a passage leading
 * in to it. Positions follow only from the two layouts.
 */
public final class CityElevators {
    // Shafts stand this far either side of the middle of the pavilion
    public static final int SHAFT_OFFSET = 2;
    private static final int SPACING = 40, TRIES = 20000, LONGEST_PASSAGE = 1200;
    // Lattice of the pillars holding up the cavern roof
    private static final int PILLARS = 36;
    // Blocks of a district to each pair, and how far apart the extra ones keep
    private static final int AREA_EACH = 40000, EXTRA_SPACING = 110, EXTRA_PASSAGE = 350;

    /**
     * One end of a pair: where its floor is, which way its shafts open, how far
     * the way out runs, and whether it is a closed chamber outside the cave city
     */
    public record End(District district, int floor, int dir, int path, boolean chamber) {
        public int half() {
            return switch (district) {
                case SLUM, OUTSKIRTS -> 4;
                case MIDDLE, RICH -> 5;
                case PALACE, INNER_PALACE -> 6;
            };
        }
    }

    /**
     * @param alongX whether the two shafts stand side by side along x
     */
    public record Elevator(int x, int z, boolean alongX, End top, End bottom) {
        // How far either side of the middle the shafts stand: closer together indoors
        int offset() {
            return top.path == 0 ? 1 : SHAFT_OFFSET;
        }

        // From across (towards the down shaft) and forward (out of the openings)
        public int worldX(End end, int across, int forward) {
            return alongX ? x + across : x + end.dir * forward;
        }

        public int worldZ(End end, int across, int forward) {
            return alongX ? z + end.dir * forward : z + across;
        }

        // {minX, minZ, maxX, maxZ} of an end with its way out
        int[] bounds(End end) {
            int h = end.half() + 1;
            int ax = worldX(end, -h, -h), az = worldZ(end, -h, -h);
            int bx = worldX(end, h, Math.max(h, end.path)), bz = worldZ(end, h, Math.max(h, end.path));
            return new int[] {Math.min(ax, bx), Math.min(az, bz), Math.max(ax, bx), Math.max(az, bz)};
        }
    }

    record Plan(List<Elevator> elevators, List<CityLayout.Plot> surfaceGone, List<CityLayout.Plot> caveGone) {
        static final Plan NONE = new Plan(List.of(), List.of(), List.of());
    }

    private CityElevators() {
    }

    static @NotNull Plan plan(@NotNull TerraformWorld tw, ChinaCity.@NotNull Site site,
                              ChinaCaveCity.@NotNull CaveSite cave, @NotNull CityLayout above,
                              @NotNull CityLayout below)
    {
        Plan out = new Plan(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        Random rand = new Random(ChinaCity.mix(tw.getSeed() ^ 0x4C494654L, site.x, site.z));
        throne(tw, site, cave, above, below, out);
        for (District d : site.shape.districts) {
            if (out.elevators.stream().noneMatch(e -> e.top.district == d)) {
                search(tw, site, cave, above, below, out, rand, d, true);
            }
        }
        for (District d : cave.shape.districts) {
            if (out.elevators.stream().noneMatch(e -> !e.bottom.chamber && e.bottom.district == d)) {
                search(tw, site, cave, above, below, out, rand, d, false);
            }
        }
        more(tw, site, cave, above, below, out, rand);
        return out;
    }

    // With every district seen to, the big ones get more by their size
    private static void more(TerraformWorld tw, ChinaCity.Site site, ChinaCaveCity.CaveSite cave,
                             CityLayout above, CityLayout below, Plan out, Random rand)
    {
        int radius = site.shape.radius();
        int[] wanted = new int[District.values().length];
        // A rough measure of each district's size is enough
        int step = 8;
        for (int u = -radius; u <= radius; u += step) {
            for (int v = -radius; v <= radius; v += step) {
                District d = site.district(u, v);
                if (d != null) {
                    wanted[d.ordinal()] += step * step;
                }
            }
        }
        int missing = 0;
        for (District d : District.values()) {
            int had = (int) out.elevators.stream().filter(e -> e.top.district == d).count();
            wanted[d.ordinal()] = Math.max(0, Math.round(wanted[d.ordinal()] / (float) AREA_EACH) - had);
            missing += wanted[d.ordinal()];
        }
        for (int i = 0; i < TRIES && missing > 0; i++) {
            int u = rand.nextInt(2 * radius + 1) - radius;
            int v = rand.nextInt(2 * radius + 1) - radius;
            District d = site.district(u, v);
            if (d == null || wanted[d.ordinal()] == 0 || out.elevators.stream().anyMatch(e ->
                    Math.max(Math.abs(e.x - site.x - u), Math.abs(e.z - site.z - v)) < EXTRA_SPACING))
            {
                continue;
            }
            if (attempt(tw, site, cave, above, below, out, u, v, rand.nextBoolean(), EXTRA_PASSAGE)) {
                wanted[d.ordinal()]--;
                missing--;
            }
        }
    }

    // One pair in the study of the emperor's hall, sharing a wall to fit. The inner palaces
    // stand one above the other and face the same way, so where there are two the
    // shafts run from hall to hall. An end with no way out is one that is indoors.
    private static void throne(TerraformWorld tw, ChinaCity.Site site, ChinaCaveCity.CaveSite cave,
                               CityLayout above, CityLayout below, Plan out)
    {
        CityLayout.Plot palace = innerPalace(above);
        if (palace == null) {
            return;
        }
        // The compound is set four blocks in from the edge of the plot for the moat,
        // and the floor of the hall is three above the ground
        int u = palace.minU() + 4 + (palace.sizeU() - 9) / 2 + 8;
        int v = palace.minV() + 21;
        End top = new End(palace.district(), site.plotBase(tw, palace) + palace.raise() + 3, 1, 0, false);
        CityLayout.Plot under = innerPalace(below);
        if (under != null && under.minU() == palace.minU() && under.minV() == palace.minV()
            && under.sizeU() == palace.sizeU() && under.sizeV() == palace.sizeV())
        {
            out.elevators.add(new Elevator(site.x + u, site.z + v, true, top,
                    new End(under.district(), cave.floorY + under.raise() + 3, 1, 0, false)));
            return;
        }
        District d = cave.district(u, v);
        if (d == null) {
            return;
        }
        // A poorer city below gets a landing in place of whatever stands there
        End landing = new End(d, cave.floorY, 1, 0, false);
        landing = new End(d, cave.floorY, 1, landing.half() + 2, false);
        Elevator e = new Elevator(site.x + u, site.z + v, true, top, landing);
        out.elevators.add(e);
        int[] b = e.bounds(landing);
        for (CityLayout.Plot p : below.plots) {
            if (cave.x + p.minU() <= b[2] && cave.x + p.minU() + p.sizeU() > b[0]
                && cave.z + p.minV() <= b[3] && cave.z + p.minV() + p.sizeV() > b[1])
            {
                out.caveGone.add(p);
            }
        }
    }

    private static @Nullable CityLayout.Plot innerPalace(CityLayout layout) {
        for (CityLayout.Plot p : layout.plots) {
            if (p.district() == District.INNER_PALACE && p.ward() == null && p.sizeU() >= 96 && p.sizeV() >= 96) {
                return p;
            }
        }
        return null;
    }

    private static void search(TerraformWorld tw, ChinaCity.Site site, ChinaCaveCity.CaveSite cave,
                               CityLayout above, CityLayout below, Plan out, Random rand, District want,
                               boolean surface)
    {
        CityShape shape = surface ? site.shape : cave.shape;
        int radius = shape.radius();
        for (int i = 0; i < TRIES; i++) {
            int u = rand.nextInt(2 * radius + 1) - radius;
            int v = rand.nextInt(2 * radius + 1) - radius;
            int k = shape.index(u, v);
            if (k < 0 || shape.districts[k] != want || site.district(u, v) == null) {
                continue;
            }
            // Further apart for choice, but closer rather than none at all
            int apart = i < TRIES / 2 ? SPACING : 16;
            if (out.elevators.stream().anyMatch(e -> Math.max(Math.abs(e.x - site.x - u),
                    Math.abs(e.z - site.z - v)) < apart))
            {
                continue;
            }
            if (attempt(tw, site, cave, above, below, out, u, v, rand.nextBoolean(), LONGEST_PASSAGE)) {
                return;
            }
        }
        TerraformGeneratorPlugin.logger.info("No room for a " + (surface ? "surface " : "cave ") + want
                                             + " elevator in the city at " + site.x + "," + site.z);
    }

    private static boolean attempt(TerraformWorld tw, ChinaCity.Site site, ChinaCaveCity.CaveSite cave,
                                   CityLayout above, CityLayout below, Plan out, int u, int v, boolean alongX,
                                   int longest)
    {
        District top = site.district(u, v);
        District under = cave.district(u, v);
        boolean chamber = under == null;
        int dirBelow = 0;
        if (chamber) {
            // The passage runs in along the longer leg, so the shafts stand across it
            alongX = Math.abs(u) < Math.abs(v);
            dirBelow = (alongX ? v : u) > 0 ? -1 : 1;
        }
        int halfTop = new End(top, 0, 1, 0, false).half();
        int halfBelow = new End(chamber ? top : under, 0, 1, 0, false).half();
        if (!clear(above, site.shape, u, v, halfTop)
            || site.river && YellowRiver.getDistanceToEdge(tw, site.x + u, site.z + v) < halfTop + 14)
        {
            return false;
        }
        List<CityLayout.Plot> goneTop = new ArrayList<>();
        List<CityLayout.Plot> goneBelow = new ArrayList<>();
        if (!gather(above, u - halfTop, v - halfTop, u + halfTop, v + halfTop, goneTop)) {
            return false;
        }
        int dirTop = 0, pathTop = 0;
        for (int dir : new int[] {1, -1}) {
            List<CityLayout.Plot> gone = new ArrayList<>();
            int path = way(above, site.shape, u, v, alongX, dir, halfTop, gone, false);
            if (path > 0) {
                dirTop = dir;
                pathTop = path;
                goneTop.addAll(gone);
                break;
            }
        }
        if (dirTop == 0) {
            return false;
        }
        int endU = alongX ? u : u + dirTop * pathTop;
        int endV = alongX ? v + dirTop * pathTop : v;
        int ground = site.groundAt(tw, site.x + endU, site.z + endV);
        for (int a = -halfTop; a <= halfTop; a += halfTop) {
            for (int b = -halfTop; b <= halfTop; b += halfTop) {
                if (Math.abs(site.groundAt(tw, site.x + u + a, site.z + v + b) - ground) > 4) {
                    return false;
                }
            }
        }

        int pathBelow;
        if (chamber) {
            // Wholly outside the cave city, or it would stand half in it
            for (int a = -halfBelow - 1; a <= halfBelow + 1; a++) {
                for (int b = -halfBelow - 1; b <= halfBelow + 1; b++) {
                    if (cave.district(u + a, v + b) != null) {
                        return false;
                    }
                }
            }
            pathBelow = halfBelow + 1;
            while (pathBelow < longest && cave.district(alongX ? u : u + dirBelow * pathBelow,
                    alongX ? v + dirBelow * pathBelow : v) == null)
            {
                pathBelow++;
            }
            if (pathBelow >= longest) {
                return false;
            }
            pathBelow += 4;
            // Anything standing where the passage comes out
            int near = dirBelow * (pathBelow - 8), far = dirBelow * pathBelow;
            int a0 = alongX ? u - 2 : u + near, a1 = alongX ? u + 2 : u + far;
            int b0 = alongX ? v + near : v - 2, b1 = alongX ? v + far : v + 2;
            if (!gather(below, Math.min(a0, a1), Math.min(b0, b1), Math.max(a0, a1), Math.max(b0, b1), goneBelow)) {
                return false;
            }
        }
        else {
            if (!clear(below, cave.shape, u, v, halfBelow) || nearPillar(u, v, halfBelow + 2)
                || !gather(below, u - halfBelow, v - halfBelow, u + halfBelow, v + halfBelow, goneBelow))
            {
                return false;
            }
            for (int a = -halfBelow; a <= halfBelow; a += halfBelow) {
                for (int b = -halfBelow; b <= halfBelow; b += halfBelow) {
                    if (cave.ceilY(tw, cave.x + u + a, cave.z + v + b) < cave.floorY + 12) {
                        return false;
                    }
                }
            }
            pathBelow = 0;
            for (int dir : new int[] {1, -1}) {
                List<CityLayout.Plot> gone = new ArrayList<>();
                int path = way(below, cave.shape, u, v, alongX, dir, halfBelow, gone, true);
                if (path > 0) {
                    dirBelow = dir;
                    pathBelow = path;
                    goneBelow.addAll(gone);
                    break;
                }
            }
            if (pathBelow == 0) {
                return false;
            }
        }

        Elevator e = new Elevator(site.x + u, site.z + v, alongX,
                new End(top, ground, dirTop, pathTop, false),
                new End(chamber ? top : under, cave.floorY, dirBelow, pathBelow, chamber));
        // No passage or way out may run through another pair's shafts
        for (Elevator other : out.elevators) {
            if (crosses(e.bounds(e.bottom), other) || crosses(other.bounds(other.bottom), e)
                || crosses(e.bounds(e.top), other) || crosses(other.bounds(other.top), e))
            {
                return false;
            }
        }
        out.elevators.add(e);
        out.surfaceGone.addAll(goneTop);
        out.caveGone.addAll(goneBelow);
        return true;
    }

    private static boolean crosses(int[] b, Elevator e) {
        return b[0] <= e.x + 4 && b[2] >= e.x - 4 && b[1] <= e.z + 4 && b[3] >= e.z - 4;
    }

    private static boolean nearPillar(int u, int v, int within) {
        int a = Math.floorDiv(u + PILLARS / 2, PILLARS) * PILLARS;
        int b = Math.floorDiv(v + PILLARS / 2, PILLARS) * PILLARS;
        return (a != 0 || b != 0) && Math.abs(u - a) <= within && Math.abs(v - b) <= within;
    }

    // Open ground or houses under the pavilion, with no wall or water close by
    private static boolean clear(CityLayout layout, CityShape shape, int u, int v, int half) {
        int out = half + 3;
        for (int a = -out; a <= out; a++) {
            for (int b = -out; b <= out; b++) {
                byte cell = layout.cell(u + a, v + b);
                if (cell == CityLayout.WALL || cell == CityLayout.WATER || cell == CityLayout.BRIDGE) {
                    return false;
                }
                if (Math.abs(a) <= half && Math.abs(b) <= half
                    && (shape.index(u + a, v + b) < 0 || cell == CityLayout.STREET || cell == CityLayout.EDGE
                        || cell == CityLayout.AVENUE))
                {
                    return false;
                }
            }
        }
        return true;
    }

    // Collects the plots that have to go. Compounds and wards are never taken.
    private static boolean gather(CityLayout layout, int minU, int minV, int maxU, int maxV,
                                  List<CityLayout.Plot> gone)
    {
        for (CityLayout.Plot p : layout.plots) {
            if (p.minU() <= maxU && p.minU() + p.sizeU() > minU && p.minV() <= maxV
                && p.minV() + p.sizeV() > minV)
            {
                if (p.ward() != null || p.district() == District.PALACE || p.district() == District.INNER_PALACE) {
                    return false;
                }
                gone.add(p);
            }
        }
        return true;
    }

    // How far forward the nearest street is, or 0 if the way to it is barred
    private static int way(CityLayout layout, CityShape shape, int u, int v, boolean alongX, int dir, int half,
                           List<CityLayout.Plot> gone, boolean pillars)
    {
        for (int f = half + 1; f <= half + 40; f++) {
            for (int r = -2; r <= 2; r++) {
                int a = alongX ? u + r : u + dir * f;
                int b = alongX ? v + dir * f : v + r;
                byte cell = layout.cell(a, b);
                if (shape.index(a, b) < 0 || cell == CityLayout.WALL || cell == CityLayout.WATER
                    || cell == CityLayout.BRIDGE || pillars && nearPillar(a, b, 1))
                {
                    return 0;
                }
            }
            byte middle = layout.cell(alongX ? u : u + dir * f, alongX ? v + dir * f : v);
            if (middle == CityLayout.STREET || middle == CityLayout.EDGE || middle == CityLayout.AVENUE) {
                int from = half + 1;
                int a0 = alongX ? u - 2 : u + dir * from, a1 = alongX ? u + 2 : u + dir * f;
                int b0 = alongX ? v + dir * from : v - 2, b1 = alongX ? v + dir * f : v + 2;
                return gather(layout, Math.min(a0, a1), Math.min(b0, b1), Math.max(a0, a1), Math.max(b0, b1), gone)
                       ? f : 0;
            }
        }
        return 0;
    }

    /**
     * Builds whatever part of the elevators falls in this chunk. To run after both
     * cities, so that nothing of theirs is left in a shaft.
     */
    public static void build(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data) {
        int startX = data.getChunkX() << 4;
        int startZ = data.getChunkZ() << 4;
        ChinaCity.Site site = ChinaCity.siteNear(tw, startX + 8, startZ + 8, 8);
        if (site == null || ChinaCaveCity.forSite(tw, site) == null) {
            return;
        }
        render(tw, data, site, site.plan(tw).elevators.elevators());
    }

    static void render(TerraformWorld tw, PopulatorDataAbstract data, ChinaCity.Site site, List<Elevator> all) {
        int startX = data.getChunkX() << 4;
        int startZ = data.getChunkZ() << 4;
        Writer w = new Writer(tw, data, startX, startZ);
        // All the rock round the passages first, so that one never blocks another
        for (Elevator e : all) {
            if (e.bottom.chamber && w.touches(e.bounds(e.bottom))) {
                w.chamberShell(e);
            }
        }
        for (Elevator e : all) {
            if (e.bottom.chamber && w.touches(e.bounds(e.bottom))) {
                w.passage(e);
            }
        }
        for (Elevator e : all) {
            // Indoors, the hall is the entrance
            if (e.top.path > 0 && w.touches(e.bounds(e.top))) {
                w.pavilion(e, e.top, site);
            }
            if (e.bottom.path > 0 && w.touches(e.bounds(e.bottom))) {
                w.pavilion(e, e.bottom, null);
            }
            if (w.touches(new int[] {e.x - 3, e.z - 3, e.x + 3, e.z + 3})) {
                w.shaft(e, -e.offset(), false);
                w.shaft(e, e.offset(), true);
            }
        }
    }

    private record Style(Material floor, Material border, Material frame, Material post, Material roof,
                         Material eave, Material sign)
    {
        static Style of(District d, boolean below) {
            return switch (d) {
                case SLUM, OUTSKIRTS -> new Style(below ? Material.COBBLED_DEEPSLATE : Material.PACKED_MUD,
                        below ? Material.COBBLESTONE : Material.COARSE_DIRT,
                        below ? Material.COBBLED_DEEPSLATE : Material.STRIPPED_SPRUCE_LOG, Material.SPRUCE_FENCE,
                        Material.SPRUCE_PLANKS, Material.SPRUCE_SLAB, Material.SPRUCE_WALL_SIGN);
                case MIDDLE -> new Style(below ? Material.DEEPSLATE_BRICKS : Material.STONE_BRICKS,
                        Material.COBBLESTONE, below ? Material.DEEPSLATE_BRICKS : Material.STRIPPED_DARK_OAK_LOG,
                        Material.STRIPPED_SPRUCE_LOG, Material.DEEPSLATE_TILES, Material.DEEPSLATE_TILE_SLAB,
                        Material.DARK_OAK_WALL_SIGN);
                case RICH -> new Style(below ? Material.POLISHED_DEEPSLATE : Material.POLISHED_ANDESITE,
                        below ? Material.DEEPSLATE_TILES : Material.STONE_BRICKS, Material.STRIPPED_MANGROVE_LOG,
                        Material.STRIPPED_MANGROVE_LOG, Material.DARK_PRISMARINE, Material.DARK_PRISMARINE_SLAB,
                        Material.MANGROVE_WALL_SIGN);
                case PALACE, INNER_PALACE -> new Style(below ? Material.POLISHED_DEEPSLATE : Material.POLISHED_DIORITE,
                        Material.CHISELED_STONE_BRICKS, Material.STRIPPED_CRIMSON_STEM, Material.STRIPPED_CRIMSON_STEM,
                        Material.BAMBOO_MOSAIC, Material.BAMBOO_MOSAIC_SLAB, Material.CRIMSON_WALL_SIGN);
            };
        }
    }

    private record Writer(TerraformWorld tw, PopulatorDataAbstract data, int startX, int startZ) {
        boolean touches(int[] b) {
            return b[0] <= startX + 15 && b[2] >= startX && b[1] <= startZ + 15 && b[3] >= startZ;
        }

        boolean here(int x, int z) {
            return x >= startX && x < startX + 16 && z >= startZ && z < startZ + 16;
        }

        void set(int x, int y, int z, Material type) {
            if (here(x, z)) {
                data.setType(x, y, z, type);
            }
        }

        void put(Elevator e, End end, int r, int y, int f, Material type) {
            set(e.worldX(end, r, f), y, e.worldZ(end, r, f), type);
        }

        void hang(Elevator e, End end, int r, int y, int f, Material type) {
            int x = e.worldX(end, r, f), z = e.worldZ(end, r, f);
            if (here(x, z)) {
                Lantern lantern = (Lantern) Bukkit.createBlockData(type);
                lantern.setHanging(true);
                data.setBlockData(x, y, z, lantern);
            }
        }

        void chamberShell(Elevator e) {
            End end = e.bottom;
            int h = end.half() + 1, y = end.floor;
            for (int r = -h; r <= h; r++) {
                for (int f = -h; f <= h; f++) {
                    boolean edge = Math.abs(r) == h || Math.abs(f) == h;
                    for (int up = -1; up <= 10; up++) {
                        put(e, end, r, y + up, f,
                                edge || up <= 0 || up == 10 ? Material.DEEPSLATE_BRICKS : Material.AIR);
                    }
                }
            }
            for (int f = h + 1; f <= end.path - 4; f++) {
                for (int r = -2; r <= 2; r++) {
                    for (int up = -1; up <= 4; up++) {
                        put(e, end, r, y + up, f, Material.DEEPSLATE_BRICKS);
                    }
                }
            }
        }

        void passage(Elevator e) {
            End end = e.bottom;
            int y = end.floor;
            for (int f = end.half(); f <= end.path; f++) {
                for (int r = -1; r <= 1; r++) {
                    put(e, end, r, y, f, Material.POLISHED_DEEPSLATE);
                    for (int up = 1; up <= 3; up++) {
                        put(e, end, r, y + up, f, Material.AIR);
                    }
                }
                if (f % 6 == 0 && f <= end.path - 5) {
                    put(e, end, 0, y + 4, f, Material.SEA_LANTERN);
                }
            }
        }

        // The entrance building or landing, and the way out to the street
        void pavilion(Elevator e, End end, @Nullable ChinaCity.Site site) {
            boolean below = site == null;
            Style style = Style.of(end.district, below);
            int h = end.half(), y = end.floor;
            boolean poor = end.district == District.SLUM || end.district == District.OUTSKIRTS;
            boolean grand = end.district == District.PALACE || end.district == District.INNER_PALACE;
            for (int r = -h; r <= h; r++) {
                for (int f = -h; f <= h; f++) {
                    int x = e.worldX(end, r, f), z = e.worldZ(end, r, f);
                    if (!here(x, z)) {
                        continue;
                    }
                    if (!below) {
                        for (int low = Math.min(y - 1, site.groundAt(tw, x, z)); low < y; low++) {
                            data.setType(x, low, z, style.border);
                        }
                    }
                    boolean rim = Math.abs(r) == h || Math.abs(f) == h;
                    boolean check = grand && Math.floorMod(x + z, 2) == 0;
                    data.setType(x, y, z, rim ? style.border : check ? Material.POLISHED_ANDESITE : style.floor);
                    for (int up = 1; up <= (below ? 9 : 30); up++) {
                        data.setType(x, y + up, z, Material.AIR);
                    }
                }
            }
            // The roof steps up from the eaves, and a poor one has holes in it
            int rise = poor ? 1 : grand ? 3 : 2;
            for (int r = -h; r <= h; r++) {
                for (int f = -h; f <= h; f++) {
                    int in = h - Math.max(Math.abs(r), Math.abs(f));
                    if (poor && Math.floorMod(ChinaCity.mix(tw.getSeed() + y, e.x + r, e.z + f), 7L) == 0) {
                        continue;
                    }
                    put(e, end, r, y + 5 + Math.min(in, rise), f, in == 0 ? style.eave : style.roof);
                }
            }
            for (int r : new int[] {-h, h}) {
                for (int f : new int[] {-h, h}) {
                    for (int up = 1; up <= 4; up++) {
                        put(e, end, r, y + up, f, style.post);
                    }
                    if (grand) {
                        put(e, end, r, y + 6, f, style.eave);
                        put(e, end, r, y + 1, f, Material.CHISELED_STONE_BRICKS);
                    }
                }
                if (end.district == District.RICH || grand) {
                    for (int up = 1; up <= 4; up++) {
                        put(e, end, r, y + up, 0, style.post);
                    }
                }
                if (!poor) {
                    hang(e, end, r < 0 ? r + 1 : r - 1, y + 4, -h, Material.LANTERN);
                    hang(e, end, r < 0 ? r + 1 : r - 1, y + 4, h, Material.LANTERN);
                }
            }
            if (poor) {
                put(e, end, -h + 1, y + 1, -h + 1, Material.BARREL);
                put(e, end, h - 1, y + 1, -h + 1, Material.COMPOSTER);
            }
            if (grand) {
                put(e, end, 0, y + 6 + rise, 0, Material.END_ROD);
            }
            if (end.chamber) {
                return;
            }
            for (int f = h + 1; f <= end.path; f++) {
                for (int r = -2; r <= 2; r++) {
                    int x = e.worldX(end, r, f), z = e.worldZ(end, r, f);
                    if (!here(x, z)) {
                        continue;
                    }
                    int floor = below ? y : site.groundAt(tw, x, z);
                    data.setType(x, floor, z, Math.abs(r) == 2 ? style.border : style.floor);
                    for (int h2 = floor + 1; h2 <= Math.max(floor, y) + 3; h2++) {
                        data.setType(x, h2, z, Material.AIR);
                    }
                }
            }
        }

        // Soul sand lifts and magma drags down. Signs hold the water back from the
        // openings, and every block of water is bubble column, so nobody drowns.
        void shaft(Elevator e, int across, boolean down) {
            int from = e.bottom.floor, to = e.top.floor;
            Style low = Style.of(e.bottom.district, true);
            Style high = Style.of(e.top.district, false);
            Material glass = down ? Material.RED_STAINED_GLASS : Material.LIGHT_BLUE_STAINED_GLASS;
            BubbleColumn water = (BubbleColumn) Bukkit.createBlockData(Material.BUBBLE_COLUMN);
            water.setDrag(down);
            int sx = e.alongX ? e.x + across : e.x;
            int sz = e.alongX ? e.z : e.z + across;
            for (int y = from - 1; y <= to + 3; y++) {
                Style style = y > to - 6 ? high : low;
                for (int a = -1; a <= 1; a++) {
                    for (int b = -1; b <= 1; b++) {
                        boolean corner = a != 0 && b != 0;
                        Material type = corner || y <= from || y == to || y == to + 3 ? style.frame : glass;
                        if (a != 0 || b != 0) {
                            set(sx + a, y, sz + b, type);
                        }
                    }
                }
                if (y == from - 1) {
                    // Marks the magma below a down shaft as one that does no harm
                    set(sx, y, sz, Material.CRYING_OBSIDIAN);
                }
                else if (y == from) {
                    set(sx, y, sz, down ? Material.MAGMA_BLOCK : Material.SOUL_SAND);
                }
                else if (y == to + 3) {
                    set(sx, y, sz, style.frame);
                }
                else if (here(sx, sz)) {
                    data.setBlockData(sx, y, sz, water.clone());
                }
            }
            opening(e, e.bottom, across, down, low);
            opening(e, e.top, across, down, high);
        }

        private void opening(Elevator e, End end, int across, boolean down, Style style) {
            int y = end.floor;
            BlockFace side = e.alongX ? BlockFace.EAST : BlockFace.SOUTH;
            int x = e.worldX(end, across, 1), z = e.worldZ(end, across, 1);
            if (here(x, z)) {
                WallSign sign = (WallSign) Bukkit.createBlockData(style.sign);
                sign.setFacing(side);
                data.setBlockData(x, y + 1, z, sign.clone());
                data.setBlockData(x, y + 2, z, sign.clone());
            }
            // Blue marks the way up and red the way down
            put(e, end, across, y, 2, down ? Material.RED_TERRACOTTA : Material.BLUE_TERRACOTTA);
            put(e, end, across, y + 1, 2, Material.AIR);
            put(e, end, across, y + 2, 2, Material.AIR);
            put(e, end, across, y + 4, 2, style.frame);
            hang(e, end, across, y + 3, 2, down ? Material.LANTERN : Material.SOUL_LANTERN);
        }
    }
}

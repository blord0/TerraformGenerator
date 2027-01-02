package org.terraform.structure.chinacity;

import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeSection;
import org.terraform.biome.BiomeType;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.YellowRiver;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.utils.datastructs.ConcurrentLRUCache;
import org.terraform.utils.version.Version;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Where the cities are. The world is split into square cells, each with at most
 * one city, which keeps clear of the cell's edges. A city is a set of nested
 * squares around one centre, so the districts are ringed in order by
 * construction. Everything here follows from the world seed and the config.
 */
public final class ChinaCity {
    // Blocks outside the wall over which the ground goes back to normal
    public static final int MARGIN = 96;
    private static final int RIVER_DETOUR = 10000;
    // Half widths of the inner and outer palace of the largest tier
    private static final int INNER_HALF = 96;
    private static final int PALACE_HALF = 250;
    private static final int CANDIDATES = 24;
    private static final int SAMPLE_STEP = 96;
    private static final long SALT = 0x43495459L;
    private static final long HILL_SALT = 0x48494C4CL;

    private static final ConcurrentLRUCache<Key, Holder> SITES =
            new ConcurrentLRUCache<>("CHINA_CITY_SITES", 256, k -> new Holder(findSite(k.tw(), k.cellX(), k.cellZ())));
    private static final ConcurrentLRUCache<PlanKey, CityPlan> PLANS =
            new ConcurrentLRUCache<>("CHINA_CITY_PLANS", 6, k -> new CityPlan(k.tw(), k.site()));
    private static volatile int cachedSpacing = -1;

    private record Key(TerraformWorld tw, int spacing, int cellX, int cellZ) {
    }

    private record PlanKey(TerraformWorld tw, Site site) {
    }

    private record Holder(@Nullable Site site) {
    }

    private ChinaCity() {
    }

    public static final class Site {
        public final int x;
        public final int z;
        public final int ground;
        // Where the walls and avenues run
        final CityShape shape;
        // Where the slum is on fire: {u, v, radius, two phases of its ragged edge}
        private volatile double[][] fires;
        // Whether the Yellow River runs through it
        public final boolean river;
        // Optional gentle hill relief across the city
        final @Nullable CityHills hills;

        Site(int x, int z, int ground, CityShape shape, boolean river, @Nullable CityHills hills) {
            this.river = river;
            this.x = x;
            this.z = z;
            this.ground = ground;
            this.shape = shape;
            this.hills = hills;
        }

        public boolean hilly() {
            return hills != null;
        }

        public double heightAt(@NotNull TerraformWorld tw, int wx, int wz) {
            if (hills == null) {
                return ground;
            }
            double riverDist = river ? YellowRiver.getDistanceToEdge(tw, wx, wz) : Double.POSITIVE_INFINITY;
            return heightAt(wx, wz, riverDist);
        }

        double heightAt(int wx, int wz, double riverDist) {
            if (hills == null) {
                return ground;
            }
            return ground + hills.offset(wx - this.x, wz - this.z, riverDist);
        }

        public int groundAt(@NotNull TerraformWorld tw, int wx, int wz) {
            return hills == null ? ground : (int) heightAt(tw, wx, wz);
        }

        int plotBase(@NotNull TerraformWorld tw, @NotNull CityLayout.Plot plot) {
            if (hills == null) {
                return ground;
            }
            int minX = x + plot.minU();
            int minZ = z + plot.minV();
            BlockFace front = plot.front();
            int doorX = front.getModX() > 0 ? minX + plot.sizeU() - 1
                    : front.getModX() < 0 ? minX : minX + plot.sizeU() / 2;
            int doorZ = front.getModZ() > 0 ? minZ + plot.sizeV() - 1
                    : front.getModZ() < 0 ? minZ : minZ + plot.sizeV() / 2;
            return groundAt(tw, doorX, doorZ);
        }

        /**
         * @return true, for four cities in five, if the mandate of heaven is
         * lost here, and there is no gold left in the city
         */
        public boolean mandateLost(@NotNull TerraformWorld tw) {
            return Math.floorMod(mix(tw.getSeed() ^ 0x4D414E44L, x, z), 5) != 0;
        }

        /**
         * @return true for half of the cities that have lost the mandate
         */
        public boolean burning(@NotNull TerraformWorld tw) {
            return mandateLost(tw) && Math.floorMod(mix(tw.getSeed() ^ 0x46495245L, x, z), 2) == 0;
        }

        /**
         * @return true if this offset from the centre is in a burning part of the slum
         */
        public boolean onFire(@NotNull TerraformWorld tw, int u, int v) {
            if (!burning(tw) || district(u, v) != District.SLUM) {
                return false;
            }
            double[][] patches = fires;
            if (patches == null) {
                patches = kindle(tw);
                fires = patches;
            }
            for (double[] f : patches) {
                double a = u - f[0], b = v - f[1];
                double distance = Math.sqrt(a * a + b * b);
                if (distance > f[2] * 1.5) {
                    continue;
                }
                double angle = Math.atan2(b, a);
                if (distance <= f[2] * (1 + 0.3 * Math.sin(3 * angle + f[3]) + 0.2 * Math.sin(7 * angle + f[4]))) {
                    return true;
                }
            }
            return false;
        }

        private double[][] kindle(TerraformWorld tw) {
            Random rand = new Random(mix(tw.getSeed() ^ 0x454D4245L, x, z));
            int slum = Arrays.asList(shape.districts).indexOf(District.SLUM);
            double[][] out = new double[3 + rand.nextInt(4)][];
            for (int i = 0; i < out.length; i++) {
                double angle = rand.nextDouble() * Math.PI * 2;
                double across = Math.cos(angle), down = Math.sin(angle);
                // Offsets are measured square, as the rings are
                double square = Math.max(Math.abs(across), Math.abs(down));
                int u = (int) (across / square * 100), v = (int) (down / square * 100);
                double inner = slum > 0 ? shape.reach(slum - 1, u, v) : 0;
                double out1 = shape.reach(slum, u, v);
                double at = inner + (out1 - inner) * (0.2 + 0.6 * rand.nextDouble());
                out[i] = new double[] {across / square * at, down / square * at, 24 + rand.nextInt(28),
                        rand.nextDouble() * 7, rand.nextDouble() * 7};
            }
            return out;
        }

        /**
         * @return a distance from the centre that the walls stay within
         */
        public int radius() {
            return shape.radius();
        }

        /**
         * @return the economic tier of this city: 0=SLUM, 1=MIDDLE, 2=RICH, 3=PALACE
         */
        public boolean hasPortal(@NotNull TerraformWorld tw) {
            return tier() == 3 && !mandateLost(tw)
                   && Math.floorMod(mix(tw.getSeed() ^ 0x474F4C44L, x, z), 5L) == 0;
        }

        public int tier() {
            return switch (shape.districts[0]) {
                case INNER_PALACE, PALACE -> 3;
                case RICH -> 2;
                case MIDDLE -> 1;
                case SLUM, OUTSKIRTS -> 0;
            };
        }

        /**
         * @return the district at this offset from the centre, or null outside the walls
         */
        public @Nullable District district(int u, int v) {
            int k = shape.index(u, v);
            return k < 0 ? null : shape.districts[k];
        }

        @NotNull CityPlan plan(@NotNull TerraformWorld tw) {
            return PLANS.get(new PlanKey(tw, this));
        }
    }

    public static boolean isEnabled() {
        // Needs mud, mangrove and cherry blocks
        return Version.VERSION.isAtLeast(Version.v1_20)
               && TConfig.c.BIOME_CHINACITY_CELLSIZE > 0
               && TConfig.c.BIOME_CHINACITY_FREQUENCY > 0
               // Asked for every block while carving, so nothing is allocated here
               && (TConfig.c.BIOME_CHINACITY_WEIGHT_SLUM > 0 || TConfig.c.BIOME_CHINACITY_WEIGHT_MIDDLE > 0
                   || TConfig.c.BIOME_CHINACITY_WEIGHT_RICH > 0 || TConfig.c.BIOME_CHINACITY_WEIGHT_PALACE > 0);
    }

    /**
     * @return true if some tier of city with this district can generate
     */
    public static boolean isEnabled(@NotNull District district) {
        if (!isEnabled()) {
            return false;
        }
        int[] weights = weights();
        for (int tier = leastTier(district); tier < weights.length; tier++) {
            if (weights[tier] > 0) {
                return true;
            }
        }
        return false;
    }

    // The smallest tier of city that has this district
    private static int leastTier(@NotNull District district) {
        return switch (district) {
            case INNER_PALACE, PALACE -> 3;
            case RICH -> 2;
            case MIDDLE -> 1;
            case SLUM, OUTSKIRTS -> 0;
        };
    }

    // Slum only, then up to middle, rich and palace cores
    private static int[] weights() {
        return new int[] {
                TConfig.c.BIOME_CHINACITY_WEIGHT_SLUM,
                TConfig.c.BIOME_CHINACITY_WEIGHT_MIDDLE,
                TConfig.c.BIOME_CHINACITY_WEIGHT_RICH,
                TConfig.c.BIOME_CHINACITY_WEIGHT_PALACE
        };
    }

    private static int[] halves(int tier) {
        return halves(tier,
                clamp(TConfig.c.BIOME_CHINACITY_DEPTH_RICH, 100, 220),
                clamp(TConfig.c.BIOME_CHINACITY_DEPTH_MIDDLE, 120, 300),
                clamp(TConfig.c.BIOME_CHINACITY_DEPTH_SLUM, 150, 420),
                clamp(TConfig.c.BIOME_CHINACITY_DEPTH_OUTSKIRTS, 40, 150));
    }

    private static int clamp(int value, int least, int most) {
        return Math.max(least, Math.min(most, value));
    }

    /**
     * @return the average radius of each district of a tier of city, innermost
     * first. A district in the middle of a city is wider than it is as a ring.
     */
    public static int[] halves(int tier, int rich, int middle, int slum, int outskirts) {
        int[] walled = switch (tier) {
            case 0 -> new int[] {slum * 4 / 5};
            case 1 -> new int[] {middle, middle + slum};
            case 2 -> new int[] {rich * 4 / 3, rich * 4 / 3 + middle, rich * 4 / 3 + middle + slum};
            default -> {
                int first = PALACE_HALF + rich;
                yield new int[] {INNER_HALF, PALACE_HALF, first, first + middle, first + middle + slum};
            }
        };
        // And the outskirts around all of it
        int[] half = Arrays.copyOf(walled, walled.length + 1);
        half[walled.length] = half[walled.length - 1] + outskirts;
        return half;
    }

    static District[] districtsOf(int tier) {
        // The palace tier has both palaces
        int first = tier == 3 ? 0 : 4 - tier;
        return Arrays.copyOfRange(District.values(), first, District.values().length);
    }

    private static int spacing() {
        int s = cachedSpacing;
        if (s > 0) {
            return s;
        }
        // With room for the outlines to swell
        int largest = Math.max(CityShape.furthestPossible(halves(3), districtsOf(3)),
                CityShape.furthestPossible(halves(2), districtsOf(2)));
        s = Math.max(TConfig.c.BIOME_CHINACITY_CELLSIZE, 2 * (largest + MARGIN) + 128);
        cachedSpacing = s;
        return s;
    }

    private static @Nullable Site cellSite(@NotNull TerraformWorld tw, int cellX, int cellZ) {
        return SITES.get(new Key(tw, spacing(), cellX, cellZ)).site();
    }

    private static @Nullable Site findSite(@NotNull TerraformWorld tw, int cellX, int cellZ) {
        Random rand = new Random(mix(tw.getSeed() ^ SALT, cellX, cellZ));
        int tier = rollTier(rand);
        if (tier < 0) {
            return null;
        }
        int[] weights = weights();

        int spacing = spacing();
        // A city that doesn't fit is tried as a smaller one
        for (; tier >= 0; tier--) {
            if (weights[tier] <= 0) {
                continue;
            }
            int[] half = halves(tier);
            District[] districts = districtsOf(tier);
            // As far out as the outline can swell
            int radius = CityShape.furthestPossible(half, districts);
            int room = spacing - 2 * (radius + MARGIN);
            // Astride a river for choice, where there is one to be had
            int walls = half[half.length - 2];
            List<int[]> beside = besideRiver(tw, cellX * spacing + radius + MARGIN,
                    cellZ * spacing + radius + MARGIN, room, tier, half);
            Collections.shuffle(beside, rand);
            int tries = Math.min(beside.size(), 4 * CANDIDATES);
            for (int i = 0; i < tries + CANDIDATES; i++) {
                int x, z;
                if (i < tries) {
                    x = beside.get(i)[0];
                    z = beside.get(i)[1];
                }
                else {
                    x = cellX * spacing + radius + MARGIN + rand.nextInt(room);
                    z = cellZ * spacing + radius + MARGIN + rand.nextInt(room);
                }
                // A place picked for its river has to be crossed by it
                if (heartIsDry(tw, x, z, tier, half) && (i >= tries || crossed(tw, x, z, walls, 0))
                    && fits(tw, x, z, radius))
                {
                    CityShape shape = new CityShape(half, districts, mix(tw.getSeed() ^ SALT, x, z));
                    // Anywhere near enough for the flattening to reach
                    boolean river = crossed(tw, x, z, radius + MARGIN, 24);
                    // Low, where there is a river, so the quays aren't cliffs
                    int ground = river ? TerraformGenerator.seaLevel + 4 : groundLevel(tw, x, z, radius);
                    int palace = CityHills.palaceHalf(shape);
                    boolean riverNearPalace = river && palace > 0 && crossed(tw, x, z, palace + 6, 80);
                    CityHills hills = CityHills.maybe(mix(tw.getSeed() ^ HILL_SALT, x, z), shape, riverNearPalace);
                    return new Site(x, z, ground, shape, river, hills);
                }
            }
        }
        return null;
    }

    // How far from the centre the river has to stay: clear of both palaces, or
    // of the middle of a lesser city
    private static int clearance(int tier, int[] half) {
        return tier == 3 ? half[1] + 24 : 48;
    }

    // Places to centre a city so that a river passes between its heart and its edge
    private static List<int[]> besideRiver(TerraformWorld tw, int minX, int minZ, int room, int tier, int[] half) {
        List<int[]> out = new ArrayList<>();
        if (!TConfig.c.HEIGHT_MAP_RIVERS_ENABLED) {
            return out;
        }
        int walls = half[half.length - 2];
        int near = clearance(tier, half) + 80;
        int far = Math.max(near + 1, walls * 3 / 4);
        // A river is felt a long way either side, so a wide grid can't miss one
        for (int px = minX - far; px <= minX + room + far; px += 240) {
            for (int pz = minZ - far; pz <= minZ + room + far; pz += 240) {
                if (YellowRiver.getDistanceToEdge(tw, px, pz) > YellowRiver.REACH) {
                    continue;
                }
                // Which way it runs isn't known, so try every side of it
                for (int side = 0; side < 8; side++) {
                    int off = side % 2 == 0 ? near : (near + far) / 2;
                    int x = px + (int) Math.round(off * Math.cos(side * Math.PI / 4));
                    int z = pz + (int) Math.round(off * Math.sin(side * Math.PI / 4));
                    if (x >= minX && x < minX + room && z >= minZ && z < minZ + room) {
                        out.add(new int[] {x, z});
                    }
                }
            }
        }
        return out;
    }

    private static boolean heartIsDry(TerraformWorld tw, int x, int z, int tier, int[] half) {
        int clear = clearance(tier, half);
        for (int a = -clear; a <= clear; a += 16) {
            for (int b = -clear; b <= clear; b += 16) {
                if (YellowRiver.getDistanceToEdge(tw, x + a, z + b) < 20) {
                    return false;
                }
            }
        }
        return true;
    }

    // Whether any water runs within this far of the centre
    private static boolean crossed(TerraformWorld tw, int x, int z, int within, int edge) {
        for (int a = -within; a <= within; a += 32) {
            for (int b = -within; b <= within; b += 32) {
                if (YellowRiver.getDistanceToEdge(tw, x + a, z + b) < edge) {
                    return true;
                }
            }
        }
        return false;
    }

    // The tier of city this cell sets out to hold, or -1 for none
    private static int rollTier(@NotNull Random rand) {
        if (rand.nextDouble() >= TConfig.c.BIOME_CHINACITY_FREQUENCY) {
            return -1;
        }
        int[] weights = weights();
        int total = 0;
        for (int w : weights) {
            total += Math.max(0, w);
        }
        if (total <= 0) {
            return -1;
        }
        int roll = rand.nextInt(total);
        int tier = 0;
        while (roll >= Math.max(0, weights[tier])) {
            roll -= Math.max(0, weights[tier]);
            tier++;
        }
        return tier;
    }

    // Mostly dry, fairly open land, mostly in a China region. These cities are
    // too wide to ask for all of one.
    private static boolean fits(@NotNull TerraformWorld tw, int x, int z, int radius) {
        boolean needsRegion = TConfig.c.BIOME_CHINA_REGION_SIZE > 0;
        if (needsRegion && TConfig.c.BIOME_CHINA_REGION_FREQUENCY <= 0) {
            return false;
        }
        int steps = (2 * radius + SAMPLE_STEP - 1) / SAMPLE_STEP;
        if (needsRegion && !BiomeBank.getBiomeSectionFromBlockCoords(tw, x, z).isInChinaRegion()) {
            return false;
        }
        int outside = 0;
        int ocean = 0;
        int mountain = 0;
        int samples = 0;
        for (int i = 0; i <= steps; i++) {
            for (int j = 0; j <= steps; j++) {
                int sx = x - radius + 2 * radius * i / steps;
                int sz = z - radius + 2 * radius * j / steps;
                BiomeSection section = BiomeBank.getBiomeSectionFromBlockCoords(tw, sx, sz);
                if (needsRegion && !section.isInChinaRegion()) {
                    outside++;
                }
                BiomeBank bank = section.getBiomeBank();
                if (bank == BiomeBank.CHINA_HEAVEN || bank == BiomeBank.KARST_BAMBOO_VALLEY) {
                    return false;
                }
                BiomeType type = bank.getType();
                if (type == BiomeType.OCEANIC || type == BiomeType.DEEP_OCEANIC) {
                    ocean++;
                }
                else if (type == BiomeType.MOUNTAINOUS || type == BiomeType.HIGH_MOUNTAINOUS) {
                    mountain++;
                }
                samples++;
            }
        }
        return outside * 100 <= samples * 35 && ocean * 6 <= samples && mountain * 6 <= samples;
    }

    // From the base noise alone, so that it never depends on anything shaped by a city
    private static int groundLevel(@NotNull TerraformWorld tw, int x, int z, int radius) {
        double[] heights = new double[25];
        int i = 0;
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                heights[i++] = HeightMap.CORE.getHeight(tw, x + a * radius / 2, z + b * radius / 2);
            }
        }
        Arrays.sort(heights);
        int sea = TerraformGenerator.seaLevel;
        return (int) Math.max(sea + 4, Math.min(sea + 12, Math.round(heights[12])));
    }

    /**
     * @return the city whose walls, or surroundings up to extra blocks out, hold this column
     */
    public static @Nullable Site siteNear(@NotNull TerraformWorld tw, int x, int z, int extra) {
        if (!BiomeBank.hasChinaBiomes(tw) || BiomeBank.isHeavenWorld(tw) || !isEnabled()) {
            return null;
        }
        int spacing = spacing();
        // Cities stay MARGIN inside their cell, so only a large reach needs the neighbours
        int reach = Math.max(0, extra - MARGIN);
        for (int cx = Math.floorDiv(x - reach, spacing); cx <= Math.floorDiv(x + reach, spacing); cx++) {
            for (int cz = Math.floorDiv(z - reach, spacing); cz <= Math.floorDiv(z + reach, spacing); cz++) {
                Site site = cellSite(tw, cx, cz);
                if (site != null
                    && Math.max(Math.abs(x - site.x), Math.abs(z - site.z)) <= site.radius() + extra)
                {
                    return site;
                }
            }
        }
        return null;
    }

    public static @Nullable BiomeBank biomeAt(@NotNull TerraformWorld tw, int x, int z) {
        Site site = siteNear(tw, x, z, 0);
        if (site == null) {
            return null;
        }
        // The river keeps its own biome where it passes through
        if (site.river && YellowRiver.getDistanceToEdge(tw, x, z) <= 0) {
            return null;
        }
        District district = site.district(x - site.x, z - site.z);
        return district == null ? null : biomeOf(district);
    }

    public static @NotNull BiomeBank biomeOf(@NotNull District district) {
        return switch (district) {
            case INNER_PALACE -> BiomeBank.CHINA_CITY_INNER_PALACE;
            case PALACE -> BiomeBank.CHINA_CITY_PALACE;
            case RICH -> BiomeBank.CHINA_CITY_RICH;
            case MIDDLE -> BiomeBank.CHINA_CITY_MIDDLE;
            case SLUM -> BiomeBank.CHINA_CITY_SLUM;
            case OUTSKIRTS -> BiomeBank.CHINA_CITY_OUTSKIRTS;
        };
    }

    public static @Nullable District districtOf(@NotNull BiomeBank bank) {
        return switch (bank) {
            case CHINA_CITY_INNER_PALACE -> District.INNER_PALACE;
            case CHINA_CITY_PALACE -> District.PALACE;
            case CHINA_CITY_RICH -> District.RICH;
            case CHINA_CITY_MIDDLE -> District.MIDDLE;
            case CHINA_CITY_SLUM -> District.SLUM;
            case CHINA_CITY_OUTSKIRTS -> District.OUTSKIRTS;
            default -> null;
        };
    }

    /**
     * Flat or gently hilly inside the city, then blending back into the land around
     */
    public static double shapeHeight(@NotNull TerraformWorld tw, int x, int z, double height) {
        Site site = siteNear(tw, x, z, MARGIN);
        if (site == null) {
            return height;
        }
        double riverDist = site.river ? YellowRiver.getDistanceToEdge(tw, x, z) : Double.POSITIVE_INFINITY;
        // Nothing is filled into the river
        if (riverDist <= 0) {
            return height;
        }
        double target = site.heightAt(x, z, riverDist);
        // Blocks beyond the outer wall, wherever it happens to run
        int out = -site.shape.depth(site.shape.half.length - 1, x - site.x, z - site.z);
        if (out <= 0) {
            return target;
        }
        double t = Math.min(1, (double) out / MARGIN);
        t = t * t * (3 - 2 * t);
        return target + (height - target) * t;
    }

    /**
     * @return the highest block caves may open up here
     */
    public static int caveCeiling(@NotNull TerraformWorld tw, int x, int y, int z) {
        // Cheap way out for nearly everything, as this is asked for every block
        if (y < TerraformGenerator.seaLevel - 12) {
            return Integer.MAX_VALUE;
        }
        Site site = siteNear(tw, x, z, MARGIN / 2);
        return site == null ? Integer.MAX_VALUE : site.ground - 12;
    }

    /**
     * @return the closest point in a district of this kind, or null if none is
     * within a dozen cells
     */
    public static int @Nullable [] locate(@NotNull TerraformWorld tw, @NotNull District district, int x, int z) {
        if (!isEnabled(district) || !BiomeBank.hasChinaBiomes(tw)) {
            return null;
        }
        int spacing = spacing();
        int homeX = Math.floorDiv(x, spacing);
        int homeZ = Math.floorDiv(z, spacing);
        int[] best = null;
        double bestDist = Double.MAX_VALUE;
        int[] onRiver = null;
        double riverDist = Double.MAX_VALUE;
        int last = 12;
        for (int r = 0; r <= last; r++) {
            for (int[] cell : ring(homeX, homeZ, r)) {
                // Not worth surveying a cell that never set out to be big enough
                if (rollTier(new Random(mix(tw.getSeed() ^ SALT, cell[0], cell[1]))) < leastTier(district)) {
                    continue;
                }
                Site site = cellSite(tw, cell[0], cell[1]);
                if (site == null) {
                    continue;
                }
                CityShape shape = site.shape;
                int k = Arrays.asList(shape.districts).indexOf(district);
                if (k < 0) {
                    continue;
                }
                // On the south avenue: halfway across the district, at the
                // crossroads, or before the emperor's bridge
                int offset = k > 0 ? (shape.reach(k - 1, 0, 1) + shape.reach(k, 0, 1)) / 2
                        : district == District.INNER_PALACE ? shape.reach(0, 0, 1) - 16 : 0;
                int[] point = {site.x + shape.avenueU(offset), site.z + offset};
                double dist = Math.hypot(point[0] - x, point[1] - z);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = point;
                }
                if (site.river && dist < riverDist) {
                    riverDist = dist;
                    onRiver = point;
                    // A city one ring further out may still be closer
                    last = Math.min(last, r + 1);
                }
            }
            // No river city so far: not worth going much further for one
            if (best != null && onRiver == null && r * spacing > bestDist + RIVER_DETOUR) {
                break;
            }
        }
        // One on a river is what people come looking for, if it isn't far off
        return onRiver != null && riverDist <= bestDist + RIVER_DETOUR ? onRiver : best;
    }

    private static List<int[]> ring(int x, int z, int r) {
        List<int[]> cells = new ArrayList<>();
        for (int i = -r; i <= r; i++) {
            for (int j = -r; j <= r; j++) {
                if (Math.max(Math.abs(i), Math.abs(j)) == r) {
                    cells.add(new int[] {x + i, z + j});
                }
            }
        }
        return cells;
    }

    static long mix(long seed, int a, int b) {
        long h = seed + a * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h += b * 0xC2B2AE3D27D4EB4FL;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}

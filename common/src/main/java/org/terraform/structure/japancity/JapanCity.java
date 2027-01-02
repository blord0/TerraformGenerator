package org.terraform.structure.japancity;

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
public final class JapanCity {
    // Blocks outside the wall over which the ground goes back to normal
    public static final int MARGIN = 96;
    private static final int RIVER_DETOUR = 10000;
    // Half width of the castle, moats and all
    public static final int CASTLE_HALF = 128;
    private static final int CANDIDATES = 24;
    private static final int SAMPLE_STEP = 96;
    private static final long SALT = 0x4A41504EL;

    private static final ConcurrentLRUCache<Key, Holder> SITES =
            new ConcurrentLRUCache<>("JAPAN_CITY_SITES", 256, k -> new Holder(findSite(k.tw(), k.cellX(), k.cellZ())));
    private static final ConcurrentLRUCache<PlanKey, CityPlan> PLANS =
            new ConcurrentLRUCache<>("JAPAN_CITY_PLANS", 6, k -> new CityPlan(k.tw(), k.site()));
    private static volatile int cachedSpacing = -1;

    private record Key(TerraformWorld tw, int spacing, int cellX, int cellZ) {
    }

    private record PlanKey(TerraformWorld tw, Site site) {
    }

    private record Holder(@Nullable Site site) {
    }

    private JapanCity() {
    }

    public static final class Site {
        public final int x;
        public final int z;
        public final int ground;
        // Where the walls and avenues run
        final CityShape shape;
        // Whether the Yellow River runs through it
        public final boolean river;

        Site(int x, int z, int ground, CityShape shape, boolean river) {
            this.river = river;
            this.x = x;
            this.z = z;
            this.ground = ground;
            this.shape = shape;
        }

        /**
         * @return a distance from the centre that the walls stay within
         */
        public int radius() {
            return shape.radius();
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
               && TConfig.c.BIOME_JAPANCITY_CELLSIZE > 0
               && TConfig.c.BIOME_JAPANCITY_FREQUENCY > 0
               // Asked for every block while carving, so nothing is allocated here
               && (TConfig.c.BIOME_JAPANCITY_WEIGHT_COMMONER > 0 || TConfig.c.BIOME_JAPANCITY_WEIGHT_MERCHANT > 0
                   || TConfig.c.BIOME_JAPANCITY_WEIGHT_SAMURAI > 0 || TConfig.c.BIOME_JAPANCITY_WEIGHT_CASTLE > 0);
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
            case CASTLE -> 3;
            case SAMURAI -> 2;
            case MERCHANT -> 1;
            case COMMONER, SLUM, OUTSKIRTS -> 0;
        };
    }

    // Townspeople only, then up to merchant, samurai and castle cores
    private static int[] weights() {
        return new int[] {
                TConfig.c.BIOME_JAPANCITY_WEIGHT_COMMONER,
                TConfig.c.BIOME_JAPANCITY_WEIGHT_MERCHANT,
                TConfig.c.BIOME_JAPANCITY_WEIGHT_SAMURAI,
                TConfig.c.BIOME_JAPANCITY_WEIGHT_CASTLE
        };
    }

    private static int[] halves(int tier) {
        return halves(tier,
                clamp(TConfig.c.BIOME_JAPANCITY_DEPTH_SAMURAI, 80, 200),
                clamp(TConfig.c.BIOME_JAPANCITY_DEPTH_MERCHANT, 80, 240),
                clamp(TConfig.c.BIOME_JAPANCITY_DEPTH_COMMONER, 100, 300),
                clamp(TConfig.c.BIOME_JAPANCITY_DEPTH_SLUM, 60, 220),
                clamp(TConfig.c.BIOME_JAPANCITY_DEPTH_OUTSKIRTS, 40, 150));
    }

    private static int clamp(int value, int least, int most) {
        return Math.max(least, Math.min(most, value));
    }

    /**
     * @return the average radius of each district of a tier of town, innermost
     * first. A district in the middle of a town is wider than it is as a ring.
     */
    public static int[] halves(int tier, int samurai, int merchant, int commoner, int outskirts) {
        return halves(tier, samurai, merchant, commoner, 120, outskirts);
    }

    public static int[] halves(int tier, int samurai, int merchant, int commoner, int slum, int outskirts) {
        int[] built = switch (tier) {
            case 0 -> {
                int c = commoner * 4 / 5;
                yield new int[] {c, c + slum};
            }
            case 1 -> new int[] {merchant, merchant + commoner, merchant + commoner + slum};
            case 2 -> new int[] {samurai, samurai + merchant, samurai + merchant + commoner,
                    samurai + merchant + commoner + slum};
            default -> {
                int first = CASTLE_HALF + samurai;
                int second = first + merchant;
                yield new int[] {CASTLE_HALF, first, second, second + commoner, second + commoner + slum};
            }
        };
        // And the farmland around all of it
        int[] half = Arrays.copyOf(built, built.length + 1);
        half[built.length] = half[built.length - 1] + outskirts;
        return half;
    }

    private static District[] districtsOf(int tier) {
        return Arrays.copyOfRange(District.values(), 3 - tier, District.values().length);
    }

    private static int spacing() {
        int s = cachedSpacing;
        if (s > 0) {
            return s;
        }
        // With room for the outlines to swell
        int largest = Math.max(CityShape.furthestPossible(halves(3), districtsOf(3)),
                CityShape.furthestPossible(halves(2), districtsOf(2)));
        s = Math.max(TConfig.c.BIOME_JAPANCITY_CELLSIZE, 2 * (largest + MARGIN) + 128);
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
                    && fits(tw, x, z, radius)
                    // The Chinese cities were there first
                    && org.terraform.structure.chinacity.ChinaCity.siteNear(
                            tw, x, z, radius + MARGIN + org.terraform.structure.chinacity.ChinaCity.MARGIN) == null)
                {
                    CityShape shape = new CityShape(half, districts, mix(tw.getSeed() ^ SALT, x, z));
                    // Anywhere near enough for the flattening to reach
                    boolean river = crossed(tw, x, z, radius + MARGIN, 24);
                    // Low, where there is a river, so the quays aren't cliffs
                    int ground = river ? TerraformGenerator.seaLevel + 4 : groundLevel(tw, x, z, radius);
                    return new Site(x, z, ground, shape, river);
                }
            }
        }
        return null;
    }

    // How far from the centre the river has to stay: clear of the castle and its moats, or
    // of the middle of a lesser city
    private static int clearance(int tier, int[] half) {
        return tier == 3 ? CASTLE_HALF + 24 : 48;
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
        if (rand.nextDouble() >= TConfig.c.BIOME_JAPANCITY_FREQUENCY) {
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

    // Mostly dry, fairly open land. These towns are too wide to ask for all of it.
    private static boolean fits(@NotNull TerraformWorld tw, int x, int z, int radius) {
        int steps = (2 * radius + SAMPLE_STEP - 1) / SAMPLE_STEP;
        int ocean = 0;
        int mountain = 0;
        int samples = 0;
        for (int i = 0; i <= steps; i++) {
            for (int j = 0; j <= steps; j++) {
                int sx = x - radius + 2 * radius * i / steps;
                int sz = z - radius + 2 * radius * j / steps;
                BiomeSection section = BiomeBank.getBiomeSectionFromBlockCoords(tw, sx, sz);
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
        return ocean * 6 <= samples && mountain * 6 <= samples;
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
        if (!BiomeBank.hasJapanBiomes(tw) || BiomeBank.isHeavenWorld(tw) || !isEnabled()) {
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
            case CASTLE -> BiomeBank.JAPAN_CASTLE;
            case SAMURAI -> BiomeBank.JAPAN_SAMURAI;
            case MERCHANT -> BiomeBank.JAPAN_MERCHANT;
            case COMMONER -> BiomeBank.JAPAN_COMMONER;
            case SLUM -> BiomeBank.JAPAN_SLUM;
            case OUTSKIRTS -> BiomeBank.JAPAN_OUTSKIRTS;
        };
    }

    public static @Nullable District districtOf(@NotNull BiomeBank bank) {
        return switch (bank) {
            case JAPAN_CASTLE -> District.CASTLE;
            case JAPAN_SAMURAI -> District.SAMURAI;
            case JAPAN_MERCHANT -> District.MERCHANT;
            case JAPAN_COMMONER -> District.COMMONER;
            case JAPAN_SLUM -> District.SLUM;
            case JAPAN_OUTSKIRTS -> District.OUTSKIRTS;
            default -> null;
        };
    }

    /**
     * Flat inside the city, then blending back into the land around
     */
    public static double shapeHeight(@NotNull TerraformWorld tw, int x, int z, double height) {
        Site site = siteNear(tw, x, z, MARGIN);
        if (site == null) {
            return height;
        }
        // Nothing is filled into the river
        if (site.river && YellowRiver.getDistanceToEdge(tw, x, z) <= 0) {
            return height;
        }
        // Blocks beyond the outer wall, wherever it happens to run
        int out = -site.shape.depth(site.shape.half.length - 1, x - site.x, z - site.z);
        if (out <= 0) {
            return site.ground;
        }
        double t = Math.min(1, (double) out / MARGIN);
        t = t * t * (3 - 2 * t);
        return site.ground + (height - site.ground) * t;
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
        if (!isEnabled(district) || !BiomeBank.hasJapanBiomes(tw)) {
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
                // On the south avenue: halfway across the district, or before the keep
                int offset = k > 0 ? (shape.reach(k - 1, 0, 1) + shape.reach(k, 0, 1)) / 2
                        : district == District.CASTLE ? CityLayout.KEEP_HALF + 4 : 0;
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

package org.terraform.structure.chinacity;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.cavepopulators.noisecluster.BlueshroomSelector;
import org.terraform.biome.cavepopulators.noisecluster.LushNoiseClusterPopulator;
import org.terraform.biome.cavepopulators.noisecluster.SulfurNoiseClusterPopulator;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.utils.datastructs.ConcurrentLRUCache;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.NoiseCacheHandler;
import org.terraform.utils.version.Version;

import java.util.Random;

/**
 * Deterministic underground cave city underneath a surface {@link ChinaCity.Site}.
 * Each qualifying surface city gets a vaulted cavern dome, a scaled-down city
 * layout whose economic tier never exceeds the surface city's tier, and a
 * {@link CaveCityVariant} (adopting overlapping natural cave biomes when present).
 */
public final class ChinaCaveCity {
    private static final long SALT = 0x4341564543495459L;
    /** Extra cavern margin beyond the cave city's outskirts before the wall drops to the floor. */
    public static final int WALL_MARGIN = 18;
    /** Solid rock buffer kept above the cavern dome so surface terrain/rivers and normal caves never breach it. */
    public static final int ROOF_BUFFER = 14;
    /** Solid rock slab protected immediately beneath the city floor. */
    private static final int FLOOR_BUFFER = 4;

    private record CacheKey(String world, long seed, int x, int z,
                            @NotNull TerraformWorld tw,
                            @NotNull ChinaCity.Site surface)
    {
        @Override
        public boolean equals(Object o) {
            return o instanceof CacheKey k
                   && seed == k.seed
                   && x == k.x
                   && z == k.z
                   && world.equals(k.world);
        }

        @Override
        public int hashCode() {
            int h = world.hashCode();
            h = 31 * h + Long.hashCode(seed);
            h = 31 * h + x;
            h = 31 * h + z;
            return h;
        }
    }

    private record PlanKey(String world, long seed, int x, int z,
                           @NotNull TerraformWorld tw,
                           @NotNull CaveSite cave)
    {
        @Override
        public boolean equals(Object o) {
            return o instanceof PlanKey k
                   && seed == k.seed
                   && x == k.x
                   && z == k.z
                   && world.equals(k.world);
        }

        @Override
        public int hashCode() {
            int h = world.hashCode();
            h = 31 * h + Long.hashCode(seed);
            h = 31 * h + x;
            h = 31 * h + z;
            return h;
        }
    }

    private static final ConcurrentLRUCache<CacheKey, CaveSite> CACHE =
            new ConcurrentLRUCache<>("CHINA_CAVE_CITY_SITES", 256,
                    key -> compute(key.tw(), key.surface()));

    private static final ConcurrentLRUCache<PlanKey, CaveCityPlan> PLANS =
            new ConcurrentLRUCache<>("CHINA_CAVE_CITY_PLANS", 6,
                    key -> new CaveCityPlan(key.tw(), key.cave()));

    private ChinaCaveCity() {
    }

    public static final class CaveSite {
        public final ChinaCity.Site surface;
        public final int x;
        public final int z;
        public final int floorY;
        public final int domeHeight;
        public final int caveTier;
        public final CaveCityVariant variant;
        public final CityShape shape;
        public final int cavernRadius;

        CaveSite(@NotNull ChinaCity.Site surface,
                 int floorY,
                 int domeHeight,
                 int caveTier,
                 @NotNull CaveCityVariant variant,
                 @NotNull CityShape shape)
        {
            this.surface = surface;
            this.x = surface.x;
            this.z = surface.z;
            this.floorY = floorY;
            this.domeHeight = domeHeight;
            this.caveTier = caveTier;
            this.variant = variant;
            this.shape = shape;
            this.cavernRadius = shape.radius() + WALL_MARGIN;
        }

        public @Nullable District district(int u, int v) {
            int k = shape.index(u, v);
            return k < 0 ? null : shape.districts[k];
        }

        /**
         * Outer reach of the vaulted cavern in the direction of (u, v).
         */
        public int cavernReach(int u, int v) {
            return shape.reach(shape.half.length - 1, u, v) + WALL_MARGIN;
        }

        /**
         * Ceiling Y at world column (rawX, rawZ). Values at or below {@link #floorY}
         * mean the column lies outside the carved cavern.
         */
        public int ceilY(@NotNull TerraformWorld tw, int rawX, int rawZ) {
            int u = rawX - x;
            int v = rawZ - z;
            int cheb = Math.max(Math.abs(u), Math.abs(v));
            if (cheb >= cavernRadius) {
                return floorY;
            }
            int edge = cavernReach(u, v);
            if (cheb >= edge) {
                return floorY;
            }
            double t = (double) cheb / Math.max(1, edge);
            // Smooth vaulted arch that preserves generous headroom across the city
            double arch = Math.sqrt(Math.max(0.0, 1.0 - t * t));
            float detail = getDomeNoise(tw).GetNoise(rawX, rawZ) * 2.5f;
            int rawCeil = floorY + (int) Math.round(domeHeight * arch + detail * arch);
            return Math.max(floorY, rawCeil);
        }

        /**
         * Local floor Y in the outer cavern wall ring (flat inside the city itself).
         */
        public int localFloorY(@NotNull TerraformWorld tw, int rawX, int rawZ) {
            int u = rawX - x;
            int v = rawZ - z;
            int last = shape.half.length - 1;
            int out = -shape.depth(last, u, v);
            if (out <= 0) {
                return floorY;
            }
            double frac = Math.min(1.0, (double) out / WALL_MARGIN);
            float detail = (getDomeNoise(tw).GetNoise(rawX + 313, rawZ - 577) + 1.0f) * 1.5f;
            return floorY + (int) Math.round(frac * frac * 3.0 + frac * detail);
        }

        /**
         * True if (rawX, y, rawZ) is inside the open cavern volume to be carved.
         */
        public boolean isInCavern(@NotNull TerraformWorld tw, int rawX, int y, int rawZ) {
            if (y <= floorY || y > floorY + domeHeight + 4) {
                return false;
            }
            int u = rawX - x;
            int v = rawZ - z;
            if (Math.max(Math.abs(u), Math.abs(v)) >= cavernRadius) {
                return false;
            }
            int localFloor = localFloorY(tw, rawX, rawZ);
            if (y <= localFloor) {
                return false;
            }
            return y < ceilY(tw, rawX, rawZ);
        }

        /**
         * True if (rawX, y, rawZ) lies in the protected rock roof above the cavern
         * dome or the thin floor slab directly under the city.
         */
        public boolean isInRoofBuffer(@NotNull TerraformWorld tw, int rawX, int y, int rawZ) {
            int u = rawX - x;
            int v = rawZ - z;
            int cheb = Math.max(Math.abs(u), Math.abs(v));
            if (cheb > cavernRadius + 8) {
                return false;
            }
            // Protect a thin solid slab beneath the city floor and raised outer rim
            if (cheb <= cavernRadius && y >= floorY - FLOOR_BUFFER && y <= localFloorY(tw, rawX, rawZ)) {
                return true;
            }
            int ceiling = ceilY(tw, rawX, rawZ);
            if (ceiling <= floorY) {
                // Rim buffer just outside the cavern edge
                if (cheb <= cavernRadius + 8 && y >= floorY && y <= floorY + ROOF_BUFFER) {
                    return true;
                }
                return false;
            }
            return y >= ceiling && y <= ceiling + ROOF_BUFFER;
        }

        public boolean mandateLost(@NotNull TerraformWorld tw) {
            return surface.mandateLost(tw);
        }

        @NotNull CaveCityPlan plan(@NotNull TerraformWorld tw) {
            return PLANS.get(new PlanKey(tw.getName(), tw.getSeed(), x, z, tw, this));
        }
    }

    public static boolean isEnabled() {
        return ChinaCity.isEnabled()
               && TConfig.areCavesEnabled()
               && TConfig.c.BIOME_CHINACITY_CAVE_ENABLED
               && TConfig.c.BIOME_CHINACITY_CAVE_CHANCE > 0;
    }

    public static boolean hasCaveCity(@NotNull TerraformWorld tw, @NotNull ChinaCity.Site surface) {
        return forSite(tw, surface) != null;
    }

    public static @Nullable CaveSite forSite(@NotNull TerraformWorld tw, @NotNull ChinaCity.Site surface) {
        if (!isEnabled()) {
            return null;
        }
        return CACHE.get(new CacheKey(tw.getName(), tw.getSeed(), surface.x, surface.z, tw, surface));
    }

    /**
     * Finds the underground cave city whose cavern (plus {@code extra} blocks)
     * covers world column (x, z).
     */
    public static @Nullable CaveSite caveSiteNear(@NotNull TerraformWorld tw, int x, int z, int extra) {
        if (!isEnabled()) {
            return null;
        }
        ChinaCity.Site surface = ChinaCity.siteNear(tw, x, z, Math.max(extra, WALL_MARGIN));
        if (surface == null) {
            return null;
        }
        CaveSite cave = forSite(tw, surface);
        if (cave == null) {
            return null;
        }
        if (Math.max(Math.abs(x - cave.x), Math.abs(z - cave.z)) <= cave.cavernRadius + extra) {
            return cave;
        }
        return null;
    }

    public static boolean isInCavern(@NotNull TerraformWorld tw, int x, int y, int z) {
        // Fast vertical reject before any site lookup
        int minY = TerraformGeneratorPlugin.injector.getMinY();
        int floorY = Math.max(minY + 42, -12);
        if (y <= floorY || y > floorY + 54) {
            return false;
        }
        CaveSite cave = caveSiteNear(tw, x, z, 0);
        return cave != null && cave.isInCavern(tw, x, y, z);
    }

    public static boolean isInRoofBuffer(@NotNull TerraformWorld tw, int x, int y, int z) {
        int minY = TerraformGeneratorPlugin.injector.getMinY();
        int floorY = Math.max(minY + 42, -12);
        if (y < floorY - FLOOR_BUFFER || y > floorY + 54 + ROOF_BUFFER) {
            return false;
        }
        CaveSite cave = caveSiteNear(tw, x, z, 8);
        return cave != null && cave.isInRoofBuffer(tw, x, y, z);
    }

    private static @Nullable CaveSite compute(@NotNull TerraformWorld tw, @NotNull ChinaCity.Site surface) {
        Random rand = new Random(ChinaCity.mix(tw.getSeed() ^ SALT, surface.x, surface.z));
        // A city with a portal always has one, as the heaven portal belongs down there
        if (rand.nextDouble() >= TConfig.c.BIOME_CHINACITY_CAVE_CHANCE && !surface.hasPortal(tw)) {
            return null;
        }

        int surfaceTier = surface.tier();
        // Economic level capped strictly <= surfaceTier: ~65% equal, ~35% one tier lower
        int caveTier = surfaceTier;
        if (surfaceTier > 0 && rand.nextDouble() >= 0.65 && !surface.hasPortal(tw)) {
            caveTier = surfaceTier - 1;
        }

        int minY = TerraformGeneratorPlugin.injector.getMinY();
        int floorY = Math.max(minY + 42, -12);
        int domeHeight = 34 + rand.nextInt(9) + (caveTier == 3 ? 6 : 0); // 34..42 (+6 for palace)

        // Ensure enough solid rock roof between the cavern dome and surface city / Yellow River
        int maxRoof = surface.river
                      ? Math.min(surface.ground - ROOF_BUFFER, TerraformGenerator.seaLevel - 14)
                      : surface.ground - ROOF_BUFFER;
        if (floorY + domeHeight + 4 > maxRoof) {
            return null;
        }

        CaveCityVariant variant = pickVariant(tw, surface, floorY + 10, rand);

        double scale = Math.max(0.40, Math.min(0.70, TConfig.c.BIOME_CHINACITY_CAVE_RADIUS_SCALE));
        int rich = Math.max(56, (int) Math.round(clamp(TConfig.c.BIOME_CHINACITY_DEPTH_RICH, 100, 220) * scale));
        int middle = Math.max(72, (int) Math.round(clamp(TConfig.c.BIOME_CHINACITY_DEPTH_MIDDLE, 120, 300) * scale));
        int slum = Math.max(96, (int) Math.round(clamp(TConfig.c.BIOME_CHINACITY_DEPTH_SLUM, 150, 420) * scale));
        int outskirts = Math.max(20, (int) Math.round(clamp(TConfig.c.BIOME_CHINACITY_DEPTH_OUTSKIRTS, 40, 150) * scale * 0.6));

        int[] half = ChinaCity.halves(caveTier, rich, middle, slum, outskirts);
        District[] districts = ChinaCity.districtsOf(caveTier);
        CityShape shape = new CityShape(half, districts, ChinaCity.mix(tw.getSeed() ^ (SALT ^ 0x53484150L), surface.x, surface.z));

        return new CaveSite(surface, floorY, domeHeight, caveTier, variant, shape);
    }

    private static @NotNull CaveCityVariant pickVariant(@NotNull TerraformWorld tw,
                                                        @NotNull ChinaCity.Site surface,
                                                        int sampleY,
                                                        @NotNull Random rand)
    {
        // Hybrid check: adopt pre-existing noise cluster cave biomes overlapping the cavern centre
        if (BlueshroomSelector.isBlueshroom(tw, surface.x, sampleY, surface.z)) {
            return CaveCityVariant.BLUESHROOM;
        }
        if (LushNoiseClusterPopulator.getThresholdNoise(tw).GetNoise(surface.x, sampleY, surface.z)
            > TConfig.c.BIOME_CAVE_LUSH_THRESHOLD)
        {
            return CaveCityVariant.LUSH;
        }
        if (Version.VERSION.isAtLeast(Version.v26_2)
            && SulfurNoiseClusterPopulator.isSulfur(tw, surface.x, sampleY, surface.z))
        {
            return CaveCityVariant.SULFUR;
        }
        return CaveCityVariant.roll(rand);
    }

    private static int clamp(int value, int least, int most) {
        return Math.max(least, Math.min(most, value));
    }

    private static @NotNull FastNoise getDomeNoise(@NotNull TerraformWorld tw) {
        return NoiseCacheHandler.getNoise(tw, NoiseCacheHandler.NoiseCacheEntry.CHINA_CAVE_CITY_DOME_NOISE, world -> {
            FastNoise n = new FastNoise((int) (world.getSeed() ^ 0x2F71A3C5L));
            n.SetNoiseType(FastNoise.NoiseType.Simplex);
            n.SetFrequency(0.035f);
            return n;
        });
    }
}

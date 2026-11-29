package org.terraform.biome;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.FastNoise.NoiseType;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/**
 * Decides which biome owns a block (outside the legacy layout).
 * <br><br>
 * Every biome section casts a vote for its biome at every block within reach.
 * The vote is a smooth, compactly supported kernel
 * <pre>  w = (1 - d^2 / R^2)^3   for d &lt; R, else 0</pre>
 * where d is the distance from the section's jittered vote centre and R is the
 * section's own vote radius. Votes are summed per biome and the biome with the
 * largest total wins. Sections of the same biome therefore merge without any
 * internal border, and borders between biomes follow smooth contours of the
 * score difference.
 * <br><br>
 * Votes are counted at a domain-warped sample point rather than at the block
 * itself. The warp is coherent noise only, so borders come out ragged and
 * organic. Each vote is also faded out smoothly by the distance from the
 * block to the section's centre (see {@link #OWNER_RANGE_SQ}), so a biome can
 * only win where one of its sections is in range, and the result stays
 * continuous everywhere.
 * <br><br>
 * Instances are per thread scratch space. Everything they hold is a pure
 * function of the world seed, coordinates and config, so results never depend
 * on call order or on what happens to be cached. They hold no strong
 * reference to a world or its sections, so unloaded worlds can be collected.
 */
final class BiomeVote {

    private static final int W = BiomeSection.sectionWidth;
    private static final double HALF_W = W / 2.0;

    /**
     * Vote radius range. The minimum must exceed the largest possible distance
     * from any point to its nearest vote centre, (W/2 + JITTER) * sqrt(2),
     * so every point always receives at least one vote:
     * (0.5 + 0.3) * 1.4142 = 1.131 &lt; 1.25.
     */
    static final double VOTE_RADIUS_MIN = 1.25 * W;
    static final double VOTE_RADIUS_MAX = 1.75 * W;

    /** Maximum offset of a vote centre from its section's centre, per axis. */
    static final double VOTE_JITTER = 0.3 * W;

    /**
     * Upper bound on the number of sections that can vote at one block: only
     * sections whose centre is within sqrt(2) W of the block vote, and those
     * all lie in a 4x4 block of sections.
     */
    private static final int MAX_VOTERS = 16;

    // Border warp layers, sized relative to the section width. The last
    // layer's strength comes from biome.dithering. Its wavelength is kept long
    // enough that at the default strength it rarely folds over itself, which
    // would leave small specks of one biome inside another.
    private static final float WARP_LARGE_FREQUENCY = (float) (1.0 / (2.0 * W));
    private static final double WARP_LARGE_STRENGTH = 0.4375 * W;
    private static final float WARP_MEDIUM_FREQUENCY = (float) (1.0 / (0.625 * W));
    private static final double WARP_MEDIUM_STRENGTH = 0.125 * W;
    private static final float WARP_FINE_FREQUENCY = (float) (1.0 / (0.5 * W));

    /**
     * Cap for biome.dithering. A stronger fine warp folds over itself and
     * scatters specks of one biome inside another.
     */
    private static final double MAX_FINE_WARP = 0.25;

    /**
     * Features such as mountain peaks are centred on the owning section's
     * centre and assume it is at most sqrt(2) section widths away, as it was
     * with the old four-section contest. So only sections whose centre lies
     * within this range of the block may vote there. Each vote is scaled by a
     * smooth window of that distance, 1 up to WINDOW_INNER_SQ and easing to 0
     * at this range, so there is no hard cut where a section leaves range.
     */
    static final double OWNER_RANGE_SQ = 2.0 * W * W;
    private static final double WINDOW_INNER_SQ = 1.0 * W * W;
    private static final double WINDOW_INV_BAND = 1 / (OWNER_RANGE_SQ - WINDOW_INNER_SQ);

    /**
     * Weight of a faint extra vote counted at the block itself rather than at
     * the warped point. The block's own section always reaches the block, so
     * this guarantees some in-range section votes everywhere, even where the
     * warp carries the sample point beyond every in-range section's reach.
     */
    private static final double UNWARPED_VOTE = 1e-3;

    /**
     * Edge factor boost for small patches. The vote margin of a biome patch
     * that is only a section or so wide never gets far above 0, so on its own
     * it would leave such patches permanently "at the border". So the margin
     * is raised towards EDGE_GRADIENT_REF times the estimated distance to the
     * nearest border, by up to EDGE_MAX_BOOST times. That is, where the
     * margin changes more slowly than EDGE_GRADIENT_REF per block, as it does
     * around the middle of a patch, it is scaled up. At ordinary borders it
     * changes faster than that and is used as is. Everything involved is
     * continuous and the margin stays exactly 0 on the border, so the edge
     * factor does too.
     */
    private static final double EDGE_GRADIENT_REF = 1.0 / W;
    private static final double EDGE_MAX_BOOST = 8;


    private static final ThreadLocal<BiomeVote> LOCAL = ThreadLocal.withInitial(BiomeVote::new);

    // Direct-mapped cache of section vote data: any 16x16 block of sections maps
    // without collisions, which comfortably covers the voters of nearby blocks.
    // Only plain values are kept, never the BiomeSection (which holds its world).
    private static final int SECTION_CACHE_BITS = 4;
    private static final int SECTION_CACHE_MASK = (1 << SECTION_CACHE_BITS) - 1;
    private static final int SECTION_CACHE_SIZE = 1 << (2 * SECTION_CACHE_BITS);
    private final boolean[] cacheValid = new boolean[SECTION_CACHE_SIZE];
    private final int[] cacheX = new int[SECTION_CACHE_SIZE];
    private final int[] cacheZ = new int[SECTION_CACHE_SIZE];
    private final BiomeBank[] cacheBiome = new BiomeBank[SECTION_CACHE_SIZE];
    private final double[] cacheCentreX = new double[SECTION_CACHE_SIZE];
    private final double[] cacheCentreZ = new double[SECTION_CACHE_SIZE];
    private final double[] cacheRadiusSq = new double[SECTION_CACHE_SIZE];
    private final double[] cacheInvRadiusSq = new double[SECTION_CACHE_SIZE];

    // What the cached state was computed for.
    private WeakReference<TerraformWorld> worldRef = new WeakReference<>(null);
    private long worldSeed;
    private @Nullable TConfig config;
    private FastNoise largeX, largeZ, mediumX, mediumZ, fineX, fineZ;

    // Result of the last tally, valid for (lastX, lastZ, lastDither).
    private boolean hasResult;
    private int lastX, lastZ;
    private double lastDither;
    private double ownerQX, ownerQZ;
    private int count;
    // One spare entry for the rare fallback in resolveOwner.
    private final BiomeBank[] biomes = new BiomeBank[MAX_VOTERS + 1];
    private final double[] scores = new double[MAX_VOTERS + 1];
    // Gradient of each biome's score, and of the total, with respect to the sample point.
    private final double[] gradX = new double[MAX_VOTERS + 1];
    private final double[] gradZ = new double[MAX_VOTERS + 1];
    private int winner;
    private double total, totalGradX, totalGradZ;
    private int voterCount;
    private final int[] voterX = new int[MAX_VOTERS];
    private final int[] voterZ = new int[MAX_VOTERS];
    private final BiomeBank[] voterBiome = new BiomeBank[MAX_VOTERS];

    // Owner of the last tallied block.
    private int ownerX, ownerZ;
    private final boolean[] triedScratch = new boolean[MAX_VOTERS];
    // Last section handed out, so neighbouring blocks don't each go through
    // the shared section cache. Weak, so it can't keep a world alive.
    private WeakReference<BiomeSection> ownerRef = new WeakReference<>(null);

    private BiomeVote() {}

    /**
     * @return this thread's tally for the block at x,z. Valid until the next
     * call on the same thread.
     */
    static @NotNull BiomeVote at(@NotNull TerraformWorld tw, int x, int z) {
        BiomeVote vote = LOCAL.get();
        vote.tally(tw, x, z);
        return vote;
    }

    /**
     * Per-section vote constants, derived only from the seed and section
     * coordinates. Returns {centreX, centreZ, radius}.
     */
    static double @NotNull [] sectionVoteShape(@NotNull TerraformWorld tw, int sectionX, int sectionZ) {
        // Mix the coordinates through a 64 bit hash so neighbouring sections get
        // unrelated values (Random's first outputs are poorly mixed for close seeds).
        long h = mix(tw.getSeed() ^ 0x5DEECE66DL);
        h = mix(h ^ sectionX);
        h = mix(h ^ ((long) sectionZ << 32 | (sectionZ & 0xFFFFFFFFL)));
        double jx = unit(h);
        h = mix(h);
        double jz = unit(h);
        h = mix(h);
        double r = unit(h);
        double centreX = ((double) sectionX * W) + HALF_W + (jx * 2 - 1) * VOTE_JITTER;
        double centreZ = ((double) sectionZ * W) + HALF_W + (jz * 2 - 1) * VOTE_JITTER;
        double radius = VOTE_RADIUS_MIN + r * (VOTE_RADIUS_MAX - VOTE_RADIUS_MIN);
        return new double[] {centreX, centreZ, radius};
    }

    private static long mix(long z) {
        // SplitMix64 finaliser
        z += 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static double unit(long h) {
        return (h >>> 11) * 0x1.0p-53;
    }

    private void bind(@NotNull TerraformWorld tw) {
        if (worldRef.get() == tw && tw.getSeed() == worldSeed && config == TConfig.c) {
            return;
        }
        worldRef = new WeakReference<>(tw);
        worldSeed = tw.getSeed();
        config = TConfig.c;
        Arrays.fill(cacheValid, false);
        Arrays.fill(cacheBiome, null);
        ownerRef = new WeakReference<>(null);
        hasResult = false;

        int seed = (int) (worldSeed ^ (worldSeed >>> 32));
        largeX = warpNoise(seed ^ 0x6A09E667, WARP_LARGE_FREQUENCY);
        largeZ = warpNoise(seed ^ 0xBB67AE85, WARP_LARGE_FREQUENCY);
        mediumX = warpNoise(seed ^ 0x3C6EF372, WARP_MEDIUM_FREQUENCY);
        mediumZ = warpNoise(seed ^ 0xA54FF53A, WARP_MEDIUM_FREQUENCY);
        fineX = warpNoise(seed ^ 0x510E527F, WARP_FINE_FREQUENCY);
        fineZ = warpNoise(seed ^ 0x9B05688C, WARP_FINE_FREQUENCY);
    }

    private static @NotNull FastNoise warpNoise(int seed, float frequency) {
        FastNoise noise = new FastNoise(seed);
        noise.SetNoiseType(NoiseType.Simplex);
        noise.SetFrequency(frequency);
        return noise;
    }

    /** @return the cache slot holding section sx,sz, filling it if needed. */
    private int section(@NotNull TerraformWorld tw, int sx, int sz) {
        int slot = ((sx & SECTION_CACHE_MASK) << SECTION_CACHE_BITS) | (sz & SECTION_CACHE_MASK);
        if (cacheValid[slot] && cacheX[slot] == sx && cacheZ[slot] == sz) {
            return slot;
        }
        BiomeSection sect = BiomeBank.getBiomeSectionFromSectionCoords(tw, sx, sz, true);
        cacheValid[slot] = true;
        cacheX[slot] = sx;
        cacheZ[slot] = sz;
        cacheBiome[slot] = sect.getBiomeBank();
        cacheCentreX[slot] = sect.voteCenterX;
        cacheCentreZ[slot] = sect.voteCenterZ;
        cacheRadiusSq[slot] = sect.voteRadiusSq;
        cacheInvRadiusSq[slot] = sect.voteInvRadiusSq;
        return slot;
    }

    private void tally(@NotNull TerraformWorld tw, int x, int z) {
        bind(tw);
        double dither = TConfig.c.BIOME_DITHER;
        if (hasResult && x == lastX && z == lastZ && Double.compare(dither, lastDither) == 0) {
            return;
        }
        hasResult = false;

        // Coherent domain warp of the sample point.
        double qx = x
                    + largeX.GetNoise(x, z) * WARP_LARGE_STRENGTH
                    + mediumX.GetNoise(x, z) * WARP_MEDIUM_STRENGTH;
        double qz = z
                    + largeZ.GetNoise(x, z) * WARP_LARGE_STRENGTH
                    + mediumZ.GetNoise(x, z) * WARP_MEDIUM_STRENGTH;
        // The owning section is ranked at the point warped by the coarse layers
        // only. The fine layer can fold over itself, which is harmless for the
        // biome border but would split a section's territory into pieces.
        ownerQX = qx;
        ownerQZ = qz;
        double fineStrength = Math.max(0, Math.min(MAX_FINE_WARP, dither)) * W;
        if (fineStrength > 0) {
            qx += fineX.GetNoise(x, z) * fineStrength;
            qz += fineZ.GetNoise(x, z) * fineStrength;
        }

        // Only sections whose centre is within OWNER_RANGE_SQ of the block vote.
        // Those centres all lie in this 4x4 block of sections.
        int baseX = Math.floorDiv(x - W / 2, W) - 1;
        int baseZ = Math.floorDiv(z - W / 2, W) - 1;

        count = 0;
        voterCount = 0;
        total = 0;
        totalGradX = 0;
        totalGradZ = 0;
        for (int sx = baseX; sx < baseX + 4; sx++) {
            double px = x - ((double) sx * W + HALF_W);
            for (int sz = baseZ; sz < baseZ + 4; sz++) {
                double pz = z - ((double) sz * W + HALF_W);
                double p2 = px * px + pz * pz;
                if (p2 >= OWNER_RANGE_SQ) {
                    continue;
                }
                int slot = section(tw, sx, sz);
                double inv = cacheInvRadiusSq[slot];

                // Kernel t^3 at the warped point. d/dq of t^3 = 3 t^2 * (-2 (q - c) / R^2)
                double weight = 0;
                double gx = 0;
                double gz = 0;
                double dx = qx - cacheCentreX[slot];
                double dz = qz - cacheCentreZ[slot];
                double t = 1 - (dx * dx + dz * dz) * inv;
                if (t > 0) {
                    double g = -6 * t * t * inv;
                    weight = t * t * t;
                    gx = g * dx;
                    gz = g * dz;
                }
                // Faint vote at the block itself (see UNWARPED_VOTE).
                double ux = x - cacheCentreX[slot];
                double uz = z - cacheCentreZ[slot];
                double tu = 1 - (ux * ux + uz * uz) * inv;
                if (tu > 0) {
                    double g = -6 * tu * tu * inv * UNWARPED_VOTE;
                    weight += UNWARPED_VOTE * tu * tu * tu;
                    gx += g * ux;
                    gz += g * uz;
                }
                if (weight <= 0) {
                    continue;
                }

                // Range window, a smoothstep in the squared distance. Its
                // gradient is taken with respect to the block, which the
                // sample point follows closely enough for the edge boost.
                if (p2 > WINDOW_INNER_SQ) {
                    double u = (p2 - WINDOW_INNER_SQ) * WINDOW_INV_BAND;
                    double win = 1 - u * u * (3 - 2 * u);
                    double winG = -12 * u * (1 - u) * WINDOW_INV_BAND;
                    gx = win * gx + weight * winG * px;
                    gz = win * gz + weight * winG * pz;
                    weight *= win;
                }
                add(cacheBiome[slot], sx, sz, weight, gx, gz);
            }
        }

        if (count == 0) {
            // Unreachable: the block's own section always reaches the block
            // itself. Kept so a bad constant can never leave a block without
            // a biome.
            int sx = Math.floorDiv(x, W);
            int sz = Math.floorDiv(z, W);
            add(cacheBiome[section(tw, sx, sz)], sx, sz, Double.MIN_VALUE, 0, 0);
        }

        winner = 0;
        for (int i = 1; i < count; i++) {
            if (scores[i] > scores[winner]) {
                winner = i;
            }
        }

        lastX = x;
        lastZ = z;
        resolveOwner(tw);
        lastDither = dither;
        hasResult = true;
    }

    private void add(@NotNull BiomeBank biome, int sx, int sz, double weight, double gx, double gz) {
        total += weight;
        totalGradX += gx;
        totalGradZ += gz;
        voterX[voterCount] = sx;
        voterZ[voterCount] = sz;
        voterBiome[voterCount] = biome;
        voterCount++;
        for (int i = 0; i < count; i++) {
            if (biomes[i] == biome) {
                scores[i] += weight;
                gradX[i] += gx;
                gradZ[i] += gz;
                return;
            }
        }
        biomes[count] = biome;
        scores[count] = weight;
        gradX[count] = gx;
        gradZ[count] = gz;
        count++;
    }

    /**
     * Picks the section that owns the block (see {@link #getWinningSection}).
     * Only sections in range vote, so the winning biome always has one and
     * the first findOwner call succeeds. The rest is a guard that hands the
     * block to the best biome with a section in range, ending with the
     * block's own section, should that ever fail.
     */
    private void resolveOwner(@NotNull TerraformWorld tw) {
        if (findOwner(tw, biomes[winner])) {
            return;
        }
        boolean[] tried = triedScratch;
        Arrays.fill(tried, 0, count, false);
        tried[winner] = true;
        while (true) {
            int next = -1;
            for (int i = 0; i < count; i++) {
                if (!tried[i] && (next < 0 || scores[i] > scores[next])) {
                    next = i;
                }
            }
            if (next < 0) {
                break;
            }
            tried[next] = true;
            if (findOwner(tw, biomes[next])) {
                winner = next;
                return;
            }
        }
        // The block's own section didn't vote here at all: use its biome.
        int homeX = Math.floorDiv(lastX, W);
        int homeZ = Math.floorDiv(lastZ, W);
        BiomeBank home = cacheBiome[section(tw, homeX, homeZ)];
        biomes[count] = home;
        scores[count] = 0;
        gradX[count] = 0;
        gradZ[count] = 0;
        winner = count;
        count++;
        ownerX = homeX;
        ownerZ = homeZ;
    }

    /**
     * Finds the owner among the sections of the given biome whose centre is
     * within range of the block:
     * <ol>
     *     <li>the block's own section, if it has that biome;</li>
     *     <li>otherwise the biome's strongest voter (measured at the coarsely
     *     warped point, nearest first on ties);</li>
     *     <li>otherwise the nearest section of the biome.</li>
     * </ol>
     * @return false if the biome has no section within range
     */
    private boolean findOwner(@NotNull TerraformWorld tw, @NotNull BiomeBank biome) {
        int x = lastX;
        int z = lastZ;

        int homeX = Math.floorDiv(x, W);
        int homeZ = Math.floorDiv(z, W);
        if (cacheBiome[section(tw, homeX, homeZ)] == biome) {
            ownerX = homeX;
            ownerZ = homeZ;
            return true;
        }

        boolean found = false;
        double bestWeight = -1;
        double bestDistSq = Double.MAX_VALUE;
        for (int i = 0; i < voterCount; i++) {
            if (voterBiome[i] != biome) {
                continue;
            }
            int sx = voterX[i];
            int sz = voterZ[i];
            double cdx = (double) sx * W + HALF_W - x;
            double cdz = (double) sz * W + HALF_W - z;
            double distSq = cdx * cdx + cdz * cdz;
            if (distSq > OWNER_RANGE_SQ) {
                continue;
            }
            int slot = section(tw, sx, sz);
            double odx = ownerQX - cacheCentreX[slot];
            double odz = ownerQZ - cacheCentreZ[slot];
            double t = Math.max(0, 1 - (odx * odx + odz * odz) * cacheInvRadiusSq[slot]);
            double weight = t * t * t;
            if (weight > bestWeight || (weight == bestWeight && distSq < bestDistSq)) {
                found = true;
                bestWeight = weight;
                bestDistSq = distSq;
                ownerX = sx;
                ownerZ = sz;
            }
        }
        if (found) {
            return true;
        }

        // Nearest section of the biome in range, voting here or not.
        // Section centres within sqrt(2) W of the block lie in this 4x4 block.
        int baseX = Math.floorDiv(x - W / 2, W) - 1;
        int baseZ = Math.floorDiv(z - W / 2, W) - 1;
        for (int sx = baseX; sx < baseX + 4; sx++) {
            double cdx = (double) sx * W + HALF_W - x;
            for (int sz = baseZ; sz < baseZ + 4; sz++) {
                double cdz = (double) sz * W + HALF_W - z;
                double distSq = cdx * cdx + cdz * cdz;
                if (distSq > OWNER_RANGE_SQ || distSq >= bestDistSq) {
                    continue;
                }
                if (cacheBiome[section(tw, sx, sz)] == biome) {
                    found = true;
                    bestDistSq = distSq;
                    ownerX = sx;
                    ownerZ = sz;
                }
            }
        }
        return found;
    }

    /**
     * @return the section that owns the block. It always has the winning
     * biome, and its centre is always within sqrt(2) section widths of the
     * block (see {@link #findOwner}).
     */
    @NotNull BiomeSection getWinningSection(@NotNull TerraformWorld tw) {
        BiomeSection owner = ownerRef.get();
        if (owner != null && owner.getX() == ownerX && owner.getZ() == ownerZ) {
            return owner;
        }
        owner = BiomeBank.getBiomeSectionFromSectionCoords(tw, ownerX, ownerZ, true);
        ownerRef = new WeakReference<>(owner);
        return owner;
    }

    @NotNull BiomeBank getWinningBiome() {
        return biomes[winner];
    }

    /**
     * @return (score of biome - best score of any other biome) / total score,
     * in [-1, 1]. Positive where the biome wins, exactly 0 on its border and 1
     * where no other biome has any say.
     */
    double getMargin(@NotNull BiomeBank biome) {
        double own = 0;
        double bestOther = 0;
        for (int i = 0; i < count; i++) {
            if (biomes[i] == biome) {
                own = scores[i];
            }
            else if (scores[i] > bestOther) {
                bestOther = scores[i];
            }
        }
        return (own - bestOther) / total;
    }

    /**
     * @return the margin (see {@link #getMargin}), scaled up where it is
     * nearly flat, as it is in the middle of small patches (see
     * {@link #EDGE_MAX_BOOST}). Still exactly 0 on the border and negative
     * outside the biome.
     */
    double getEdgeMargin(@NotNull BiomeBank biome) {
        return getEdgeMargin(EnumSet.of(biome));
    }

    /**
     * Like {@link #getEdgeMargin(BiomeBank)}, but treats a group of biomes as
     * one: their votes count together, and only biomes outside the group make
     * an edge. For variants of one biome that should blend into each other
     * seamlessly. With a single biome it gives exactly the same result.
     */
    double getEdgeMargin(@NotNull Set<BiomeBank> group) {
        boolean inVote = false;
        double own = 0;
        double ownGradX = 0;
        double ownGradZ = 0;
        double bestOther = 0;
        for (int i = 0; i < count; i++) {
            if (group.contains(biomes[i])) {
                inVote = true;
                own += scores[i];
                ownGradX += gradX[i];
                ownGradZ += gradZ[i];
            }
            else if (scores[i] > bestOther) {
                bestOther = scores[i];
            }
        }
        if (!inVote) {
            return -bestOther / total;
        }
        double margin = (own - bestOther) / total;
        if (margin <= 0) {
            return margin;
        }
        // Estimated distance (in blocks) to the nearest border: against each
        // other biome, its margin divided by how steeply that margin falls.
        // The nearest border isn't always with the strongest other biome, as
        // a weaker one can be closing in faster. The minimum of these is
        // continuous, and a biome only just joining the vote is always far.
        double invTotalSq = 1 / (total * total);
        double distance = Double.POSITIVE_INFINITY;
        for (int i = 0; i < count; i++) {
            if (group.contains(biomes[i])) {
                continue;
            }
            double diff = own - scores[i];
            double mx = ((ownGradX - gradX[i]) * total - diff * totalGradX) * invTotalSq;
            double mz = ((ownGradZ - gradZ[i]) * total - diff * totalGradZ) * invTotalSq;
            double steepness = Math.sqrt(mx * mx + mz * mz);
            if (diff < distance * total * steepness) {
                distance = diff / (total * steepness);
            }
        }
        // Equivalent to scaling the margin by EDGE_GRADIENT_REF / steepness,
        // limited to between 1 and EDGE_MAX_BOOST.
        return Math.max(margin, Math.min(margin * EDGE_MAX_BOOST, distance * EDGE_GRADIENT_REF));
    }

    /** @return the dry biome with the highest score, or null if none voted here. */
    @Nullable BiomeBank getStrongestDryBiome() {
        BiomeBank best = null;
        double bestScore = -1;
        for (int i = 0; i < count; i++) {
            if (biomes[i].isDry() && scores[i] > bestScore) {
                best = biomes[i];
                bestScore = scores[i];
            }
        }
        return best;
    }
}

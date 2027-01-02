package org.terraform.biome;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.utils.GenUtils;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.FastNoise.NoiseType;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class BiomeSection {
    // A BiomeSection is 128 blocks wide (Default of bitshift 7).
    public static final int bitshifts = TConfig.c.BIOME_SECTION_BITSHIFTS;
    public static final int sectionWidth = 1 << bitshifts;
    public static final int minSize = sectionWidth;
    public static final int dominanceThreshold = (int) (0.35 * sectionWidth);
    public static final int dominanceThresholdSquared = dominanceThreshold*dominanceThreshold;
    /**
     * getOceanLevel() and getMountainLevel() are Simplex noise scaled by this.
     * The noise stays within about -0.99..0.99, so the levels stay within
     * about -49.4..49.4.
     */
    public static final double NOISE_LEVEL_SCALE = 50.0;
    private final int x;
    private final int z;
    private final TerraformWorld tw;
    private float temperature;
    private float moisture;
    private int radius;
    private @Nullable BiomeBank biome;
    private FastNoise shapeNoise;

    // Shape of this section's biome vote (see BiomeVote). Unused in legacy layout.
    double voteCenterX;
    double voteCenterZ;
    double voteRadiusSq;
    double voteInvRadiusSq;

    // Macro warp bends the climate/ocean/mountain sampling fields without moving
    // the physical BiomeSection used by SectionBlurCache.
    private static final float MACRO_WARP_FREQUENCY = 0.0007f;
    private static final double MACRO_WARP_STRENGTH = 320.0;

    // Detail warp breaks up smaller local patterns.
    private static final float DETAIL_WARP_FREQUENCY = 0.0025f;
    private static final double DETAIL_WARP_STRENGTH = 30.0;

    // Shift section dominance centres only a limited amount. Keeping this below
    // half a section ensures only nearby physical sections can dominate.
    private static final double DOMINANCE_CENTER_SHIFT_FACTOR = 0.32;

    private static final ConcurrentHashMap<String, BiomeWarpNoise> WARP_NOISE =
            new ConcurrentHashMap<>();

    /**
     * biome.region-size &lt;= 1 restores the original biome layout exactly:
     * no climate warp, no shifted dominance centres and the original shape
     * noise strength. Lets existing worlds keep generating seamlessly.
     */
    public static boolean useLegacyLayout() {
        return TConfig.c.BIOME_REGION_SIZE <= 1;
    }

    /**
     * Block x and z
     */
    protected BiomeSection(TerraformWorld tw, int x, int z) {
        this.x = x >> bitshifts;
        this.z = z >> bitshifts;
        this.tw = tw;
    }

    protected BiomeSection(TerraformWorld tw, int x, int z, boolean useSectionCoords) {
        this.x = x;
        this.z = z;
        this.tw = tw;
    }

    private static final class BiomeWarpNoise {
        private final FastNoise macroX;
        private final FastNoise macroZ;
        private final FastNoise detailX;
        private final FastNoise detailZ;
        private final FastNoise centerX;
        private final FastNoise centerZ;
        private final FastNoise region;
        private final FastNoise chinaRegion;

        private BiomeWarpNoise(long seed) {
            macroX = createNoise((int) (seed ^ 0x4F1BBCDCL), MACRO_WARP_FREQUENCY, 2);
            macroZ = createNoise((int) (seed ^ 0x7A2D8E91L), MACRO_WARP_FREQUENCY, 2);
            detailX = createNoise((int) (seed ^ 0x19C6F35BL), DETAIL_WARP_FREQUENCY, 3);
            detailZ = createNoise((int) (seed ^ 0x63E8A7D2L), DETAIL_WARP_FREQUENCY, 3);

            // Section-centre movement uses broader noise so neighbouring centres
            // drift coherently rather than jittering independently.
            centerX = createNoise((int) (seed ^ 0x31A54C79L), 0.0025f, 2);
            centerZ = createNoise((int) (seed ^ 0x6D2B79F1L), 0.0025f, 2);

            // Voronoi cells, sampled in section units. Every section whose warped
            // centre lands in the same cell gets the same value, which groups
            // neighbouring sections into one biome region.
            region = new FastNoise((int) (seed ^ 0x2C1B3C6DL));
            region.SetNoiseType(NoiseType.Cellular);
            region.SetCellularReturnType(FastNoise.CellularReturnType.CellValue);
            region.SetFrequency(1f / Math.max(1f, TConfig.c.BIOME_REGION_SIZE));

            // Much larger cells, some of which are China regions
            chinaRegion = new FastNoise((int) (seed ^ 0x5B3E91A7L));
            chinaRegion.SetNoiseType(NoiseType.Cellular);
            chinaRegion.SetCellularReturnType(FastNoise.CellularReturnType.CellValue);
            chinaRegion.SetFrequency(1f / Math.max(1f, TConfig.c.BIOME_CHINA_REGION_SIZE));
        }
    }

    private static @NotNull FastNoise createNoise(int seed, float frequency, int octaves) {
        FastNoise noise = new FastNoise(seed);
        noise.SetNoiseType(NoiseType.SimplexFractal);
        noise.SetFrequency(frequency);
        noise.SetFractalOctaves(octaves);
        return noise;
    }

    private static @NotNull BiomeWarpNoise getWarpNoise(@NotNull TerraformWorld tw) {
        String key = tw.getName() + ":" + tw.getSeed();
        return WARP_NOISE.computeIfAbsent(key, ignored -> new BiomeWarpNoise(tw.getSeed()));
    }

    /**
     * Returns warped block coordinates used only when sampling climate,
     * ocean and mountain noise. Physical section coordinates are unchanged.
     */
    private int @NotNull [] getWarpedSampleBlockCoords() {
        SimpleLocation physicalCenter = getCenter();
        int rawX = physicalCenter.getX();
        int rawZ = physicalCenter.getZ();
        if (useLegacyLayout()) {
            // Centre >> bitshifts is the section coord, which is what the
            // original code sampled the climate/ocean/mountain noise at.
            return new int[] {rawX, rawZ};
        }

        BiomeWarpNoise noise = getWarpNoise(tw);

        double offsetX =
                noise.macroX.GetNoise(rawX, rawZ) * MACRO_WARP_STRENGTH
                + noise.detailX.GetNoise(rawX, rawZ) * DETAIL_WARP_STRENGTH;

        double offsetZ =
                noise.macroZ.GetNoise(rawX, rawZ) * MACRO_WARP_STRENGTH
                + noise.detailZ.GetNoise(rawX, rawZ) * DETAIL_WARP_STRENGTH;

        return new int[] {
                rawX + (int) Math.round(offsetX),
                rawZ + (int) Math.round(offsetZ)
        };
    }

    /**
     * @return a value in [0,1) shared by every section in the same biome region.
     * Used to pick the biome from the climate's contenders, so neighbouring
     * sections with the same climate and type agree on a biome.
     * <br><br>
     * FastNoise's CellValue hashes each cell with a fixed seed of 0, so on its
     * own it would give the same value per cell in every world. It is only used
     * to tell cells apart here: the cell's value is mixed with the world seed
     * and the biome type, so each world gets its own picks and the flat,
     * mountain and ocean lists of one region are picked independently.
     */
    public double getBiomeRegionValue(@NotNull BiomeType type) {
        int[] warped = getWarpedSampleBlockCoords();
        float cell = getWarpNoise(tw).region.GetNoise(
                warped[0] / (float) sectionWidth,
                warped[1] / (float) sectionWidth
        );
        long h = Float.floatToIntBits(cell);
        h = mix64(h * 0x9E3779B97F4A7C15L + tw.getSeed());
        h = mix64(h ^ (type.ordinal() + 1) * 0xC2B2AE3D27D4EB4FL);
        // Top 53 bits as a double in [0,1)
        return (h >>> 11) * 0x1.0p-53;
    }

    /**
     * @return true if this section is part of a China region, where the flat
     * biomes are picked from the Chinese ones. Whole cells of
     * biome.china-region.size sections are in or out together, and
     * biome.china-region.frequency is the share of them that are in.
     */
    public boolean isInChinaRegion() {
        int[] warped = getWarpedSampleBlockCoords();
        float cell = getWarpNoise(tw).chinaRegion.GetNoise(
                warped[0] / (float) sectionWidth,
                warped[1] / (float) sectionWidth
        );
        // CellValue only tells cells apart, so mix in the world seed
        long h = mix64(Float.floatToIntBits(cell) * 0x9E3779B97F4A7C15L + tw.getSeed());
        h = mix64(h ^ 0x1D8E4F2A9C6B7035L);
        return (h >>> 11) * 0x1.0p-53 < TConfig.c.BIOME_CHINA_REGION_FREQUENCY;
    }

    /**
     * A value in [0,1) for swapping a biome that selectBiome already picked
     * for a rarer variant of it. Every section of the same biome region gets
     * the same value (with the legacy layout each section rolls on its own),
     * so neighbouring sections of one region always swap together. Different
     * salts give independent rolls. Nothing here touches the section's own
     * random, so other picks never move.
     */
    public double getReplacementRoll(long salt) {
        long h;
        if (useLegacyLayout()) {
            h = mix64(x * 0x9E3779B97F4A7C15L + tw.getSeed());
            h = mix64(h ^ z * 0xC2B2AE3D27D4EB4FL);
        }
        else {
            int[] warped = getWarpedSampleBlockCoords();
            float cell = getWarpNoise(tw).region.GetNoise(
                    warped[0] / (float) sectionWidth,
                    warped[1] / (float) sectionWidth
            );
            h = mix64(Float.floatToIntBits(cell) * 0x9E3779B97F4A7C15L + tw.getSeed());
        }
        h = mix64(h ^ salt);
        return (h >>> 11) * 0x1.0p-53;
    }

    /** MurmurHash3 64-bit finaliser: spreads every input bit over the output. */
    private static long mix64(long h) {
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }

    /**
     * Returns a safely shifted centre used only for dominance comparisons.
     * Bounds and cache ownership still use the physical section.
     */
    private @NotNull SimpleLocation getDominanceCenter() {
        SimpleLocation center = getCenter();
        if (useLegacyLayout()) {
            return center;
        }
        BiomeWarpNoise noise = getWarpNoise(tw);
        double maxShift = sectionWidth * DOMINANCE_CENTER_SHIFT_FACTOR;

        int shiftedX = center.getX()
                + (int) Math.round(noise.centerX.GetNoise(center.getX(), center.getZ()) * maxShift);
        int shiftedZ = center.getZ()
                + (int) Math.round(noise.centerZ.GetNoise(center.getX(), center.getZ()) * maxShift);

        return new SimpleLocation(shiftedX, 0, shiftedZ);
    }

    /**
     * @return the width * width closest biome sections to this block point.
     */
    public static @NotNull Collection<BiomeSection> getSurroundingSections(TerraformWorld tw,
                                                                           int width,
                                                                           int blockX,
                                                                           int blockZ)
    {
        BiomeSection homeSection = BiomeBank.getBiomeSectionFromBlockCoords(tw, blockX, blockZ);
        Collection<BiomeSection> sections = new ArrayList<>();

        SimpleLocation center = homeSection.getCenter();
        int startX, startZ;
        if (width % 2 == 1) {
            startX = startZ = -width / 2;
        }
        else {
            startX = blockX >= center.getX() ? -width / 2 - 1 : -width / 2;
            startZ = blockZ >= center.getZ() ? -width / 2 - 1 : -width / 2;
        }

        for (int rx = startX; rx < startX + width; rx++) {
            for (int rz = startZ; rz < startZ + width; rz++) {
                sections.add(homeSection.getRelative(rx, rz));
            }
        }

        if (sections.size() != width * width) {
            TerraformGeneratorPlugin.logger.error("Section size was not " + (width * width) + ".");
        }

        return sections;
    }

    /**
     * @return the four closest biome sections to this block point
     */
    public static @NotNull Collection<BiomeSection> getSurroundingSections(TerraformWorld tw, int blockX, int blockZ) {
        Collection<BiomeSection> sections = new ArrayList<>();

        BiomeSection homeBiome = BiomeBank.getBiomeSectionFromBlockCoords(tw, blockX, blockZ);
        sections.add(homeBiome);

        SimpleLocation center = homeBiome.getCenter();
        if (blockX >= center.getX()) {
            if (blockZ >= center.getZ()) {
                sections.add(homeBiome.getRelative(1, 0));
                sections.add(homeBiome.getRelative(1, 1));
                sections.add(homeBiome.getRelative(0, 1));
            }
            else {
                sections.add(homeBiome.getRelative(1, 0));
                sections.add(homeBiome.getRelative(1, -1));
                sections.add(homeBiome.getRelative(0, -1));
            }
        }
        else {
            if (blockZ >= center.getZ()) {
                sections.add(homeBiome.getRelative(-1, 0));
                sections.add(homeBiome.getRelative(-1, 1));
                sections.add(homeBiome.getRelative(0, 1));
            }
            else {
                sections.add(homeBiome.getRelative(-1, 0));
                sections.add(homeBiome.getRelative(-1, -1));
                sections.add(homeBiome.getRelative(0, -1));
            }

        }
        return sections;
    }

    /**
     * @return the section that owns this block. Its biome is always the one
     * BiomeBank.calculateHeightIndependentBiome returns here. Outside the
     * legacy layout this is the block's own section if it has the winning
     * biome, otherwise a section of the winning biome whose centre is within
     * sqrt(2) section widths of the block, like with the old layout (features
     * such as mountain peaks are centred on it).
     */
    public static @NotNull BiomeSection getMostDominantSection(@NotNull TerraformWorld tw, int x, int z) {
        if (useLegacyLayout()) {
            return getMostDominantSectionLegacy(tw, x, z);
        }
        return BiomeVote.at(tw, x, z).getWinningSection(tw);
    }

    /**
     * How firmly a biome holds this block: (its vote - the best other biome's
     * vote) / all votes. Positive inside the biome, exactly 0 on its border,
     * 1 where no other biome has any say, negative outside it.
     * Not meaningful in the legacy layout.
     */
    public static double getBiomeVoteMargin(@NotNull TerraformWorld tw, @NotNull BiomeBank biome, int x, int z) {
        return BiomeVote.at(tw, x, z).getMargin(biome);
    }

    /**
     * Like {@link #getBiomeVoteMargin}, but scaled up in the middle of small
     * patches of the biome, so they can still reach a full edge factor. Exactly
     * 0 on the biome's border. Not meaningful in the legacy layout.
     */
    public static double getBiomeEdgeMargin(@NotNull TerraformWorld tw, @NotNull BiomeBank biome, int x, int z) {
        return BiomeVote.at(tw, x, z).getEdgeMargin(biome);
    }

    /**
     * Like {@link #getBiomeEdgeMargin(TerraformWorld, BiomeBank, int, int)},
     * treating a group of biomes as one, so there's no edge between them
     */
    public static double getBiomeEdgeMargin(@NotNull TerraformWorld tw, @NotNull Set<BiomeBank> group, int x, int z) {
        return BiomeVote.at(tw, x, z).getEdgeMargin(group);
    }

    /**
     * @return the dry biome with the strongest vote at this block, or null if
     * no dry biome reaches it. Not meaningful in the legacy layout.
     */
    public static @Nullable BiomeBank getStrongestDryBiome(@NotNull TerraformWorld tw, int x, int z) {
        return BiomeVote.at(tw, x, z).getStrongestDryBiome();
    }

    private static @NotNull BiomeSection getMostDominantSectionLegacy(@NotNull TerraformWorld tw, int x, int z) {

        double dither = TConfig.c.BIOME_DITHER;
        Random locationBasedRandom = new Random(Objects.hash(tw.getSeed(), x, z));
        SimpleLocation target = new SimpleLocation(x, 0, z);
        BiomeSection homeSection = BiomeBank.getBiomeSectionFromBlockCoords(tw, x, z);

        // Use the safely shifted dominance centre for this optimisation.
        if (target.distanceSqr(homeSection.getDominanceCenter()) <= dominanceThresholdSquared) {
            return homeSection;
        }

        Collection<BiomeSection> sections = BiomeSection.getSurroundingSections(tw, x, z);
        BiomeSection mostDominant = homeSection;

        for (BiomeSection sect : sections) {
            float dom = (float) (sect.getDominance(target) + GenUtils.randDouble(locationBasedRandom, -dither, dither));

            if (dom > mostDominant.getDominance(target) + GenUtils.randDouble(locationBasedRandom, -dither, dither)) {
                mostDominant = sect;
            }
        }

        return mostDominant;
    }

    protected void doCalculations() {
        this.radius = GenUtils.randInt(getSectionRandom(), minSize / 2, 5 * minSize / 4);
        this.shapeNoise = new FastNoise(Objects.hash(tw.getSeed(), x, z));
        shapeNoise.SetNoiseType(NoiseType.SimplexFractal);
        shapeNoise.SetFractalOctaves(3);
        shapeNoise.SetFrequency(0.01f);
        this.biome = this.parseBiomeBank();

        double[] vote = BiomeVote.sectionVoteShape(tw, x, z);
        this.voteCenterX = vote[0];
        this.voteCenterZ = vote[1];
        this.voteRadiusSq = vote[2] * vote[2];
        this.voteInvRadiusSq = 1 / this.voteRadiusSq;
    }

    public @NotNull Random getSectionRandom() {
        return new Random(Objects.hash(tw.getSeed(), x, z));
    }

    public @NotNull Random getSectionRandom(int multiplier) {
        return new Random((long) multiplier * Objects.hash(tw.getSeed(), x, z));
    }

    public @NotNull BiomeSection getRelative(int x, int z) {
        return BiomeBank.getBiomeSectionFromSectionCoords(this.tw, this.x + x, this.z + z, true);
    }

    public @NotNull BiomeSection getRelative(BiomeSubSection subSect) {
        return getRelative(subSect.relX, subSect.relZ);
    }

    public @NotNull BiomeBank getBiomeBank() {
        assert biome != null;
        return biome;
    }

    private @NotNull BiomeBank parseBiomeBank() {
        int[] warped = getWarpedSampleBlockCoords();
        int sampleSectionX = warped[0] >> bitshifts;
        int sampleSectionZ = warped[1] >> bitshifts;

        temperature = 3f * 2.5f * tw.getTemperatureOctave().GetNoise(sampleSectionX, sampleSectionZ);
        moisture = 3f * 2.5f * tw.getMoistureOctave().GetNoise(sampleSectionX, sampleSectionZ);

        return BiomeBank.selectBiome(
                this,
                temperature,
                moisture
        );
    }

    /**
     * Will be used to calculate which biome section has dominance in a certain
     * block
     */
    public float getDominance(@NotNull SimpleLocation target) {
        return getDominanceBasedOnRadius(target.getX(), target.getZ());
    }

    public float getDominanceBasedOnRadius(int blockX, int blockZ) {
        SimpleLocation center = this.getDominanceCenter();

        int xOffset = center.getX() - blockX;
        int zOffset = center.getZ() - blockZ;

        double equationResult = Math.pow(xOffset, 2) / Math.pow(radius, 2)
                                + Math.pow(zOffset, 2) / Math.pow(radius, 2)
                                + (useLegacyLayout() ? 0.7 : 0.9) * shapeNoise.GetNoise(xOffset, zOffset);

        return (float) (1 - equationResult);
    }

    public @NotNull SimpleLocation getCenter() {
        int x = ((this.x << bitshifts)) + sectionWidth / 2;
        int z = ((this.z << bitshifts)) + sectionWidth / 2;
        return new SimpleLocation(x, 0, z);
    }

    /**
     * @return Block coords of lowest coord pair in the section's square
     */
    public @NotNull SimpleLocation getLowerBounds() {
        int x = ((this.x << bitshifts));
        int z = ((this.z << bitshifts));
        return new SimpleLocation(x, 0, z);
    }

    /**
     * @return Block coords of highest coord pair in the section's square
     */
    public @NotNull SimpleLocation getUpperBounds() {
        int x = ((this.x << bitshifts)) + sectionWidth;
        int z = ((this.z << bitshifts)) + sectionWidth;
        return new SimpleLocation(x, 0, z);
    }

    /**
     * @param radius in biomesection coords
     * @return surrounding biome sections at radius distance away
     */
    public @NotNull Collection<BiomeSection> getRelativeSurroundingSections(int radius) {
        if (radius == 0) {
            BiomeSection target = this;
            return List.of(target);
        }
        //     xxxxx
        // xxx  x   x
        // xox  x o x
        // xxx  x   x
        //     xxxxx
        ArrayList<BiomeSection> candidates = new ArrayList<>();

        // Lock rX, iterate rZ
        for (int rx : new int[] {-radius, radius}) {
            for (int rz = -radius; rz <= radius; rz++) {
                candidates.add(this.getRelative(rx, rz));
            }
        }

        // Lock rZ, iterate rX
        for (int rz : new int[] {-radius, radius}) {
            for (int rx = 1 - radius; rx <= radius - 1; rx++) {
                candidates.add(this.getRelative(rx, rz));
            }
        }

        return candidates;
    }

    /**
     * @return the subsection within this biome section that the coordinates belong in.
     * Works even if the coords are outside the biome section.
     *
     * 12/6/2025 WHAT THE FUCK IS THIS
     */
    public @NotNull BiomeSubSection getSubSection(int rawX, int rawZ) {
        // if(new BiomeSection(tw, rawX, rawZ).equals(this)) {
        SimpleLocation sectionCenter = this.getCenter();
        int relXFromCenter = rawX - sectionCenter.getX();
        int relZFromCenter = rawZ - sectionCenter.getZ();

        if (relXFromCenter > 0) {
            if (relXFromCenter >= Math.abs(relZFromCenter)) {
                return BiomeSubSection.POSITIVE_X;
            }
        }

        if (relXFromCenter <= 0) {
            if (Math.abs(relXFromCenter) >= Math.abs(relZFromCenter)) {
                return BiomeSubSection.NEGATIVE_X;
            }
        }

        if (relZFromCenter > 0) {
            if (relZFromCenter >= Math.abs(relXFromCenter)) {
                return BiomeSubSection.POSITIVE_Z;
            }
        }

        if (relZFromCenter <= 0) {
            if (Math.abs(relZFromCenter) >= Math.abs(relXFromCenter)) {
                return BiomeSubSection.NEGATIVE_Z;
            }
        }

        return BiomeSubSection.NONE;

        // }

    }

    @Override
    public int hashCode() {
        int prime = 13;
        int result = 5;

        result = prime * result + x;
        result = prime * result + z;
        result = prime * result + tw.getName().hashCode();

        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof BiomeSection other) {
            // Not by name, as a world can be deleted and made again with another seed
            return this.tw == other.tw
                   && this.x == other.x
                   && this.z == other.z;
        }
        return false;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }

    @Override
    public @NotNull String toString() {
        return "(" + x + "," + z + ")";
    }

    public @NotNull BiomeClimate getClimate() {
        return BiomeClimate.selectClimate(temperature, moisture);
    }

    public float getTemperature() {
        return temperature;
    }

    public float getMoisture() {
        return moisture;
    }

    public TerraformWorld getTw() {
        return tw;
    }

    public double getOceanLevel() {
        int[] warped = getWarpedSampleBlockCoords();
        return tw.getOceanicNoise().GetNoise(
                warped[0] >> bitshifts,
                warped[1] >> bitshifts
        ) * NOISE_LEVEL_SCALE;
    }

    public double getMountainLevel() {
        int[] warped = getWarpedSampleBlockCoords();
        return tw.getMountainousNoise().GetNoise(
                warped[0] >> bitshifts,
                warped[1] >> bitshifts
        ) * NOISE_LEVEL_SCALE;
    }
}

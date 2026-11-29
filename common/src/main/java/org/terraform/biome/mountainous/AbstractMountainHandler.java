package org.terraform.biome.mountainous;

import org.bukkit.block.BlockFace;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.*;
import org.terraform.coregen.HeightMap;
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.utils.BlockUtils;
import org.terraform.utils.GenUtils;
import org.terraform.utils.datastructs.ConcurrentLRUCache;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

public abstract class AbstractMountainHandler extends BiomeHandler {

    protected double getPeakMultiplier(@NotNull BiomeSection section, @NotNull Random sectionRandom)
    {
        boolean surroundedByMountains = true;

        // Check direct faces, not diagonals
        for (BlockFace face: BlockUtils.directBlockFaces) {
            switch(section.getRelative(face.getModX(), face.getModZ()).getBiomeBank().getType()){
                case MOUNTAINOUS, HIGH_MOUNTAINOUS -> { }
                default -> surroundedByMountains = false;
            }
        }

        double lowerBound, upperBound;
        if(surroundedByMountains){
            lowerBound = TConfig.c.BIOME_MOUNTAINOUS_BESIDE_MOUNT_PEAK_MIN;
            upperBound = TConfig.c.BIOME_MOUNTAINOUS_BESIDE_MOUNT_PEAK_MAX;
        }else{
            lowerBound = TConfig.c.BIOME_MOUNTAINOUS_BESIDE_NORMAL_PEAK_MIN;
            upperBound = TConfig.c.BIOME_MOUNTAINOUS_BESIDE_NORMAL_PEAK_MAX;
        }

        return GenUtils.randDouble(sectionRandom, lowerBound, upperBound);
    }

    /**
     * One mountain section's peak: moved off the section's centre so peaks
     * don't line up on the section grid, with that section's own height
     */
    private record Peak(int sectionX, int sectionZ, double x, double z, double multiplier) {}

    // Peaks per section. Working one out looks at the section's neighbours, and
    // every column near a mountain range needs the peaks of up to 25 sections.
    private static final ConcurrentLRUCache<BiomeSection, Optional<Peak>> PEAKS = new ConcurrentLRUCache<>(
            "mountainPeaks",
            4096,
            AbstractMountainHandler::calculatePeak
    );

    // How far a peak can move from its section's centre, as a fraction of the section width
    private static final double PEAK_JITTER = 0.35;
    // Ridge crests are this wide compared to the cone around a peak
    private static final double RIDGE_WIDTH = 0.8;
    // Chance that two neighbouring mountain sections are joined by a ridge
    private static final int RIDGE_CHANCE_SIDE = 80;
    private static final int RIDGE_CHANCE_DIAGONAL = 45;

    private static @NotNull Optional<Peak> calculatePeak(@NotNull BiomeSection section) {
        BiomeType type = section.getBiomeBank().getType();
        if ((type != BiomeType.MOUNTAINOUS && type != BiomeType.HIGH_MOUNTAINOUS)
            || !(section.getBiomeBank().getHandler() instanceof AbstractMountainHandler handler))
        {
            return Optional.empty();
        }
        double multiplier = handler.getPeakMultiplier(section, section.getSectionRandom());
        Random jitter = section.getSectionRandom(59317);
        SimpleLocation center = section.getCenter();
        double maxShift = BiomeSection.sectionWidth * PEAK_JITTER;
        return Optional.of(new Peak(section.getX(),
                section.getZ(),
                center.getX() + GenUtils.randDouble(jitter, -maxShift, maxShift),
                center.getZ() + GenUtils.randDouble(jitter, -maxShift, maxShift),
                multiplier
        ));
    }

    /**
     * Mountain height calculation works by taking the BiomeSection
     * center, then multiplying current height to peak at that location.
     * <br>
     * Outside the legacy layout, every mountain section nearby adds a cone
     * around its (off-centre) peak, and neighbouring mountain sections are
     * joined by ridges that dip into a saddle between them. Each column takes
     * the highest of those, so a range of mountain sections becomes connected
     * ridgelines instead of a grid of separate peaks.
     */
    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        if (BiomeSection.useLegacyLayout()) {
            return calculateLegacyHeight(tw, x, z);
        }

        double height = HeightMap.CORE.getHeight(tw, x, z);
        // Double attrition height
        height += HeightMap.ATTRITION.getHeight(tw, x, z);

        double sectionWidth = BiomeSection.sectionWidth;
        double coneRadius = 1.42 * sectionWidth;
        double ridgeRadius = coneRadius * RIDGE_WIDTH;

        BiomeSection home = BiomeBank.getBiomeSectionFromBlockCoords(tw, x, z);
        List<Peak> peaks = new ArrayList<>();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                PEAKS.get(home.getRelative(dx, dz)).ifPresent(peaks::add);
            }
        }

        double heightMultiplier = 0;
        for (int i = 0; i < peaks.size(); i++) {
            Peak a = peaks.get(i);
            double distance = Math.hypot(x - a.x(), z - a.z());
            heightMultiplier = Math.max(heightMultiplier,
                    a.multiplier() * Math.max(0, coneRadius - distance) / sectionWidth);

            for (int j = i + 1; j < peaks.size(); j++) {
                Peak b = peaks.get(j);
                int gapX = Math.abs(a.sectionX() - b.sectionX());
                int gapZ = Math.abs(a.sectionZ() - b.sectionZ());
                if (gapX > 1 || gapZ > 1) {
                    continue;
                }
                // Seeded from the pair, so both ends agree on the ridge
                Random ridgeRand = tw.getHashedRand(31 * Math.min(a.sectionX(), b.sectionX())
                                                    + Math.max(a.sectionX(), b.sectionX()),
                        31 * Math.min(a.sectionZ(), b.sectionZ()) + Math.max(a.sectionZ(), b.sectionZ()),
                        (gapX + gapZ) * 7919
                );
                int ridgeChance = gapX + gapZ == 2 ? RIDGE_CHANCE_DIAGONAL : RIDGE_CHANCE_SIDE;
                if (!GenUtils.chance(ridgeRand, ridgeChance, 100)) {
                    continue;
                }
                double saddleDip = GenUtils.randDouble(ridgeRand, 0.15, 0.35);

                // Closest point on the ridge line between the two peaks
                double segX = b.x() - a.x();
                double segZ = b.z() - a.z();
                double lengthSq = segX * segX + segZ * segZ;
                double t = lengthSq == 0 ? 0 : ((x - a.x()) * segX + (z - a.z()) * segZ) / lengthSq;
                t = Math.max(0, Math.min(1, t));
                double ridgeDistance = Math.hypot(x - (a.x() + t * segX), z - (a.z() + t * segZ));

                double crest = (a.multiplier() + (b.multiplier() - a.multiplier()) * t)
                               * (1 - saddleDip * 4 * t * (1 - t));
                heightMultiplier = Math.max(heightMultiplier,
                        crest * Math.max(0, ridgeRadius - ridgeDistance) / sectionWidth);
            }
        }

        //Now, we need to "connect" the heights of adjacent mountains/oceans.
        // Check the biomesection closest to this one, and MIN the heightMultiplier
        // depending on what biome it is
        BiomeSection sect = home;
        if (sect.getBiomeBank().getType() != BiomeType.MOUNTAINOUS) {
            sect = BiomeSection.getMostDominantSection(tw, x, z);
        }
        switch(sect.getRelative(sect.getSubSection(x,z)).getBiomeBank().getType()){
            case OCEANIC, DEEP_OCEANIC ->
                heightMultiplier = Math.min(heightMultiplier, TConfig.c.BIOME_MOUNTAINOUS_CONNECTOR_OCEAN_MULT);
            case MOUNTAINOUS, HIGH_MOUNTAINOUS ->
                heightMultiplier = Math.max(heightMultiplier, TConfig.c.BIOME_MOUNTAINOUS_CONNECTOR_MOUNT_MULT);
        }

        // A mountain biome can reach well into a neighbouring section, far
        // from any peak, where the multiplier gets close to 0 and would dig a
        // pit down towards the bottom of the world. Never let the mountain drop
        // below the land it rises from there.
        heightMultiplier = Math.max(1, heightMultiplier);

        height = height * heightMultiplier;

        height = limitSigmoid(height, TerraformGeneratorPlugin.injector.getMaxY() - 20);

        return height;
    }

    /**
     * The original single cone around the section's exact centre, kept as it
     * was so legacy layout worlds keep generating the same mountains
     */
    private double calculateLegacyHeight(@NotNull TerraformWorld tw, int x, int z) {

        double height = HeightMap.CORE.getHeight(tw, x, z);

        // Let mountains cut into adjacent sections.
        double maxMountainRadius = BiomeSection.sectionWidth;
        // Double attrition height
        height += HeightMap.ATTRITION.getHeight(tw, x, z);

        BiomeSection sect = BiomeBank.getBiomeSectionFromBlockCoords(tw, x, z);
        if (sect.getBiomeBank().getType() != BiomeType.MOUNTAINOUS) {
            sect = BiomeSection.getMostDominantSection(tw, x, z);
        }

        Random sectionRand = sect.getSectionRandom();
        double maxPeak = getPeakMultiplier(sect, sectionRand);

        // Let's just not offset the peak. This seems to give a better result.
        SimpleLocation mountainPeak = sect.getCenter();

        // Never below 0: a peak further than 1.42 section widths away must not
        // turn the height negative.
        double distFromPeak = Math.max(0, (1.42 * maxMountainRadius)
                              - Math.sqrt(Math.pow(x - mountainPeak.getX(), 2)
                             + Math.pow(z - mountainPeak.getZ(),2)));

        double heightMultiplier = maxPeak * (distFromPeak / maxMountainRadius);
        //Now, we need to "connect" the heights of adjacent mountains/oceans.
        // Check the biomesection closest to this one, and MIN the heightMultiplier
        // depending on what biome it is
        switch(sect.getRelative(sect.getSubSection(x,z)).getBiomeBank().getType()){
            case OCEANIC, DEEP_OCEANIC ->
                heightMultiplier = Math.min(heightMultiplier, TConfig.c.BIOME_MOUNTAINOUS_CONNECTOR_OCEAN_MULT);
            case MOUNTAINOUS, HIGH_MOUNTAINOUS ->
                heightMultiplier = Math.max(heightMultiplier, TConfig.c.BIOME_MOUNTAINOUS_CONNECTOR_MOUNT_MULT);
        }

        height = height * heightMultiplier;

        height = limitSigmoid(height, TerraformGeneratorPlugin.injector.getMaxY() - 20);

        return height;
    }

    //Tapers down the ending height with the Sigmoid function.
    //Guarantees a number below the input limit
    //\frac{1}{1+e^{\left(x-285-6\right)}}
    private double limitSigmoid(double inputY, double limit){
        if(inputY <= limit) return inputY;

        return limit+(inputY-limit)*Math.pow(1.0+Math.exp((inputY-limit-6)),-1);
    }
}

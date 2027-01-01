package org.terraformnether;

import org.bukkit.configuration.ConfigurationSection;

import java.util.logging.Logger;

/**
 * Immutable configuration snapshot for TerraformNether.
 */
public final class NetherConfig {

    private static final double MIXED_FOREST_SPREAD = 0.18;

    private final int topY;
    private final int lavaLevel;
    private final int bedrockThickness;

    private final double horizontalScale;
    private final double verticalScale;
    private final double densityThreshold;
    private final int floorBarrierY;
    private final double floorBarrierStrength;
    private final int roofBarrierY;
    private final double roofBarrierStrength;
    private final double shelfScale;
    private final double shelfBias;
    private final double detailScale;
    private final double detailStrength;

    private final double biomeRegionScale;
    private final double biomeWarpScale;
    private final double biomeWarpAmplitude;

    private final double[] biomeAdvantages;
    private final double mixedForestLevel;
    private final boolean cancelNetherFossils;
    private final boolean cancelRuinedPortals;
    private final boolean logKeptStructures;
    private final boolean clearFortressPaths;
    private final boolean clearBastionPaths;

    private final boolean fileLogging;

    private final double terraceStrength;
    private final Decoration decoration;

    private NetherConfig(
            int topY,
            int lavaLevel,
            int bedrockThickness,
            double horizontalScale,
            double verticalScale,
            double densityThreshold,
            int floorBarrierY,
            double floorBarrierStrength,
            int roofBarrierY,
            double roofBarrierStrength,
            double shelfScale,
            double shelfBias,
            double detailScale,
            double detailStrength,
            double biomeRegionScale,
            double biomeWarpScale,
            double biomeWarpAmplitude,
            double weightNetherWastes,
            double weightCrimsonForest,
            double weightWarpedForest,
            double weightSoulSandValley,
            double weightBasaltDeltas,
            double mixedForestShare,
            boolean cancelNetherFossils,
            boolean cancelRuinedPortals,
            boolean logKeptStructures,
            boolean clearFortressPaths,
            boolean clearBastionPaths,
            boolean fileLogging,
            double terraceStrength,
            Decoration decoration) {
        this.topY = topY;
        this.lavaLevel = lavaLevel;
        this.bedrockThickness = bedrockThickness;
        this.horizontalScale = horizontalScale;
        this.verticalScale = verticalScale;
        this.densityThreshold = densityThreshold;
        this.floorBarrierY = floorBarrierY;
        this.floorBarrierStrength = floorBarrierStrength;
        this.roofBarrierY = roofBarrierY;
        this.roofBarrierStrength = roofBarrierStrength;
        this.shelfScale = shelfScale;
        this.shelfBias = shelfBias;
        this.detailScale = detailScale;
        this.detailStrength = detailStrength;
        this.biomeRegionScale = biomeRegionScale;
        this.biomeWarpScale = biomeWarpScale;
        this.biomeWarpAmplitude = biomeWarpAmplitude;
        this.biomeAdvantages = NetherBiomeProvider.advantages(weightNetherWastes, weightCrimsonForest,
                weightWarpedForest, weightSoulSandValley, weightBasaltDeltas);
        this.mixedForestLevel = mixedForestLevel(mixedForestShare);
        this.cancelNetherFossils = cancelNetherFossils;
        this.cancelRuinedPortals = cancelRuinedPortals;
        this.logKeptStructures = logKeptStructures;
        this.clearFortressPaths = clearFortressPaths;
        this.clearBastionPaths = clearBastionPaths;
        this.fileLogging = fileLogging;
        this.terraceStrength = terraceStrength;
        this.decoration = decoration;
    }

    /**
     * Settings that are missing get their default. Ones that make no sense are replaced or
     * limited, with a warning, as some of them would leave a nether without any ground.
     */
    public static NetherConfig from(ConfigurationSection cfg, Logger logger) {
        Reader in = new Reader(cfg, logger);
        int topY = in.integer("height.top-y", 128, 64, 256);
        int lavaLevel = in.integer("height.lava-level", 32, 1, topY * 3 / 4);
        int bedrockThickness = in.integer("height.bedrock-thickness", 5, 1, 16);

        double horizontalScale = in.decimal("terrain.horizontal-scale", 88.0, 8.0, 2000.0);
        double verticalScale = in.decimal("terrain.vertical-scale", 44.0, 8.0, 2000.0);
        double densityThreshold = in.decimal("terrain.density-threshold", 0.04, -0.4, 0.4);
        int floorBarrierY = in.integer("terrain.floor-barrier-y", 26, 1, topY / 2);
        double floorBarrierStrength = in.decimal("terrain.floor-barrier-strength", 0.95, 0.0, 10.0);
        int roofBarrierY = in.integer("terrain.roof-barrier-y", 102, topY / 2, topY - 1);
        double roofBarrierStrength = in.decimal("terrain.roof-barrier-strength", 1.05, 0.0, 10.0);
        double shelfScale = in.decimal("terrain.shelf-scale", 130.0, 8.0, 5000.0);
        double shelfBias = in.decimal("terrain.shelf-bias", 0.16, -1.0, 1.0);
        double detailScale = in.decimal("terrain.detail-scale", 28.0, 4.0, 2000.0);
        double detailStrength = in.decimal("terrain.detail-strength", 0.14, 0.0, 1.0);

        double biomeRegionScale = in.decimal("biomes.region-scale", 1100.0, 16.0, 100000.0);
        double biomeWarpScale = in.decimal("biomes.warp-scale", 160.0, 16.0, 100000.0);
        double biomeWarpAmplitude = in.decimal("biomes.warp-amplitude", 70.0, 0.0, 10000.0);
        double weightNetherWastes = in.decimal("biomes.weights.nether-wastes", 1.25, 0.01, 100.0);
        double weightCrimsonForest = in.decimal("biomes.weights.crimson-forest", 1.10, 0.01, 100.0);
        double weightWarpedForest = in.decimal("biomes.weights.warped-forest", 0.65, 0.01, 100.0);
        double weightSoulSandValley = in.decimal("biomes.weights.soul-sand-valley", 1.00, 0.01, 100.0);
        double weightBasaltDeltas = in.decimal("biomes.weights.basalt-deltas", 0.90, 0.01, 100.0);
        double mixedForestShare = in.decimal("biomes.mixed-forest-share", 0.18, 0.0, 1.0);

        boolean cancelNetherFossils = cfg.getBoolean("structures.cancel-nether-fossils", true);
        boolean cancelRuinedPortals = cfg.getBoolean("structures.cancel-ruined-portals", true);
        boolean logKeptStructures = cfg.getBoolean("structures.log-kept-structures", false);
        boolean clearFortressPaths = cfg.getBoolean("structures.clear-fortress-paths", true);
        boolean clearBastionPaths = cfg.getBoolean("structures.clear-bastion-paths", true);

        boolean fileLogging = cfg.getBoolean("logging.file-logging", true);

        return new NetherConfig(
                topY,
                lavaLevel,
                bedrockThickness,
                horizontalScale,
                verticalScale,
                densityThreshold,
                floorBarrierY,
                floorBarrierStrength,
                roofBarrierY,
                roofBarrierStrength,
                shelfScale,
                shelfBias,
                detailScale,
                detailStrength,
                biomeRegionScale,
                biomeWarpScale,
                biomeWarpAmplitude,
                weightNetherWastes,
                weightCrimsonForest,
                weightWarpedForest,
                weightSoulSandValley,
                weightBasaltDeltas,
                mixedForestShare,
                cancelNetherFossils,
                cancelRuinedPortals,
                logKeptStructures,
                clearFortressPaths,
                clearBastionPaths,
                fileLogging,
                in.decimal("terrain.terrace-strength", 0.8, 0.0, 1.0),
                Decoration.from(in));
    }

    /**
     * How much there is of each decoration, and how the giant fungi and fossils are spread. 0 is none.
     */
    public record Decoration(
            boolean enabled,
            double giantFungi,
            double giantFungiDistance,
            double twinChance,
            double thickStemChance,
            double crimsonStemThickness,
            double warpedStemThickness,
            double ceilingPatches,
            double vines,
            double plants,
            double lavaFalls,
            double lavaPools,
            double spikes,
            double basaltPillars,
            double basaltColumns,
            double fossils,
            double largeFossilChance,
            double fossilTwinChance,
            double soulFire) {

        private static Decoration from(Reader in) {
            return new Decoration(
                    in.cfg().getBoolean("decoration.enabled", true),
                    amount(in, "giant-fungi", 4.0),
                    in.decimal("decoration.giant-fungi-distance", 30.0, 0.0, 48.0),
                    in.decimal("decoration.giant-fungi-twin-chance", 0.05, 0.0, 0.5),
                    in.decimal("decoration.thick-stem-chance", 0.1, 0.0, 1.0),
                    in.decimal("decoration.crimson-stem-thickness", 0.75, 0.3, 1.0),
                    in.decimal("decoration.warped-stem-thickness", 0.9, 0.3, 1.5),
                    amount(in, "ceiling-patches", 4.0),
                    in.decimal("decoration.vines", 0.30, 0.0, 4.0),
                    amount(in, "plants", 4.0),
                    amount(in, "lava-falls", 4.0),
                    amount(in, "lava-pools", 4.0),
                    amount(in, "spikes", 4.0),
                    in.decimal("decoration.basalt-pillars", 0.5, 0.0, 4.0),
                    amount(in, "basalt-columns", 2.0),
                    amount(in, "fossils", 4.0),
                    in.decimal("decoration.large-fossil-chance", 0.42, 0.0, 1.0),
                    in.decimal("decoration.fossil-twin-chance", 0.1, 0.0, 0.5),
                    in.decimal("decoration.soul-fire", 0.36, 0.0, 4.0));
        }

        private static double amount(Reader in, String name, double max) {
            return in.decimal("decoration." + name, 1.0, 0.0, max);
        }
    }

    /**
     * Reads numbers and warns about every one that isn't used as written.
     */
    private record Reader(ConfigurationSection cfg, Logger logger) {

        int integer(String path, int fallback, int min, int max) {
            // The limits can depend on other settings, so they apply to the default too
            return (int) decimal(path, Math.max(min, Math.min(max, fallback)), min, max);
        }

        double decimal(String path, double fallback, double min, double max) {
            Object raw = cfg.get(path);
            if (raw == null) {
                return fallback;
            }
            if (!(raw instanceof Number number) || Double.isNaN(number.doubleValue())) {
                logger.warning("config.yml: " + path + " is '" + raw + "', which isn't a number. Using " + text(fallback) + ".");
                return fallback;
            }
            double value = number.doubleValue();
            double limited = Math.max(min, Math.min(max, value));
            if (limited != value) {
                logger.warning("config.yml: " + path + " is " + raw + ", but has to be from " + text(min) + " to " + text(max)
                        + ". Using " + text(limited) + ".");
            }
            return limited;
        }

        private static String text(double value) {
            return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
        }
    }

    public int topY() {
        return topY;
    }

    public int lavaLevel() {
        return lavaLevel;
    }

    public int bedrockThickness() {
        return bedrockThickness;
    }

    public double horizontalScale() {
        return horizontalScale;
    }

    public double verticalScale() {
        return verticalScale;
    }

    public double densityThreshold() {
        return densityThreshold;
    }

    public int floorBarrierY() {
        return floorBarrierY;
    }

    public double floorBarrierStrength() {
        return floorBarrierStrength;
    }

    public int roofBarrierY() {
        return roofBarrierY;
    }

    public double roofBarrierStrength() {
        return roofBarrierStrength;
    }

    public double shelfScale() {
        return shelfScale;
    }

    public double shelfBias() {
        return shelfBias;
    }

    public double detailScale() {
        return detailScale;
    }

    public double detailStrength() {
        return detailStrength;
    }

    public double biomeRegionScale() {
        return biomeRegionScale;
    }

    public double biomeWarpScale() {
        return biomeWarpScale;
    }

    public double biomeWarpAmplitude() {
        return biomeWarpAmplitude;
    }

    /**
     * @return how much closer this biome counts as, from its weight
     */
    double biomeAdvantage(int biome) {
        return biomeAdvantages[biome];
    }

    /**
     * @return the noise above which a forest is a mixed one
     */
    double mixedForestLevel() {
        return mixedForestLevel;
    }

    /**
     * Turns the share of the forests into a level of the noise, which is spread like a bell curve.
     */
    private static double mixedForestLevel(double share) {
        if (share <= 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        if (share >= 1.0) {
            return Double.NEGATIVE_INFINITY;
        }
        return MIXED_FOREST_SPREAD * Math.log((1.0 - share) / share);
    }

    public boolean cancelNetherFossils() {
        return cancelNetherFossils;
    }

    public boolean cancelRuinedPortals() {
        return cancelRuinedPortals;
    }

    public boolean logKeptStructures() {
        return logKeptStructures;
    }

    public boolean clearFortressPaths() {
        return clearFortressPaths;
    }

    public boolean clearBastionPaths() {
        return clearBastionPaths;
    }

    public boolean fileLogging() {
        return fileLogging;
    }

    /**
     * @return how flat the steps in the Nether Wastes are, from 0 for smooth slopes to 1
     */
    public double terraceStrength() {
        return terraceStrength;
    }

    public Decoration decoration() {
        return decoration;
    }
}

package org.terraform.main.config;

import org.avarion.yaml.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


@YamlFile(lenient = Leniency.LENIENT)
public class TConfig extends YamlFileInterface {
    public static TConfig c;
    public static void init(final File f) throws IOException {
        if (c == null) {
            YamlConfiguration old = YamlConfiguration.loadConfiguration(f);
            c = new TConfig().load(f);
            c.migrate(old);
            c.save(f); // updates the configuration file to the newest format
        }
    }

    /**
     * Carries over options that were replaced.
     */
    private void migrate(@NotNull ConfigurationSection old) {
        // Veins used to come out much smaller than their size, so there were more of them.
        // Scaling an old count keeps the amount of ore it gave.
        ORE_COAL_MAXVEINNUMBER = scaleVeins(old, "coal", 115, ORE_COAL_MAXVEINNUMBER);
        ORE_IRON_MAXVEINNUMBER = scaleVeins(old, "iron", 73, ORE_IRON_MAXVEINNUMBER);
        ORE_GOLD_MAXVEINNUMBER = scaleVeins(old, "gold", 15, ORE_GOLD_MAXVEINNUMBER);
        ORE_BADLANDSGOLD_MAXVEINNUMBER = scaleVeins(old, "badlandsgold", 15, ORE_BADLANDSGOLD_MAXVEINNUMBER);
        ORE_DIAMOND_MAXVEINNUMBER = scaleVeins(old, "diamond", 16, ORE_DIAMOND_MAXVEINNUMBER);
        ORE_EMERALD_MAXVEINNUMBER = scaleVeins(old, "emerald", 3, ORE_EMERALD_MAXVEINNUMBER);
        ORE_LAPIS_MAXVEINNUMBER = scaleVeins(old, "lapis", 40, ORE_LAPIS_MAXVEINNUMBER);
        ORE_REDSTONE_MAXVEINNUMBER = scaleVeins(old, "redstone", 15, ORE_REDSTONE_MAXVEINNUMBER);
        ORE_COPPER_MAXVEINNUMBER = scaleVeins(old, "copper", 45, ORE_COPPER_MAXVEINNUMBER);
        ORE_GRAVEL_MAXVEINNUMBER = scaleVeins(old, "gravel", 100, ORE_GRAVEL_MAXVEINNUMBER);
        ORE_ANDESITE_MAXVEINNUMBER = scaleVeins(old, "andesite", 110, ORE_ANDESITE_MAXVEINNUMBER);
        ORE_DIORITE_MAXVEINNUMBER = scaleVeins(old, "diorite", 110, ORE_DIORITE_MAXVEINNUMBER);
        ORE_GRANITE_MAXVEINNUMBER = scaleVeins(old, "granite", 110, ORE_GRANITE_MAXVEINNUMBER);
        ORE_TUFF_MAXVEINNUMBER = scaleVeins(old, "tuff", 50, ORE_TUFF_MAXVEINNUMBER);
        ORE_DEEPSLATE_MAXVEINNUMBER = scaleVeins(old, "deepslate", 50, ORE_DEEPSLATE_MAXVEINNUMBER);

        // Badlands mines used to follow the mineshaft option
        if (!old.contains("structures.badlands-mine.spawnratio")) {
            STRUCTURES_BADLANDS_MINE_SPAWNRATIO = old.getDouble("structures.mineshaft.spawnratio",
                    STRUCTURES_BADLANDS_MINE_SPAWNRATIO);
        }
    }

    /**
     * @param current the loaded count, which is the default one if there's only an old one
     */
    private static int scaleVeins(@NotNull ConfigurationSection old, String ore, int oldDefault, int current) {
        String oldKey = "ore." + ore + ".max-vein-count";
        if (old.contains("ore." + ore + ".max-veins") || !(old.get(oldKey) instanceof Number)) {
            return current;
        }
        double count = old.getDouble(oldKey);
        return count <= 0 ? 0 : Math.max(1, (int) Math.round(count * current / oldDefault));
    }

    // -=[HEIGHTMAP]=-
    @YamlKey("heightmap.core-frequency")
    @YamlComment("A higher core frequency causes land height to vary in shorter distance.")
    public float HEIGHT_MAP_CORE_FREQUENCY = 0.003f;
    @YamlKey("heightmap.river-frequency")
    @YamlComment("A higher frequency means thinner, but closer rivers.")
    public float HEIGHT_MAP_RIVER_FREQUENCY = 0.005f;
    @YamlKey("heightmap.rivers-enabled")
    @YamlComment("Set to false to disable rivers entirely.")
    public boolean HEIGHT_MAP_RIVERS_ENABLED = true;
    @YamlKey("heightmap.land-height-amplifier")
    @YamlComment("Multiplies all land above sea level by this number.")
    public float HEIGHT_MAP_LAND_HEIGHT_AMPLIFIER = 1f;
    @YamlKey("heightmap.sea-level")
    @YamlComment("Controls which Y the sea level is at")
    public int HEIGHT_MAP_SEA_LEVEL = 62;
    @YamlKey("heightmap.bedrock-height")
    @YamlComment("The maximum height random bedrock can reach from minimum Y")
    public int HEIGHT_MAP_BEDROCK_HEIGHT = 5;
    @YamlKey("heightmap.bedrock-density")
    @YamlComment("The density of random bedrock above the minimum Y. 100 means zero air gaps, 0 means no bedrock above the base layer.")
    public int HEIGHT_MAP_BEDROCK_DENSITY = 70;
    @YamlKey("heightmap.spawn-flat-radius")
    @YamlComment("Forces a certain radius from 0,0 to have zero rivers and be generally flatter than usual.")
    public int HEIGHT_MAP_SPAWN_FLAT_RADIUS = -1;

    // -=[CLIMATES]=-
    @YamlKey("climate.humid-vegetation.minimum-temperature")
    @YamlComment("For controlling climate, see https://github.com/Hex27/TerraformGenerator/wiki/Biome-Distribution")
    public double CLIMATE_HUMIDVEGETATION_MINTEMP = -0.35d;
    @YamlKey("climate.humid-vegetation.maximum-temperature")
    public double CLIMATE_HUMIDVEGETATION_MAXTEMP = 4d;
    @YamlKey("climate.humid-vegetation.minimum-moisture")
    public double CLIMATE_HUMIDVEGETATION_MINMOIST = 0d;
    @YamlKey("climate.humid-vegetation.maximum-moisture")
    public double CLIMATE_HUMIDVEGETATION_MAXMOIST = 4d;

    @YamlKey("climate.dry-vegetation.minimum-temperature")
    public double CLIMATE_DRYVEGETATION_MINTEMP = -0.35d;
    @YamlKey("climate.dry-vegetation.maximum-temperature")
    public double CLIMATE_DRYVEGETATION_MAXTEMP = 4d;
    @YamlKey("climate.dry-vegetation.minimum-moisture")
    public double CLIMATE_DRYVEGETATION_MINMOIST = -4d;
    @YamlKey("climate.dry-vegetation.maximum-moisture")
    public double CLIMATE_DRYVEGETATION_MAXMOIST = 0d;

    @YamlKey("climate.hot-barren.minimum-temperature")
    public double CLIMATE_HOTBARREN_MINTEMP = 1d;
    @YamlKey("climate.hot-barren.maximum-temperature")
    public double CLIMATE_HOTBARREN_MAXTEMP = 4d;
    @YamlKey("climate.hot-barren.minimum-moisture")
    public double CLIMATE_HOTBARREN_MINMOIST = -4d;
    @YamlKey("climate.hot-barren.maximum-moisture")
    public double CLIMATE_HOTBARREN_MAXMOIST = -1d;

    @YamlKey("climate.cold.minimum-temperature")
    public double CLIMATE_COLD_MINTEMP = -4d;
    @YamlKey("climate.cold.maximum-temperature")
    public double CLIMATE_COLD_MAXTEMP = -0.5d;
    @YamlKey("climate.cold.minimum-moisture")
    public double CLIMATE_COLD_MINMOIST = -4d;
    @YamlKey("climate.cold.maximum-moisture")
    public double CLIMATE_COLD_MAXMOIST = 4d;

    @YamlKey("climate.snowy.minimum-temperature")
    public double CLIMATE_SNOWY_MINTEMP = -4d;
    @YamlKey("climate.snowy.maximum-temperature")
    public double CLIMATE_SNOWY_MAXTEMP = -2.7d;
    @YamlKey("climate.snowy.minimum-moisture")
    public double CLIMATE_SNOWY_MINMOIST = -4d;
    @YamlKey("climate.snowy.maximum-moisture")
    public double CLIMATE_SNOWY_MAXMOIST = 4d;

    // -=[BIOMES]=-
    // Biome globals
    @YamlKey("biome.force.radius")
    @YamlComment("Forces the blocks around 0,0 to be this biome. ROUNDS UP to the nearest biome section size. Does not disable rivers or beaches. Set to 0 to disable this.")
    public int BIOME_FORCE_RADIUS = 0;
    @YamlKey("biome.force.force-type")
    public String BIOME_FORCED_BIOME = "PLAINS";
    @YamlKey("biome.temperature-frequency")
    @YamlComment("High numbers make temperature vary more erratically (i.e. smaller & closer cold/hot biomes)")
    public float BIOME_TEMPERATURE_FREQUENCY = 0.008f;
    @YamlKey("biome.moisture-frequency")
    @YamlComment("High numbers make moisture vary more erratically (i.e. smaller & closer dry/vegetation biomes)")
    public float BIOME_MOISTURE_FREQUENCY = 0.008f;
    @YamlKey("biome.mountainous-threshold")
    @YamlComment("Decrease to make mountain ranges wider")
    public float BIOME_MOUNTAINOUS_THRESHOLD = 10.5f;
    @YamlKey("biome.highmountains-threshold")
    @YamlComment("Threshold for mountain cores. Decrease this number if you want more mountains to count as cores. May make very sharp changes in land.")
    public float BIOME_HIGH_MOUNTAINOUS_THRESHOLD = 20.5f;
    @YamlComment("How much rarer mountains are in hot barren climates (desert, badlands), from 0.0 to 0.95 (higher values are treated as 0.95). 0 means as common as anywhere else. Raises the mountain and high-mountain thresholds this fraction of the way towards the strongest possible mountain noise, so only the strongest peaks qualify. The default 0.7 makes them roughly 100x rarer (around 0.2-0.35% of hot barren sections depending on the seed, about half of those high mountains).")
    @YamlKey("biome.hotbarren-mountain-rarity")
    public double BIOME_HOTBARREN_MOUNTAIN_RARITY = 0.7d;
    @YamlKey("biome.mountainous-frequency")
    @YamlComment("Increase this number if you want more mountains, but narrower clusters. In general, if you want to change the width/height of mountain ranges, you should tune both mountainous thresholds and this frequency.")
    public double BIOME_MOUNTAINOUS_FREQUENCY = 0.05d;
    @YamlKey("biome.mountainous-normal-peak-max")
    @YamlComment("Maximum multiplier for the sides of each mountain which tend to connect to flat land. Higher number makes a taller core.")
    public float BIOME_MOUNTAINOUS_BESIDE_NORMAL_PEAK_MAX = 1.6f;
    @YamlKey("biome.mountainous-normal-peak-min")
    @YamlComment("Minimum multiplier for the sides of each mountain.")
    public float BIOME_MOUNTAINOUS_BESIDE_NORMAL_PEAK_MIN = 1.4f;
    @YamlKey("biome.mountainous-mount-peak-max")
    @YamlComment("Maximum multiplier for the core of each mountain. Higher numbers make the apex of each mountain possibly taller.")
    public float BIOME_MOUNTAINOUS_BESIDE_MOUNT_PEAK_MAX = 2.7f;
    @YamlKey("biome.mountainous-mount-peak-min")
    @YamlComment("Minimum multiplier for the core of each mountain.")
    public float BIOME_MOUNTAINOUS_BESIDE_MOUNT_PEAK_MIN = 2f;
    @YamlKey("biome.mountainous-beside-ocean-connector-mult")
    @YamlComment("Special multiplier for controlling how mountains connect to oceans. Make this higher if you want mountains to cut off more sharply into oceans.")
    public float BIOME_MOUNTAINOUS_CONNECTOR_OCEAN_MULT = 1.25f;
    @YamlKey("biome.mountainous-mount-connector-mult")
    @YamlComment("Special multiplier for how mountains connect to each other. Make this larger if you want mountains to be taller between each other.")
    public float BIOME_MOUNTAINOUS_CONNECTOR_MOUNT_MULT = 1.7f;
    @YamlKey("biome.oceanic-frequency")
    @YamlComment("Increase this number if you want smaller oceans that are more closely packed together.")
    public float BIOME_OCEANIC_FREQUENCY = 0.05f;
    @YamlKey("biome.oceanic-threshold")
    @YamlComment("Decrease this number if you want wider oceans.")
    public float BIOME_OCEANIC_THRESHOLD = 22f;
    @YamlKey("biome.cave.crystalline-cluster.separation")
    @YamlComment("Average distance between each cluster")
    public int BIOME_CAVE_CRYSTALLINECLUSTER_SEPARATION = 86;
    @YamlKey("biome.cave.crystalline-cluster.separation-maxpertub")
    @YamlComment("Maximum variance of separation. Increase this number if you want the distribution to be more random")
    public double BIOME_CAVE_CRYSTALLINECLUSTER_MAXPERTUB = 0.37f;
    @YamlKey("biome.cave.crystalline-cluster.minsize")
    @YamlComment("Minimum radius of the cluster")
    public int BIOME_CAVE_CRYSTALLINECLUSTER_MINSIZE = 7;
    @YamlKey("biome.cave.crystalline-cluster.maxsize")
    @YamlComment("Maximum radius of the cluster")
    public int BIOME_CAVE_CRYSTALLINECLUSTER_MAXSIZE = 11;
    @YamlKey("biome.cave.fluid-cluster.minsize")
    public int BIOME_CAVE_FLUIDCLUSTER_MINSIZE = 7;
    @YamlKey("biome.cave.fluid-cluster.maxsize")
    public int BIOME_CAVE_FLUIDCLUSTER_MAXSIZE = 11;
    @YamlKey("biome.cave.dripstone-cluster.separation")
    public int BIOME_CAVE_DRIPSTONECLUSTER_SEPARATION = 64;
    @YamlKey("biome.cave.dripstone-cluster.separation-maxpertub")
    public double BIOME_CAVE_DRIPSTONECLUSTER_MAXPERTUB = 0.35d;
    @YamlKey("biome.cave.dripstone-cluster.minsize")
    public int BIOME_CAVE_DRIPSTONECLUSTER_MINSIZE = 5;
    @YamlKey("biome.cave.dripstone-cluster.maxsize")
    public int BIOME_CAVE_DRIPSTONECLUSTER_MAXSIZE = 11;

    @YamlComment("Decrease the number to make lush caves smaller")
    @YamlKey("biome.cave.lush-cluster.threshold")
    public float BIOME_CAVE_LUSH_THRESHOLD = 0.68f;

    @YamlComment("Decrease the number to make lush caves more spaced out AND bigger")
    @YamlKey("biome.cave.lush-cluster.frequency")
    public float BIOME_CAVE_LUSH_FREQUENCY = 0.010f;

    @YamlComment("Chance for each lush cave (and each large lush cave) to be a Blueshroom Cave instead: a taller cavern of blue grass, giant glowing warped mushrooms and no hostile mobs. Set to 0 to turn Blueshroom Caves off.")
    @YamlKey("biome.cave.blueshroom-cluster.lush-replace-chance")
    public double BIOME_CAVE_BLUESHROOM_LUSH_REPLACE_CHANCE = 0.04d;

    @YamlComment("Chance for each crystalline cave cluster to be an Amethyst Cave instead: a geode with calcite and smooth basalt walls, budding amethyst, every size of amethyst bud and tinted glass crystals. Set to 0 to turn Amethyst Caves off.")
    @YamlKey("biome.cave.amethyst-cluster.crystalline-replace-chance")
    public double BIOME_CAVE_AMETHYST_REPLACE_CHANCE = 0.06d;

    @YamlComment("Chance for each dripstone cave cluster to be a Sculk-infested Dripstone cave instead: dripstone with sculk spreading over it, sculk veins, sensors and the odd catalyst (no shriekers, so no wardens). Set to 0 to turn them off.")
    @YamlKey("biome.cave.sculk-dripstone-cluster.dripstone-replace-chance")
    public double BIOME_CAVE_SCULK_DRIPSTONE_REPLACE_CHANCE = 0.05d;

    @YamlComment("Decrease the number to make sulfur caves smaller")
    @YamlKey("biome.cave.sulfur-cluster.threshold")
    public float BIOME_CAVE_SULFUR_THRESHOLD = 0.8f;

    @YamlComment("Decrease the number to make sulfur caves more spaced out AND bigger")
    @YamlKey("biome.cave.sulfur-cluster.frequency")
    public float BIOME_CAVE_SULFUR_FREQUENCY = 0.0015f;

    @YamlComment("Chance for a sulfur spring to spawn for each block. Bounded between 0 and 1")
    @YamlKey("biome.cave.sulfur-cluster.spring-chance")
    public double BIOME_CAVE_SULFUR_SPRING_CHANCE = 0.002f;

    @YamlKey("biome.deep-oceanic-threshold")
    @YamlComment("Decrease this if you want fewer shallow oceans.")
    public float BIOME_DEEP_OCEANIC_THRESHOLD = 27f;
    @YamlComment("Average width of a biome region, in biome sections. Neighbouring sections in the same region pick the same biome when their climate allows it, so biomes form large areas instead of a section-sized patchwork. Set to 1 for the old behaviour where every section picks its own biome.")
    @YamlKey("biome.region-size")
    public float BIOME_REGION_SIZE = 5f;
    @YamlComment("Roughness of biome borders: the strength of the finest layer of border warping, as a fraction of a biome section's width (0.08 moves borders by up to about 10 blocks at the default section size). 0 gives smooth borders that only follow the broad warping; values above 0.25 are treated as 0.25. With biome.region-size set to 1 (old layout) this keeps its old meaning: random per-block noise added to section dominance.")
    @YamlKey("biome.dithering")
    public double BIOME_DITHER = 0.08d;
    @YamlComment("Controls the size of each biome. Changing this also changes the distance between each structure. The default 7 means that each biome is 2^7=128 blocks wide.")
    @YamlKey("biome.biomesection-bitshifts")
    public int BIOME_SECTION_BITSHIFTS = 7;
    @YamlKey("biome.clay-deposit-radius")
    @YamlComment("Controls the size of clay deposits inside river beds.")
    public float BIOME_CLAY_DEPOSIT_SIZE = 3f;
    @YamlKey("biome.clay-deposit-chance-out-of-thousand")
    public int BIOME_CLAY_DEPOSIT_CHANCE_OUT_OF_THOUSAND = 3;
    @YamlKey("biome.single.land")
    @YamlComment("Makes all land biomes this biome if it is not disabled. You can find the code name of each biome here: https://github.com/Hex27/TerraformGenerator/blob/master/common/src/main/java/org/terraform/biome/BiomeBank.java")
    public String BIOME_SINGLE_TERRESTRIAL_TYPE = "disabled";
    @YamlKey("biome.single.ocean")
    public String BIOME_SINGLE_OCEAN_TYPE = "disabled";
    @YamlKey("biome.single.deepocean")
    public String BIOME_SINGLE_DEEPOCEAN_TYPE = "disabled";
    @YamlKey("biome.single.mountain")
    public String BIOME_SINGLE_MOUNTAIN_TYPE = "disabled";
    @YamlKey("biome.single.highmountain")
    public String BIOME_SINGLE_HIGHMOUNTAIN_TYPE = "disabled";
    // BIOME_SINGLE_RIVER_TYPE("biome.single.river", "disabled"),
    // BIOME_SINGLE_BEACH_TYPE("biome.single.beach", "disabled"),
    @YamlKey("biome.defaults.flat")
    @YamlComment("It can be possible to disable a biome that may be needed in a climate (i.e. if you disable both badlands and desert). These options control the default biome that spawns instead. Find a list of all biomes here: https://github.com/Hex27/TerraformGenerator/blob/master/common/src/main/java/org/terraform/biome/BiomeBank.java")
    public String BIOME_DEFAULT_FLAT = "PLAINS";
    @YamlKey("biome.defaults.oceanic")
    public String BIOME_DEFAULT_OCEANIC = "OCEAN";
    @YamlKey("biome.defaults.deepoceanic")
    public String BIOME_DEFAULT_DEEPOCEANIC = "DEEP_OCEAN";
    @YamlKey("biome.defaults.mountainous")
    public String BIOME_DEFAULT_MOUNTAINOUS = "ROCKY_MOUNTAINS";
    @YamlKey("biome.defaults.highmountainous")
    public String BIOME_DEFAULT_HIGHMOUNTAINOUS = "JAGGED_PEAKS";
    @YamlKey("biome.defaults.river")
    public String BIOME_DEFAULT_RIVER = "RIVER";
    @YamlKey("biome.defaults.beach")
    public String BIOME_DEFAULT_BEACH = "SANDY_BEACH";

    // Biome specific
    @YamlComment("Each biome climate can spawn a specific pool of biomes. The weight of a biome solely controls its frequency relative to other biomes inside its own climate. For example, if Desert has a weight of 3, and Badlands a weight of 1, every 3 in 4 hot dry biomes will be deserts. Setting a biome's weight to 0 is the same as disabling it. If you want to disable all the biomes in a climate, it may be better to configure climate instead.")
    @YamlKey("biome.rockymountains.weight")
    public int BIOME_ROCKY_MOUNTAINS_WEIGHT = 1;
/*    @YamlKey("biome.windswepthills.weight")
    public int BIOME_WINDSWEPTHILLS_WEIGHT = 1;*/
    @YamlKey("biome.forestedmountains.weight")
    public int BIOME_FORESTED_MOUNTAINS_WEIGHT = 1;
    @YamlKey("biome.badlandsmountains.weight")
    public int BIOME_BADLANDS_MOUNTAINS_WEIGHT = 1;
    @YamlKey("biome.snowymountains.weight")
    public int BIOME_SNOWY_MOUNTAINS_WEIGHT = 1;
    @YamlKey("biome.birchmountains.weight")
    public int BIOME_BIRCH_MOUNTAINS_WEIGHT = 2;
    @YamlComment("Set to 0 to keep worlds made before Cherry Mountains existed generating the same way (with biome.birchmountains.weight left at what it was).")
    @YamlKey("biome.cherrymountains.weight")
    public int BIOME_CHERRY_MOUNTAINS_WEIGHT = 1;
    @YamlKey("biome.paintedhills.weight")
    public int BIOME_PAINTED_HILLS_WEIGHT = 1;
    @YamlKey("biome.shatteredsavanna.weight")
    public int BIOME_SHATTERED_SAVANNA_WEIGHT = 4;
    @YamlKey("biome.desertmountains.weight")
    @YamlComment("This was disabled because it was deemed too goofy. You can turn it back on if you so desire.")
    public int BIOME_DESERT_MOUNTAINS_WEIGHT = 0;
    @YamlKey("biome.desertmountains.place-yellow-concrete")
    @YamlComment("The disabled desert mountains biome spawned yellow concrete and yellow concrete powder. You can disable it here if you turned the biome on.")
    public boolean BIOME_DESERT_MOUNTAINS_YELLOW_CONCRETE = true;
    @YamlKey("biome.desertmountains.place-yellow-concrete-powder")
    public boolean BIOME_DESERT_MOUNTAINS_YELLOW_CONCRETE_POWDER = true;
    @YamlKey("biome.jaggedpeaks.weight")
    public int BIOME_JAGGED_PEAKS_WEIGHT = 1;
    @YamlKey("biome.ocean.weight")
    public int BIOME_OCEAN_WEIGHT = 6;
    @YamlKey("biome.blackocean.weight")
    public int BIOME_BLACK_OCEAN_WEIGHT = 1;
    @YamlKey("biome.coldocean.weight")
    public int BIOME_COLD_OCEAN_WEIGHT = 6;
    @YamlKey("biome.frozenocean.weight")
    public int BIOME_FROZEN_OCEAN_WEIGHT = 6;
    @YamlKey("biome.warmocean.weight")
    public int BIOME_WARM_OCEAN_WEIGHT = 6;
    @YamlKey("biome.humidocean.weight")
    public int BIOME_HUMID_OCEAN_WEIGHT = 6;
    @YamlKey("biome.dryocean.weight")
    public int BIOME_DRY_OCEAN_WEIGHT = 6;
    @YamlKey("biome.coralreefocean.weight")
    public int BIOME_CORALREEF_OCEAN_WEIGHT = 5;
    @YamlKey("biome.deepocean.weight")
    public int BIOME_DEEP_OCEAN_WEIGHT = 7;
    @YamlKey("biome.deepcoldocean.weight")
    public int BIOME_DEEP_COLD_OCEAN_WEIGHT = 7;
    @YamlKey("biome.deepblackocean.weight")
    public int BIOME_DEEP_BLACK_OCEAN_WEIGHT = 0;
    @YamlKey("biome.deepfrozenocean.weight")
    public int BIOME_DEEP_FROZEN_OCEAN_WEIGHT = 7;
    @YamlKey("biome.deepwarmocean.weight")
    public int BIOME_DEEP_WARM_OCEAN_WEIGHT = 7;
    @YamlKey("biome.deephumidocean.weight")
    public int BIOME_DEEP_HUMID_OCEAN_WEIGHT = 7;
    @YamlKey("biome.deepdryocean.weight")
    public int BIOME_DEEP_DRY_OCEAN_WEIGHT = 7;
    @YamlKey("biome.deeplukewarmocean.weight")
    public int BIOME_DEEP_LUKEWARM_OCEAN_WEIGHT = 7;
    @YamlKey("biome.mushroomisland.weight")
    public int BIOME_MUSHROOM_ISLAND_WEIGHT = 1;
    @YamlKey("biome.blueshroomisland.chance")
    @YamlComment("Chance (0.0 to 1.0) for a mushroom island to be a Blueshroom Island instead: blue grass and giant glowing warped mushrooms. Rolled once per biome region (once per section with biome.region-size 1), so it never moves any other biome. 0 turns them off.")
    public double BIOME_BLUESHROOM_ISLAND_CHANCE = 0.2d;
    @YamlKey("biome.blueshroomarchedcliffs.chance")
    @YamlComment("Chance (0.0 to 1.0) for an Arched Cliffs region to be Blueshroom Arched Cliffs instead: blue grass arches with glowing warped mushrooms and shroomlight under the overhangs. Rare on purpose. 0 turns them off.")
    public double BIOME_BLUESHROOM_ARCHED_CLIFFS_CHANCE = 0.06d;
    @YamlKey("biome.dripstonearchedcliffs.chance")
    @YamlComment("Chance (0.0 to 1.0) for an Arched Cliffs region to be Dripstone Arched Cliffs instead: dripstone and calcite arches with pointed dripstone hanging underneath. Rare on purpose. 0 turns them off.")
    public double BIOME_DRIPSTONE_ARCHED_CLIFFS_CHANCE = 0.06d;
    @YamlKey("biome.frozenarchedcliffs.chance")
    @YamlComment("Chance (0.0 to 1.0) for a Snowy Arched Cliffs region to be Frozen Arched Cliffs instead: packed and blue ice arches over frozen water. Rare on purpose. 0 turns them off.")
    public double BIOME_FROZEN_ARCHED_CLIFFS_CHANCE = 0.15d;
    @YamlKey("biome.frozenscarletarchedcliffs.chance")
    @YamlComment("Chance (0.0 to 1.0) for a Scarlet Arched Cliffs region to be Frozen Scarlet Arched Cliffs instead: snowy islands with big icy blue trees on spruce trunks, over a frozen ocean with ice spikes. Rare on purpose. 0 turns them off.")
    public double BIOME_FROZEN_SCARLET_ARCHED_CLIFFS_CHANCE = 0.15d;
    @YamlKey("biome.snowycherrygrove.chance")
    @YamlComment("Chance (0.0 to 1.0) for a Cherry Grove region to be a Snowy Cherry Grove instead: snow-covered cherry trees and pink petals in the snow. Rare on purpose. 0 turns them off.")
    public double BIOME_SNOWY_CHERRY_GROVE_CHANCE = 0.08d;
    @YamlKey("biome.glowreef.chance")
    @YamlComment("Chance (0.0 to 1.0) for a Coral Reef Ocean region to be a Glow Reef instead: coral lit by sea lanterns, glow lichen and sea pickles. Rare on purpose. 0 turns them off.")
    public double BIOME_GLOW_REEF_CHANCE = 0.1d;
    @YamlKey("biome.plains.weight")
    public int BIOME_PLAINS_WEIGHT = 7;
    @YamlKey("biome.plains.tree_interval")
    @YamlComment("Average distance between each tree in a plains biome")
    public int BIOME_PLAINS_TREE_INTERVAL = 16;
    @YamlKey("biome.meadow.weight")
    public int BIOME_MEADOW_WEIGHT = 3;
    @YamlKey("biome.elevatedplains.weight")
    public int BIOME_ELEVATED_PLAINS_WEIGHT = 8;
    @YamlKey("biome.petrifiedcliffs.weight")
    public int BIOME_PETRIFIEDCLIFFS_WEIGHT = 6;
    @YamlKey("biome.archedcliffs.weight")
    public int BIOME_ARCHED_CLIFFS_WEIGHT = 4;
    @YamlKey("biome.cherryarchedcliffs.weight")
    @YamlComment("Weight of Cherry Arched Cliffs; Cherry and Flower Forest Arched Cliffs together default to one custom variant per two normal variants, split evenly.")
    public int BIOME_CHERRY_ARCHED_CLIFFS_WEIGHT = 1;
    @YamlKey("biome.flowerarchedcliffs.weight")
    @YamlComment("Weight of Flower Forest Arched Cliffs; Cherry and Flower Forest Arched Cliffs together default to one custom variant per two normal variants, split evenly.")
    public int BIOME_FLOWER_ARCHED_CLIFFS_WEIGHT = 1;
    @YamlKey("biome.redrockarchedcliffs.weight")
    @YamlComment("Weight of Red Rock Arched Cliffs, red sandstone and terracotta arches in hot, dry climates.")
    public int BIOME_RED_ROCK_ARCHED_CLIFFS_WEIGHT = 1;
    @YamlKey("biome.lusharchedcliffs.weight")
    @YamlComment("Weight of Lush Arched Cliffs, mossy azalea-covered arches in humid climates.")
    public int BIOME_LUSH_ARCHED_CLIFFS_WEIGHT = 2;
    @YamlKey("biome.snowyarchedcliffs.weight")
    @YamlComment("Weight of Snowy Arched Cliffs, snow-capped arches with spruce and icicles in snowy climates.")
    public int BIOME_SNOWY_ARCHED_CLIFFS_WEIGHT = 1;
    @YamlKey("biome.scarletarchedcliffs.weight")
    @YamlComment("Weight of Scarlet Arched Cliffs, autumn-red arches in cold climates. Rare by default.")
    public int BIOME_SCARLET_ARCHED_CLIFFS_WEIGHT = 1;
    @YamlKey("biome.gorge.weight")
    public int BIOME_GORGE_WEIGHT = 6;
    @YamlKey("biome.erodedplains.weight")
    public int BIOME_ERODED_PLAINS_WEIGHT = 6;
    @YamlKey("biome.savanna.weight")
    public int BIOME_SAVANNA_WEIGHT = 6;
    @YamlKey("biome.savanna.tallgrass-chance-of-10000")
    @YamlComment("The probability of spawning tall grass per block in a savanna. By default, this is 50% (5000/10000)")
    public int BIOME_SAVANNA_TALLGRASSCHANCE = 5000;
    @YamlKey("biome.muddybog.weight")
    public int BIOME_MUDDYBOG_WEIGHT = 2;
    @YamlKey("biome.forest.weight")
    public int BIOME_FOREST_WEIGHT = 8;
    @YamlKey("biome.flowerforest.weight")
    public int BIOME_FLOWERFOREST_WEIGHT = 8;
    @YamlKey("biome.new-biomes.worlds")
    @YamlComment("World names where the new biomes may generate: the Woke set, the Empty Ocean and the Evil Woke Grove. Other worlds generate as if they didn't exist. Empty means none.")
    public List<String> BIOME_NEW_BIOMES_WORLDS = new ArrayList<>();
    @YamlKey("biome.china-worlds")
    @YamlComment("World names where the Chinese content may generate: the Karst Bamboo Valley, the Chinese region biomes, China regions, Chinese villages, Chinese cities and the Yellow River. Separate from biome.new-biomes.worlds. Other worlds generate as if it didn't exist. Empty means none.")
    public List<String> BIOME_CHINA_WORLDS = new ArrayList<>(List.of("china", "chinatest"));
    @YamlKey("biome.woke.wokegrove.weight")
    @YamlComment("Woke set. Weight of Woke Grove, a rare and very colourful forest of rainbow trees and arches. Set to 0 to turn it off.")
    public int BIOME_WOKE_GROVE_WEIGHT = 1;
    @YamlKey("biome.woke.wokearchedcliffs.weight")
    @YamlComment("Woke set. Weight of Woke Arched Cliffs, rainbow-striped arches with the Woke Grove's trees and flowers. Set to 0 to turn it off.")
    public int BIOME_WOKE_ARCHED_CLIFFS_WEIGHT = 1;
    @YamlKey("biome.woke.wokeskyislands.weight")
    @YamlComment("Woke set. Weight of Woke Sky Islands, the Woke Grove with grassy islands and pink waterfalls floating over it. Set to 0 to turn it off.")
    public int BIOME_WOKE_SKY_ISLANDS_WEIGHT = 1;
    @YamlKey("biome.chinayellowriver.chance")
    @YamlComment("Chinese content, only in the worlds of biome.china-worlds. How many Yellow Rivers there are per 1000x1000 blocks on average: long, wide, winding yellow rivers with mossy banks. 0.0375 is about one every 5000 blocks, above 0.06 there are no more of them. Places without enough land get none. 0 turns it off.")
    public double BIOME_CHINA_YELLOWRIVER_CHANCE = 0.0375d;
    @YamlKey("biome.emptyocean.weight")
    @YamlComment("Weight of the Empty Ocean, a very deep ocean with a bare floor: no plants, rocks, animals or structures. Set to 0 to turn it off.")
    public int BIOME_EMPTYOCEAN_WEIGHT = 6;
    @YamlKey("biome.china-region.size")
    @YamlComment("In the worlds of biome.china-worlds, the Chinese biomes gather in China regions, where the flat land is made of them. This is the average width of a region, in biome sections (24 sections of 128 blocks is about 3km). Set to 0 to mix them in with the other biomes instead.")
    public float BIOME_CHINA_REGION_SIZE = 24f;
    @YamlKey("biome.china-region.frequency")
    @YamlComment("Share of the world taken up by China regions, from 0 to 1.")
    public double BIOME_CHINA_REGION_FREQUENCY = 0.2d;
    @YamlKey("biome.china-region.stray-chance")
    @YamlComment("Chance from 0 to 1 that a biome area outside the China regions may still pick a Chinese biome, alongside the usual ones.")
    public double BIOME_CHINA_REGION_STRAY_CHANCE = 0.03d;
    @YamlKey("biome.china-heaven.worlds")
    @YamlComment("World names that generate as the celestial realm (China Heaven massifs separated by Empty Ocean). Only China Heaven and Empty Ocean generate in these worlds, and China Heaven does not generate in any other world. Empty means none.")
    public List<String> BIOME_CHINA_HEAVEN_WORLDS = new ArrayList<>(List.of("chinaheaven"));
    @YamlKey("biome.chinaheaven.enabled")
    @YamlComment("The celestial realm: halls and pagodas on sheer peaks above a sea of cloud, joined by bridges. Only in the worlds of biome.china-heaven.worlds.")
    public boolean BIOME_CHINAHEAVEN_ENABLED = true;
    @YamlKey("biome.chinaheaven.chance")
    @YamlComment("Share of the china-heaven worlds covered by celestial massifs, from 0 to 1; the rest is Empty Ocean.")
    public double BIOME_CHINAHEAVEN_CHANCE = 0.4d;
    @YamlKey("biome.chinaheaven.size")
    @YamlComment("Average width of one patch of the realm, in biome sections (128 blocks by default).")
    public float BIOME_CHINAHEAVEN_SIZE = 5f;
    @YamlKey("biome.karstbamboovalley.weight")
    @YamlComment("Weight of the Karst Bamboo Valley, a classical Chinese landscape of stone peaks with winding paths between them, bamboo, blossom trees and moon bridges. Set to 0 to turn it off.")
    public int BIOME_KARST_BAMBOO_VALLEY_WEIGHT = 4;
    @YamlKey("biome.evil-woke-grove.weight")
    @YamlComment("Weight of Evil Woke Grove, a dark corrupted forest of weathered rainbow trees and cracked arches. Set to 0 to turn it off.")
    public int BIOME_EVIL_WOKE_GROVE_WEIGHT = 1;
    @YamlKey("biome.chinaplains.weight")
    @YamlComment("Weight of the China Plains: flat farmland with wheat, water channels and rows of poplars. Set to 0 to turn it off.")
    public int BIOME_CHINA_PLAINS_WEIGHT = 4;
    @YamlKey("biome.mongoliangrassland.weight")
    @YamlComment("Weight of the Inner Mongolian Grassland: open rolling steppe with horses and sheep. Set to 0 to turn it off.")
    public int BIOME_MONGOLIAN_GRASSLAND_WEIGHT = 4;
    @YamlKey("biome.loessplateau.weight")
    @YamlComment("Weight of the Loess Plateau: yellow earth terraces cut by steep gullies. Set to 0 to turn it off.")
    public int BIOME_LOESS_PLATEAU_WEIGHT = 4;
    @YamlKey("biome.tibetanplateau.weight")
    @YamlComment("Weight of the Tibetan Plateau: high cold grassland with snowy ridges. Set to 0 to turn it off.")
    public int BIOME_TIBETAN_PLATEAU_WEIGHT = 4;
    @YamlKey("biome.sichuanbamboomountains.weight")
    @YamlComment("Weight of the Sichuan Bamboo Mountains: steep misty slopes of bamboo and fir, with pandas. Set to 0 to turn it off.")
    public int BIOME_SICHUAN_BAMBOO_MOUNTAINS_WEIGHT = 4;
    @YamlKey("biome.zhangyedanxia.weight")
    @YamlComment("Weight of the Zhangye Danxia: striped rainbow mountains. Set to 0 to turn it off.")
    public int BIOME_ZHANGYE_DANXIA_WEIGHT = 4;
    @YamlKey("biome.gobidesert.weight")
    @YamlComment("Weight of the Gobi Desert: gravel plains and wind-carved outcrops, with camels. Set to 0 to turn it off.")
    public int BIOME_GOBI_DESERT_WEIGHT = 4;
    @YamlKey("biome.chinacity.cell-size")
    @YamlComment("In the worlds above, in China regions. The world is divided into squares this many blocks wide, each holding at most one Chinese city. Set to 0 to turn cities off. (Replaces spacing, which is no longer read.)")
    public int BIOME_CHINACITY_CELLSIZE = 5000;
    @YamlKey("biome.chinacity.frequency")
    @YamlComment("Chance from 0 to 1 that such a square tries to hold a city. It also needs mostly dry, open land, most of it in a China region.")
    public double BIOME_CHINACITY_FREQUENCY = 0.6d;
    @YamlKey("biome.chinacity.depth.rich")
    @YamlComment("City size: how many blocks deep each district's ring is. Rich is 100 to 220, middle 120 to 300, slum 150 to 420 and the outskirts 40 to 150. By default a slum city is about 800 blocks across, a middle one 1450, a rich one 1800 and a palace city 2250. Bigger cities take longer to lay out. (These replace district-depth, which is no longer read.)")
    public int BIOME_CHINACITY_DEPTH_RICH = 140;
    @YamlKey("biome.chinacity.depth.middle")
    public int BIOME_CHINACITY_DEPTH_MIDDLE = 210;
    @YamlKey("biome.chinacity.depth.slum")
    public int BIOME_CHINACITY_DEPTH_SLUM = 320;
    @YamlKey("biome.chinacity.depth.outskirts")
    public int BIOME_CHINACITY_DEPTH_OUTSKIRTS = 80;
    @YamlKey("biome.chinacity.weight.slum")
    @YamlComment("How often each kind of city turns up, against the others. A slum city is the slum alone; middle, rich and palace cities have that district at the centre with every poorer one ringed around it, and all have sparse outskirts beyond the slum. A palace city has the moated inner palace inside the government's outer palace. 0 turns a kind off.")
    public int BIOME_CHINACITY_WEIGHT_SLUM = 40;
    @YamlKey("biome.chinacity.weight.middle")
    public int BIOME_CHINACITY_WEIGHT_MIDDLE = 30;
    @YamlKey("biome.chinacity.weight.rich")
    public int BIOME_CHINACITY_WEIGHT_RICH = 20;
    @YamlKey("biome.chinacity.weight.palace")
    public int BIOME_CHINACITY_WEIGHT_PALACE = 10;
    @YamlKey("biome.chinacity.max-villagers")
    @YamlComment("Most villagers any one city is built with, however big it is. The palaces are staffed first.")
    public int BIOME_CHINACITY_MAXVILLAGERS = 200;
    @YamlKey("biome.chinacity.villager-percent")
    @YamlComment("Share of max-villagers to spawn, from 0 to 100. Lower it if cities lag the server.")
    public int BIOME_CHINACITY_VILLAGER_PERCENT = 100;
    @YamlKey("biome.chinacity.cave.enabled")
    @YamlComment("Whether Chinese cities may have an underground cave city in a vaulted cavern beneath them.")
    public boolean BIOME_CHINACITY_CAVE_ENABLED = true;
    @YamlKey("biome.chinacity.cave.chance")
    @YamlComment("Chance from 0 to 1 that a Chinese city has an underground cave city beneath it.")
    public double BIOME_CHINACITY_CAVE_CHANCE = 0.75d;
    @YamlKey("biome.chinacity.cave.radius-scale")
    @YamlComment("Scale of the underground cave city relative to the surface city (0.40 to 0.70).")
    public double BIOME_CHINACITY_CAVE_RADIUS_SCALE = 0.55d;
    @YamlKey("biome.chinacity.cave.villager-percent")
    @YamlComment("Share of max-villagers to spawn in an underground cave city, from 0 to 100.")
    public int BIOME_CHINACITY_CAVE_VILLAGER_PERCENT = 50;
    @YamlKey("biome.japan-worlds")
    @YamlComment("World names where the Japanese castle towns may generate. A world also listed in biome.china-worlds gets both, with the towns keeping clear of the Chinese cities. Only Japanese structures and natural features generate in these worlds. Rivers cross the towns if the world is also in biome.new-biomes.worlds. Empty means none.")
    public List<String> BIOME_JAPAN_WORLDS = new ArrayList<>(List.of("china", "chinatest"));
    @YamlKey("backrooms.worlds")
    @YamlComment("World names that generate as the Backrooms instead: fourteen endless levels, ten on top of each other and four more a million blocks east, each its own biome, joined by doors. Only for new worlds with the normal environment. Make and enter it with /terra backrooms. Other worlds aren't affected. Empty means none.")
    public List<String> BACKROOMS_WORLDS = new ArrayList<>(List.of("backrooms"));
    @YamlKey("backrooms.exit-door-rarity")
    @YamlComment("How rare the green doors out of the Backrooms are: of every this many places that could have one, one does. 1 makes every fifth door an exit. 0 means no exits at all, and green doors from before then lead to another level instead. Only affects chunks generated afterwards.")
    public int BACKROOMS_EXIT_DOOR_RARITY = 0;
    @YamlKey("backrooms.door-spacing")
    @YamlComment("There is one door to another level in every square this many blocks wide, rounded down to a multiple of 48. Only affects chunks generated afterwards, and older doors keep working.")
    public int BACKROOMS_DOOR_SPACING = 240;
    @YamlKey("backrooms.food-room-spacing")
    @YamlComment("Each level of the Backrooms has one large canteen or dining room with several chests of food in every square this many blocks wide, rounded down to a multiple of 96. 0 turns them off. Only affects chunks generated afterwards.")
    public int BACKROOMS_FOOD_ROOM_SPACING = 384;
    @YamlKey("backrooms.landmark-spacing")
    @YamlComment("Each level of the Backrooms has one enormous building or hall in every square this many blocks wide, rounded down to a multiple of 96 and at least 192. 0 turns them off. Only affects chunks generated afterwards.")
    public int BACKROOMS_LANDMARK_SPACING = 768;
    @YamlKey("backrooms.suffocation-entry")
    @YamlComment("Whether a player suffocating inside a block in any other world drops into the Backrooms instead of taking the damage. Needs a loaded Backrooms world. Players in creative or spectator mode don't suffocate.")
    public boolean BACKROOMS_SUFFOCATION_ENTRY = true;
    @YamlKey("backrooms.suffocation-level")
    @YamlComment("The level, 0 to 13, that players dropping in that way arrive on.")
    public int BACKROOMS_SUFFOCATION_LEVEL = 0;
    @YamlKey("biome.japancity.cell-size")
    @YamlComment("The world is divided into squares this many blocks wide, each holding at most one Japanese castle town. Set to 0 to turn them off.")
    public int BIOME_JAPANCITY_CELLSIZE = 5000;
    @YamlKey("biome.japancity.frequency")
    @YamlComment("Chance from 0 to 1 that such a square tries to hold a town. It also needs mostly dry, open land.")
    public double BIOME_JAPANCITY_FREQUENCY = 0.6d;
    @YamlKey("biome.japancity.depth.samurai")
    @YamlComment("How many blocks deep each ring of a town is. Samurai is 80 to 200, merchant 80 to 240, commoner 100 to 300, slum 60 to 220 and the outskirts 40 to 150.")
    public int BIOME_JAPANCITY_DEPTH_SAMURAI = 130;
    @YamlKey("biome.japancity.depth.merchant")
    public int BIOME_JAPANCITY_DEPTH_MERCHANT = 150;
    @YamlKey("biome.japancity.depth.commoner")
    public int BIOME_JAPANCITY_DEPTH_COMMONER = 200;
    @YamlKey("biome.japancity.depth.slum")
    public int BIOME_JAPANCITY_DEPTH_SLUM = 120;
    @YamlKey("biome.japancity.depth.outskirts")
    public int BIOME_JAPANCITY_DEPTH_OUTSKIRTS = 110;
    @YamlKey("biome.japancity.weight.commoner")
    @YamlComment("How often each kind of town turns up, against the others. Each has the named district at its centre with every poorer one ringed around it, and farmland outside. The castle kind has the shogun's castle. 0 turns a kind off.")
    public int BIOME_JAPANCITY_WEIGHT_COMMONER = 30;
    @YamlKey("biome.japancity.weight.merchant")
    public int BIOME_JAPANCITY_WEIGHT_MERCHANT = 30;
    @YamlKey("biome.japancity.weight.samurai")
    public int BIOME_JAPANCITY_WEIGHT_SAMURAI = 20;
    @YamlKey("biome.japancity.weight.castle")
    public int BIOME_JAPANCITY_WEIGHT_CASTLE = 20;
    @YamlKey("biome.japancity.max-villagers")
    @YamlComment("Most villagers any one town is built with. The castle is staffed first.")
    public int BIOME_JAPANCITY_MAXVILLAGERS = 150;
    @YamlKey("biome.japancity.villager-percent")
    @YamlComment("Share of max-villagers to spawn, from 0 to 100.")
    public int BIOME_JAPANCITY_VILLAGER_PERCENT = 100;
    @YamlKey("biome.desert.weight")
    public int BIOME_DESERT_WEIGHT = 6;
    @YamlKey("biome.jungle.weight")
    public int BIOME_JUNGLE_WEIGHT = 5;
    @YamlKey("biome.sparsejungle.weight")
    public int BIOME_SPARSE_JUNGLE_WEIGHT = 3;
    @YamlKey("biome.jungle.statue-chance-out-of-1000")
    public int BIOME_JUNGLE_STATUE_CHANCE = 4;
    @YamlKey("biome.bambooforest.weight")
    public int BIOME_BAMBOO_FOREST_WEIGHT = 2;
    @YamlKey("biome.badlands.weight")
    public int BIOME_BADLANDS_WEIGHT = 1;
    @YamlKey("biome.badlands.plateaus.height")
    public int BIOME_BADLANDS_PLATEAU_HEIGHT = 15;
    @YamlKey("biome.badlands.plateaus.sand-radius")
    public int BIOME_BADLANDS_PLATEAU_SAND_RADIUS = 7;
    @YamlKey("biome.badlands.plateaus.threshold")
    public double BIOME_BADLANDS_PLATEAU_THRESHOLD = 0.23d;
    @YamlKey("biome.badlands.plateaus.frequency")
    public float BIOME_BADLANDS_PLATEAU_FREQUENCY = 0.01f;
    @YamlKey("biome.badlands.plateaus.commonness")
    @YamlComment("I forgot what this does. It may be related to how tall shorter badlands plateaus are.")
    public double BIOME_BADLANDS_PLATEAU_COMMONNESS = 0.18d;
    @YamlKey("biome.taiga.weight")
    public int BIOME_TAIGA_WEIGHT = 6;
    @YamlKey("biome.dappledforest.weight")
    public int BIOME_DAPPLEDFOREST_WEIGHT = 3;
    @YamlKey("biome.cherrygrove.weight")
    public int BIOME_CHERRYGROVE_WEIGHT = 3;
    @YamlKey("biome.scarletforest.weight")
    public int BIOME_SCARLETFOREST_WEIGHT = 3;
    @YamlKey("biome.snowytaiga.weight")
    public int BIOME_SNOWY_TAIGA_WEIGHT = 6;
    @YamlKey("biome.snowywasteland.weight")
    public int BIOME_SNOWY_WASTELAND_WEIGHT = 4;
    @YamlKey("biome.icespikes.weight")
    public int BIOME_ICE_SPIKES_WEIGHT = 2;
    @YamlKey("biome.paleforest.weight")
    public int BIOME_PALE_FOREST_WEIGHT = 2;
    @YamlKey("biome.paleforest.creaking_tree_prob")
    @YamlComment("Represents the chance (per tree) to spawn a creaking heart in it")
    public double BIOME_PALE_FOREST_CREAKING_CHANCE = 0.085;
    @YamlKey("biome.darkforest.weight")
    public int BIOME_DARK_FOREST_WEIGHT = 5;
    @YamlKey("biome.darkforest.spawn-heads")
    @YamlComment("Darkforests may spawn steve heads in them. You can turn it off here.")
    public boolean BIOME_DARK_FOREST_SPAWN_HEADS = true;
    @YamlKey("biome.swamp.weight")
    public int BIOME_SWAMP_WEIGHT = 5;
    @YamlKey("biome.mangrove.weight")
    public int BIOME_MANGROVE_WEIGHT = 5;
    @YamlKey("biome.oasis.commonness")
    @YamlComment("Increase this if you want wider oasis in deserts.")
    public double BIOME_OASIS_COMMONNESS = 1d;
    @YamlKey("biome.oasis.frequency")
    @YamlComment("Increase this if you want smaller, but less spaced out oasis in deserts.")
    public float BIOME_OASIS_FREQUENCY = 0.012f;


    // -=[TREES]=-
    @YamlKey("trees.big-jungle-trees.enabled")
    @YamlComment("These tree options control whether the plugin spawns its large trees.")
    public boolean TREES_JUNGLE_BIG_ENABLED = true;
    @YamlKey("trees.big-taiga-trees.enabled")
    public boolean TREES_TAIGA_BIG_ENABLED = true;
    @YamlKey("trees.big-forest-trees.enabled")
    public boolean TREES_FOREST_BIG_ENABLED = true;
    @YamlKey("trees.big-dappledforest-trees.enabled")
    public boolean TREES_DAPPLEDFOREST_BIG_ENABLED = true;
    @YamlKey("trees.big-savanna-trees.enabled")
    public boolean TREES_SAVANNA_BIG_ENABLED = true;
    @YamlKey("trees.big-birch-trees.enabled")
    public boolean TREES_BIRCH_BIG_ENABLED = true;
    @YamlKey("trees.big-scarlet-trees.enabled")
    public boolean TREES_SCARLET_BIG_ENABLED = true;
    @YamlKey("trees.big-snowy-taiga-trees.enabled")
    public boolean TREES_SNOWY_TAIGA_BIG_ENABLED = true;
    @YamlKey("trees.big-dark-forest-trees.enabled")
    public boolean TREES_DARK_FOREST_BIG_ENABLED = true;
    @YamlKey("trees.big-pale-forest-trees.enabled")
    public boolean TREES_PALE_FOREST_BIG_ENABLED = true;

    // -=[MISC]=-
    // MISC_SMOOTH_DESIGN("misc.smooth-design",false),
    @YamlKey("misc.custom-small-trees-from-saplings.enabled")
    @YamlComment("These options control which trees players can grow from saplings. By default, all vanilla trees are replaced with TerraformGenerator trees")
    public boolean MISC_SAPLING_CUSTOM_TREES_ENABLED = true;
    @YamlKey("misc.custom-small-trees-from-saplings.big-jungle-tree")
    public boolean MISC_SAPLING_CUSTOM_TREES_BIGTREES_JUNGLE = true;
    @YamlKey("misc.custom-small-trees-from-saplings.big-spruce-tree")
    public boolean MISC_SAPLING_CUSTOM_TREES_BIGTREES_SPRUCE = true;
    @YamlKey("misc.trees.only-use-logs-no-wood")
    @YamlComment("TerraformGenerator classically generates trees with the Wood block and not the Log block. This option overrides this behaviour to use logs instead.")
    public boolean MISC_TREES_FORCE_LOGS = true;
    @YamlKey("misc.trees.ground-gradient-limit")
    @YamlComment("The gradient refers to the steepness of the ground before tree generation is stopped. Higher gradient allows trees to generate in steeper slopes.")
    public double MISC_TREES_GRADIENT_LIMIT = 1.3d;
    @YamlKey("misc.use-slabs-to-smooth-terrain")
    @YamlComment("An option used by Eroded Plains and Gorge to add slabs along their ridges.")
    public boolean MISC_USE_SLABS_TO_SMOOTH = true;
    @YamlKey("misc.disable-vanilla-locate-command")
    @YamlComment("Disables the vanilla /locate command on TerraformGenerator worlds since it does not work on them. Use /terra locate or /terra locatebiome instead.")
    public boolean MISC_DISABLE_VANILLA_LOCATE_COMMAND = true;

    // -=[DEVSTUFF]=-
    @YamlKey("dev-stuff.suppress-watchdog")
    @YamlComment("TerraformGenerator artificially ticks the watchdog thread when performing world generation because it may lag the server while doing so. This removes unhelpful watchdog console spam warning of lag, because the lag source is obvious. If this behaviour is undesirable, you can shut it off here.")
    public boolean DEVSTUFF_SUPPRESS_WATCHDOG = true;
    @YamlKey("dev-stuff.chunk-cache-size")
    @YamlComment("Generally no reason to tune this. Please refer to usage in code if you want to change it.")
    public int DEVSTUFF_CHUNKCACHE_SIZE = 6000;
    @YamlKey("dev-stuff.biomecache-size")
    @YamlComment("Generally no reason to tune this. Please refer to usage in code if you want to change it.")
    public int DEVSTUFF_CHUNKBIOMES_SIZE = 3000;
    // DEVSTUFF_EXPERIMENTAL_STRUCTURE_PLACEMENT("dev-stuff.experimental-structure-placement", false),
    @YamlKey("dev-stuff.debug-mode")
    @YamlComment("Enables debug console logging.")
    public boolean DEVSTUFF_DEBUG_MODE = false;
    @YamlKey("dev-stuff.force-only-vanilla-mushrooms")
    @YamlComment("Replaces custom large mushrooms with vanilla large mushrooms.")
    public boolean DEVSTUFF_VANILLA_MUSHROOMS = false;
    @YamlKey("dev-stuff.patcher-cache-max-size")
    @YamlComment("TerraformGenerator needs to 'go back' and correct a few blocks now and then. This may result in a noticeable lag spike every now and then while generating. This option increases the duration between each lag spike, but may make each spike worse.")
    public int DEVSTUFF_FLUSH_PATCHER_CACHE_FREQUENCY = 100;
    @YamlKey("dev-stuff.extended-commands")
    @YamlComment("Enables developer commands, including commands which spawn structures. NOT INTENDED FOR END USER USE. Many of the commands are not intuitive. Do not run them on a live server with no backup.")
    public boolean DEVSTUFF_EXTENDED_COMMANDS = false;
    @YamlKey("dev-stuff.suppress-terraform-console-logs")
    @YamlComment("TerraformGenerator normally logs to its log file in its plugin directory. Set this to false to make it log straight to the console instead.")
    public boolean DEVSTUFF_SUPPRESS_CONSOLE_LOGS = true;
    @YamlKey("dev-stuff.attempt-fixing-premature-generations")
    @YamlComment("Legacy option which controls a hacky fix.")
    public boolean DEVSTUFF_ATTEMPT_FIXING_PREMATURE = true;
    @YamlKey("dev-stuff.vanilla-structure-locate-timeoutmillis")
    @YamlComment("Controls how long it takes before TerraformGenerator gives up locating a structure, in milliseconds. This is relevant for lag spikes that may happen if you open a chest with a map in it, especially if TerraformGenerator fails to find specific structures.")
    public int DEVSTUFF_VANILLA_LOCATE_TIMEOUTMILLIS = 5000;
    @YamlKey("dev-stuff.vanilla-disable-locate")
    @YamlComment("Completely disables vanilla locating, so cartographers and treasure chests stop giving maps. This may be desirable if the lag from this feature is too heavy. It can especially happen under certain custom configurations.")
    public boolean DEVSTUFF_VANILLA_LOCATE_DISABLE = false;

    @YamlComment("DOES NOT CHANGE WORLD HEIGHT. This is a dev option for overriding height limits to work with height-changing datapacks.")
    @YamlKey("dev-stuff.override-min-height")
    public int DEVSTUFF_OVERRIDE_MINHEIGHT = -64;
    @YamlComment("DOES NOT CHANGE WORLD HEIGHT. This is a dev option for overriding height limits to work with height-changing datapacks.")
    @YamlKey("dev-stuff.override-max-height")
    public int DEVSTUFF_OVERRIDE_MAXHEIGHT = 320;

    // -=[CAVES]=-
    @YamlComment("Bounded from 0.0 to 1.0. At 1.0, caves are completely blocked at a 200 block radius around each structure. Otherwise, caves gradually shrink towards large structures (even if they're on land). Does not apply to Strongholds.")
    @YamlKey("caves.structure-suppression-threshold")
    public float CAVES_STRUCTURE_SUPPRESSION_THRESHOLD = 0.5f;

    @YamlComment("Controls the size of cave caverns underground. Make it even lower (more negative) to shrink caves and vice versa.")
    @YamlKey("caves.noisecabves.cheesecave-threshold")
    public float CAVES_NOISECAVES_CHEESECAVE_THRESHOLD = -0.3f;
    @YamlComment("Controls the size of noise ravines. Make it even lower (more negative) to shrink noise ravines and vice versa.")
    @YamlKey("caves.noisecabves.noiseravine-threshold")
    public float CAVES_NOISECAVES_NOISERAVINE_THRESHOLD = -1.3f;

    // CAVES_ALLOW_FLOODED_RAVINES("caves.allow-flooded-ravines",true),

    @YamlComment("Frequency of the thin winding tunnels that link cave pockets together. Lower values = longer, more spaced-out tunnels.")
    @YamlKey("caves.spaghetti.frequency")
    public float CAVES_SPAGHETTI_FREQUENCY = 0.01f;
    @YamlComment("Thickness of the tunnels. Roughly bounded 0.0 to 0.15 - higher values carve wider tunnels.")
    @YamlKey("caves.spaghetti.thickness")
    public float CAVES_SPAGHETTI_THICKNESS = 0.045f;

    // -=[STRUCTURES]=-
    @YamlComment("This controls the distance between each large structure. By default, each biome section is 128 blocks wide")
    @YamlKey("structures.technical.megachunk.numbiomesections")
    public int STRUCTURES_MEGACHUNK_NUMBIOMESECTIONS = 4;
    @YamlKey("structures.technical.megachunk.max-structures-per-megachunk")
    @YamlComment("Most large structures that can spawn in one megachunk, from 0 to 4.")
    public int STRUCTURES_MEGACHUNK_MAXSTRUCTURES = 3;
    @YamlKey("structures.mansion.enabled")
    public boolean STRUCTURES_MANSION_ENABLED = true;
    @YamlKey("structures.mansion.size")
    @YamlComment("Controls how large a woodland mansion is.")
    public int STRUCTURES_MANSION_SIZE = 80;
    @YamlKey("structures.mansion.min-distance-blocks")
    @YamlComment("In vanilla, woodland mansions must spawn a certain distance away from spawn. This config option controls that behaviour.")
    public int STRUCTURES_MANSION_MINDISTANCE = 5000;
    @YamlKey("structures.mansion.pillager-spawn-aggression")
    @YamlComment("The number of times to try spawning additional vindicators. Raise this number if you want more vindicators.")
    public int STRUCTURES_MANSION_SPAWNAGGRESSION = 1;
    @YamlKey("structures.mansion.spawnratio")
    public double STRUCTURES_MANSION_SPAWNRATIO = 0.3d;
    @YamlKey("structures.mansion.chunk-exclusion-zone")
    @YamlComment("Refers to the area around a mansion which cannot spawn big objects like trees.")
    public int STRUCTURES_MANSION_CHUNK_EXCLUSION_ZONE = 4;
    @YamlKey("structures.stronghold.enabled")
    public boolean STRUCTURES_STRONGHOLD_ENABLED = true;
    @YamlKey("structures.stronghold.failsafe-y")
    @YamlComment("If a stronghold was above ground, force it to this Y instead.")
    public int STRUCTURES_STRONGHOLD_FAILSAFE_Y = -16;
    @YamlKey("structures.stronghold.min-y")
    @YamlComment("Smallest Y a stronghold may spawn at.")
    public int STRUCTURES_STRONGHOLD_MIN_Y = 0;
    @YamlKey("structures.stronghold.max-y")
    @YamlComment("Largest Y a stronghold may spawn at.")
    public int STRUCTURES_STRONGHOLD_MAX_Y = 25;
    @YamlKey("structures.monument.enabled")
    public boolean STRUCTURES_MONUMENT_ENABLED = true;
    @YamlKey("structures.monument.spawn-ratio")
    public double STRUCTURES_MONUMENT_SPAWNRATIO = 0.3d;
    @YamlKey("structures.pyramid.enabled")
    public boolean STRUCTURES_PYRAMID_ENABLED = true;
    @YamlKey("structures.pyramid.spawn-ratio")
    public double STRUCTURES_PYRAMID_SPAWNRATIO = 0.3d;
    @YamlKey("structures.pyramid.spawn-elder-guardian")
    @YamlComment("TerraformGenerator pyramids spawn an elder guardian to prevent block breaking. You can disable that here if it is too strange.")
    public boolean STRUCTURES_PYRAMID_SPAWN_ELDER_GUARDIAN = true;
    @YamlKey("structures.pyramid.suspicious-sand-per-antechamber")
    @YamlComment("Controls the number of suspicious sand to spawn in each treasure room in the pyramid.")
    public int STRUCTURES_PYRAMID_SUSPICIOUS_SAND_COUNT_PER_ANTECHAMBER = 4;
    @YamlKey("structures.villagehouse.spawnratio")
    @YamlComment("This spawnratio controls all village houses (mountain, farmhouse, animal farm).")
    public double STRUCTURES_VILLAGEHOUSE_SPAWNRATIO = 0.8d;
    @YamlKey("structures.mountainhouse.enabled")
    public boolean STRUCTURES_MOUNTAINHOUSE_ENABLED = true;
    @YamlKey("structures.farmhouse.enabled")
    public boolean STRUCTURES_FARMHOUSE_ENABLED = true;
    @YamlKey("structures.animalfarm.enabled")
    public boolean STRUCTURES_ANIMALFARM_ENABLED = true;
    @YamlKey("structures.trailruins.spawnratio")
    public double STRUCTURES_TRAILRUINS_SPAWNRATIO = 0.925d;
    @YamlKey("structures.trailruins.enabled")
    public boolean STRUCTURES_TRAILRUINS_ENABLED = true;
    @YamlKey("structures.trialchamber.spawnratio")
    public double STRUCTURES_TRIALCHAMBER_SPAWNRATIO = 0.3d;
    @YamlKey("structures.trialchamber.enabled")
    public boolean STRUCTURES_TRIALCHAMBER_ENABLED = true;
    @YamlKey("structures.warmoceanruins.spawnratio")
    public double STRUCTURES_WARMOCEANRUINS_SPAWNRATIO = 1d;
    @YamlKey("structures.warmoceanruins.enabled")
    public boolean STRUCTURES_WARMOCEANRUINS_ENABLED = true;
    @YamlKey("structures.village.spawnratio")
    public double STRUCTURES_VILLAGE_SPAWNRATIO = 0.9d;
    @YamlKey("structures.plainsvillage.enabled")
    public boolean STRUCTURES_PLAINSVILLAGE_ENABLED = true;
    @YamlKey("structures.plainsvillage.height-tolerance")
    @YamlComment("Controls Bearding plains village structures. Bearding refers to forcefully flattening ground beneath objects.")
    public int STRUCTURES_PLAINSVILLAGE_HEIGHT_TOLERANCE = 10;
    @YamlKey("structures.chinesevillage.enabled")
    public boolean STRUCTURES_CHINESEVILLAGE_ENABLED = true;
    @YamlKey("structures.village.chunk-exclusion-zone")
    @YamlComment("Refers to the area around a plains village which cannot spawn big objects like trees.")
    public int STRUCTURES_VILLAGE_CHUNK_EXCLUSION_ZONE = 4;
    @YamlKey("structures.village.size")
    public int STRUCTURES_VILLAGE_SIZE = 300;
    @YamlKey("structures.village.density")
    public double STRUCTURES_VILLAGE_DENSITY = 0.82d;
    @YamlComment("Log every village building as it is placed. Very noisy with large villages, so only turn it on for debugging.")
    @YamlKey("structures.village.log-rooms")
    public boolean STRUCTURES_VILLAGE_LOG_ROOMS = false;
    @YamlKey("structures.swamphut.enabled")
    public boolean STRUCTURES_SWAMPHUT_ENABLED = true;
    @YamlKey("structures.swamphut.spawnratio")
    public double STRUCTURES_SWAMPHUT_SPAWNRATIO = 0.4d;
    @YamlKey("structures.swamphut.count-per-megachunk")
    @YamlComment("Small structures may spawn multiple times per megachunk unlike larger ones.")
    public int STRUCTURES_SWAMPHUT_COUNT_PER_MEGACHUNK = 1;
    @YamlKey("structures.desertwell.enabled")
    public boolean STRUCTURES_DESERTWELL_ENABLED = true;
    @YamlKey("structures.desertwell.spawnratio")
    public double STRUCTURES_DESERTWELL_SPAWNRATIO = 0.3d;
    @YamlKey("structures.desertwell.count-per-megachunk")
    public int STRUCTURES_DESERTWELL_COUNT_PER_MEGACHUNK = 2;
    @YamlKey("structures.small-dungeon.spawnratio")
    @YamlComment("This controls the number of underground and drowned dungeons.")
    public double STRUCTURES_DUNGEONS_SPAWNRATIO = 0.4d;
    @YamlKey("structures.small-dungeon.count-per-megachunk")
    public int STRUCTURES_DUNGEONS_COUNT_PER_MEGACHUNK = 3;
    @YamlKey("structures.underground-dungeon.enabled")
    public boolean STRUCTURES_UNDERGROUNDDUNGEON_ENABLED = true;
    @YamlKey("structures.drowned-dungeon.enabled")
    public boolean STRUCTURES_DROWNEDDUNGEON_ENABLED = true;
    @YamlKey("structures.drowned-dungeon.min-chunk-y")
    @YamlComment("Drowned dungeons at the bottom of oceans want a minimum depth. This setting controls that behaviour.")
    public int STRUCTURES_DROWNEDDUNGEON_MIN_DEPTH = 52;
    @YamlKey("structures.drowned-dungeon.chance-out-of-1000")
    public int STRUCTURES_DROWNEDDUNGEON_CHANCE = 200;
    @YamlKey("structures.shipwreck.spawnratio")
    public double STRUCTURES_SHIPWRECK_SPAWNRATIO = 0.6d;
    @YamlKey("structures.shipwreck.enabled")
    public boolean STRUCTURES_SHIPWRECK_ENABLED = true;
    @YamlKey("structures.shipwreck.count-per-megachunk")
    public int STRUCTURES_SHIPWRECK_COUNT_PER_MEGACHUNK = 2;
    @YamlKey("structures.ruinedportal.spawnratio")
    public double STRUCTURES_RUINEDPORTAL_SPAWNRATIO = 0.4d;
    @YamlKey("structures.ruinedportal.enabled")
    public boolean STRUCTURES_RUINEDPORTAL_ENABLED = true;
    @YamlKey("structures.ruinedportal.count-per-megachunk")
    public int STRUCTURES_RUINEDPORTAL_COUNT_PER_MEGACHUNK = 1;
    @YamlKey("structures.abandonedcamp.enabled")
    public boolean STRUCTURES_ABANDONEDCAMP_ENABLED = true;
    @YamlKey("structures.abandonedcamp.spawnratio")
    public double STRUCTURES_ABANDONEDCAMP_SPAWNRATIO = 0.7d;
    @YamlKey("structures.abandonedcamp.count-per-megachunk")
    public int STRUCTURES_ABANDONEDCAMP_COUNT_PER_MEGACHUNK = 2;
    @YamlKey("structures.igloo.spawnratio")
    public double STRUCTURES_IGLOO_SPAWNRATIO = 0.8d;
    @YamlKey("structures.igloo.enabled")
    public boolean STRUCTURES_IGLOO_ENABLED = true;
    @YamlKey("structures.igloo.count-per-megachunk")
    public int STRUCTURES_IGLOO_COUNT_PER_MEGACHUNK = 1;
    @YamlKey("structures.buriedtreasure.spawnratio")
    public double STRUCTURES_BURIEDTREASURE_SPAWNRATIO = 0.3d;
    @YamlKey("structures.buriedtreasure.enabled")
    public boolean STRUCTURES_BURIEDTREASURE_ENABLED = true;
    @YamlKey("structures.buriedtreasure.count-per-megachunk")
    public int STRUCTURES_BURIEDTREASURE_COUNT_PER_MEGACHUNK = 2;
    @YamlKey("structures.mineshaft.enabled")
    public boolean STRUCTURES_MINESHAFT_ENABLED = true;
    @YamlKey("structures.mineshaft.spawnratio")
    public double STRUCTURES_MINESHAFT_SPAWNRATIO = 0.8d;
    @YamlKey("structures.mineshaft.min-y")
    @YamlComment("Minimum Y at which a mineshaft may spawn.")
    public int STRUCTURES_MINESHAFT_MIN_Y = -10;
    @YamlKey("structures.mineshaft.max-y")
    @YamlComment("Maximum Y at which a mineshaft may spawn.")
    public int STRUCTURES_MINESHAFT_MAX_Y = 30;
    @YamlKey("structures.catacombs.enabled")
    public boolean STRUCTURES_CATACOMBS_ENABLED = true;
    @YamlKey("structures.catacombs.spawnratio")
    public double STRUCTURES_CATACOMBS_SPAWNRATIO = 0.6d;
    @YamlKey("structures.catacombs.sizerollchance")
    @YamlComment("Catacombs can keep extending downwards while there's space. Each level will roll this chance to see if it can keep expanding down.")
    public double STRUCTURES_CATACOMBS_SIZEROLLCHANCE = 0.40d;
    @YamlKey("structures.catacombs.max-levels")
    @YamlComment("Maximum number of levels a catacomb may have.")
    public int STRUCTURES_CATACOMBS_MAX_LEVELS = 5;
    @YamlKey("structures.catacombs.min-y")
    public int STRUCTURES_CATACOMBS_MIN_Y = 0;
    @YamlKey("structures.catacombs.max-y")
    public int STRUCTURES_CATACOMBS_MAX_Y = 30;
    @YamlKey("structures.ancientcity.enabled")
    public boolean STRUCTURES_ANCIENTCITY_ENABLED = true;
    @YamlKey("structures.ancientcity.spawnratio")
    public double STRUCTURES_ANCIENTCITY_SPAWNRATIO = 0.5d;
    @YamlKey("structures.ancientcity.min-y")
    public int STRUCTURES_ANCIENTCITY_MIN_Y = -20;
    @YamlKey("structures.ancientcity.max-y")
    public int STRUCTURES_ANCIENTCITY_MAX_Y = -10;
    @YamlKey("structures.largecave.enabled")
    public boolean STRUCTURES_LARGECAVE_ENABLED = true;
    @YamlKey("structures.largecave.spawnratio")
    public double STRUCTURES_LARGECAVE_SPAWNRATIO = 0.8d;
    @YamlKey("structures.badlands-mine.enabled")
    public boolean STRUCTURES_BADLANDS_MINE_ENABLED = true;
    @YamlKey("structures.badlands-mine.spawnratio")
    public double STRUCTURES_BADLANDS_MINE_SPAWNRATIO = 0.8d;
    @YamlKey("structures.badlands-mine.depth")
    @YamlComment("Badlands mineshafts have openings that lead to a shaft. This option controls how deep that shaft is.")
    public int STRUCTURES_BADLANDS_MINE_DEPTH = 25;
    @YamlKey("structures.outpost.enabled")
    public boolean STRUCTURES_OUTPOST_ENABLED = true;
    @YamlKey("structures.outpost.spawnratio")
    public double STRUCTURES_OUTPOST_SPAWNRATIO = 0.8d;

    // -=[ANIMALS]=-
    // BEES
    @YamlKey("animals.bee.hive-frequency")
    @YamlComment("Controls how common beehives are. Increase for more beehives.")
    public double ANIMALS_BEE_HIVEFREQUENCY = 0.02d;
    // PIG
    @YamlKey("animals.pig.min-herd-size")
    public int ANIMALS_PIG_MINHERDSIZE = 3;
    @YamlKey("animals.pig.max-herd-size")
    public int ANIMALS_PIG_MAXHERDSIZE = 4;
    @YamlKey("animals.pig.chance")
    @YamlComment("Setting chance to 0 is equivalent to disabling TerraformGenerator's handling of this animal.")
    public int ANIMALS_PIG_CHANCE = 2;
    // COW
    @YamlKey("animals.cow.min-herd-size")
    public int ANIMALS_COW_MINHERDSIZE = 4;
    @YamlKey("animals.cow.max-herd-size")
    public int ANIMALS_COW_MAXHERDSIZE = 12;
    @YamlKey("animals.cow.chance")
    public int ANIMALS_COW_CHANCE = 2;
    // MOOSHROOM
    @YamlKey("animals.mooshroom.min-herd-size")
    public int ANIMALS_MOOSHROOM_MINHERDSIZE = 2;
    @YamlKey("animals.mooshroom.max-herd-size")
    public int ANIMALS_MOOSHROOM_MAXHERDSIZE = 6;
    @YamlKey("animals.mooshroom.chance")
    public int ANIMALS_MOOSHROOM_CHANCE = 10;
    // SHEEP
    @YamlKey("animals.sheep.min-herd-size")
    public int ANIMALS_SHEEP_MINHERDSIZE = 2;
    @YamlKey("animals.sheep.max-herd-size")
    public int ANIMALS_SHEEP_MAXHERDSIZE = 8;
    @YamlKey("animals.sheep.chance")
    public int ANIMALS_SHEEP_CHANCE = 2;
    // WOKE SHEEP
    @YamlKey("animals.woke-sheep.max-per-chunk")
    @YamlComment("Brightly coloured sheep in the Woke Grove and Woke Arched Cliffs. Most sheep per chunk, 0 turns them off.")
    public int ANIMALS_WOKE_SHEEP_MAXPERCHUNK = 3;
    @YamlKey("animals.woke-sheep.chance")
    @YamlComment("Percent of chunks in those biomes that get a group of them.")
    public int ANIMALS_WOKE_SHEEP_CHANCE = 35;
    // CHICKEN
    @YamlKey("animals.chicken.min-herd-size")
    public int ANIMALS_CHICKEN_MINHERDSIZE = 1;
    @YamlKey("animals.chicken.max-herd-size")
    public int ANIMALS_CHICKEN_MAXHERDSIZE = 3;
    @YamlKey("animals.chicken.chance")
    public int ANIMALS_CHICKEN_CHANCE = 2;
    // ARMADILLO
    @YamlKey("animals.armadillo.min-herd-size")
    public int ANIMALS_ARMADILLO_MINHERDSIZE = 1;
    @YamlKey("animals.armadillo.max-herd-size")
    public int ANIMALS_ARMADILLO_MAXHERDSIZE = 3;
    @YamlKey("animals.armadillo.chance")
    public int ANIMALS_ARMADILLO_CHANCE = 2;
    // HORSE
    @YamlKey("animals.horse.min-herd-size")
    public int ANIMALS_HORSE_MINHERDSIZE = 2;
    @YamlKey("animals.horse.max-herd-size")
    public int ANIMALS_HORSE_MAXHERDSIZE = 6;
    @YamlKey("animals.horse.chance")
    public int ANIMALS_HORSE_CHANCE = 1;
    // DONKEY
    @YamlKey("animals.donkey.min-herd-size")
    public int ANIMALS_DONKEY_MINHERDSIZE = 2;
    @YamlKey("animals.donkey.max-herd-size")
    public int ANIMALS_DONKEY_MAXHERDSIZE = 6;
    @YamlKey("animals.donkey.chance")
    public int ANIMALS_DONKEY_CHANCE = 1;
    // GOAT
    @YamlKey("animals.goat.min-herd-size")
    public int ANIMALS_GOAT_MINHERDSIZE = 3;
    @YamlKey("animals.goat.max-herd-size")
    public int ANIMALS_GOAT_MAXHERDSIZE = 4;
    @YamlKey("animals.goat.chance")
    public int ANIMALS_GOAT_CHANCE = 1;
    // RABBIT
    @YamlKey("animals.rabbit.min-herd-size")
    public int ANIMALS_RABBIT_MINHERDSIZE = 2;
    @YamlKey("animals.rabbit.max-herd-size")
    public int ANIMALS_RABBIT_MAXHERDSIZE = 3;
    @YamlKey("animals.rabbit.chance")
    public int ANIMALS_RABBIT_CHANCE = 1;
    // POLAR_BEAR
    @YamlKey("animals.polarbear.min-herd-size")
    public int ANIMALS_POLAR_BEAR_MINHERDSIZE = 2;
    @YamlKey("animals.polarbear.max-herd-size")
    public int ANIMALS_POLAR_BEAR_MAXHERDSIZE = 3;
    @YamlKey("animals.polarbear.chance")
    public int ANIMALS_POLAR_BEAR_CHANCE = 1;
    // PANDA
    @YamlKey("animals.panda.min-herd-size")
    public int ANIMALS_PANDA_MINHERDSIZE = 2;
    @YamlKey("animals.panda.max-herd-size")
    public int ANIMALS_PANDA_MAXHERDSIZE = 3;
    @YamlKey("animals.panda.chance")
    public int ANIMALS_PANDA_CHANCE = 1;
    // FOX
    @YamlKey("animals.fox.min-herd-size")
    public int ANIMALS_FOX_MINHERDSIZE = 1;
    @YamlKey("animals.fox.max-herd-size")
    public int ANIMALS_FOX_MAXHERDSIZE = 2;
    @YamlKey("animals.fox.chance")
    public int ANIMALS_FOX_CHANCE = 1;
    // LLAMMA
    @YamlKey("animals.llama.min-herd-size")
    public int ANIMALS_LLAMA_MINHERDSIZE = 4;
    @YamlKey("animals.llama.max-herd-size")
    public int ANIMALS_LLAMA_MAXHERDSIZE = 6;
    @YamlKey("animals.llama.chance")
    public int ANIMALS_LLAMA_CHANCE = 2;
    // PARROT
    @YamlKey("animals.parrot.min-herd-size")
    public int ANIMALS_PARROT_MINHERDSIZE = 1;
    @YamlKey("animals.parrot.max-herd-size")
    public int ANIMALS_PARROT_MAXHERDSIZE = 2;
    @YamlKey("animals.parrot.chance")
    public int ANIMALS_PARROT_CHANCE = 2;
    // OCELOT
    @YamlKey("animals.ocelot.min-herd-size")
    public int ANIMALS_OCELOT_MINHERDSIZE = 1;
    @YamlKey("animals.ocelot.max-herd-size")
    public int ANIMALS_OCELOT_MAXHERDSIZE = 3;
    @YamlKey("animals.ocelot.chance")
    public int ANIMALS_OCELOT_CHANCE = 1;
    // WOLF
    @YamlKey("animals.wolf.min-herd-size")
    public int ANIMALS_WOLF_MINHERDSIZE = 1;
    @YamlKey("animals.wolf.max-herd-size")
    public int ANIMALS_WOLF_MAXHERDSIZE = 4;
    @YamlKey("animals.wolf.chance")
    public int ANIMALS_WOLF_CHANCE = 2;
    // TURTLE
    @YamlKey("animals.turtle.min-herd-size")
    public int ANIMALS_TURTLE_MINHERDSIZE = 2;
    @YamlKey("animals.turtle.max-herd-size")
    public int ANIMALS_TURTLE_MAXHERDSIZE = 5;
    @YamlKey("animals.turtle.chance")
    public int ANIMALS_TURTLE_CHANCE = 1;
    // FROG
    @YamlKey("animals.frog.min-herd-size")
    public int ANIMALS_FROG_MINHERDSIZE = 2;
    @YamlKey("animals.frog.max-herd-size")
    public int ANIMALS_FROG_MAXHERDSIZE = 5;
    @YamlKey("animals.frog.chance")
    public int ANIMALS_FROG_CHANCE = 1;
    // DOLPHIN
    @YamlKey("animals.dolphin.min-herd-size")
    public int ANIMALS_DOLPHIN_MINHERDSIZE = 1;
    @YamlKey("animals.dolphin.max-herd-size")
    public int ANIMALS_DOLPHIN_MAXHERDSIZE = 3;
    @YamlKey("animals.dolphin.chance")
    public int ANIMALS_DOLPHIN_CHANCE = 1;
    // COD
    @YamlKey("animals.cod.min-herd-size")
    public int ANIMALS_COD_MINHERDSIZE = 3;
    @YamlKey("animals.cod.max-herd-size")
    public int ANIMALS_COD_MAXHERDSIZE = 6;
    @YamlKey("animals.cod.chance")
    public int ANIMALS_COD_CHANCE = 2;
    // SQUID
    @YamlKey("animals.squid.min-herd-size")
    public int ANIMALS_SQUID_MINHERDSIZE = 1;
    @YamlKey("animals.squid.max-herd-size")
    public int ANIMALS_SQUID_MAXHERDSIZE = 4;
    @YamlKey("animals.squid.chance")
    public int ANIMALS_SQUID_CHANCE = 2;
    // GLOW SQUID (Glow Reef only)
    @YamlKey("animals.glowsquid.min-herd-size")
    public int ANIMALS_GLOWSQUID_MINHERDSIZE = 2;
    @YamlKey("animals.glowsquid.max-herd-size")
    public int ANIMALS_GLOWSQUID_MAXHERDSIZE = 5;
    @YamlKey("animals.glowsquid.chance")
    public int ANIMALS_GLOWSQUID_CHANCE = 40;
    // SALMON
    @YamlKey("animals.salmon.min-herd-size")
    public int ANIMALS_SALMON_MINHERDSIZE = 4;
    @YamlKey("animals.salmon.max-herd-size")
    public int ANIMALS_SALMON_MAXHERDSIZE = 4;
    @YamlKey("animals.salmon.chance")
    public int ANIMALS_SALMON_CHANCE = 2;
    // PUFFERFISH
    @YamlKey("animals.pufferfish.min-herd-size")
    public int ANIMALS_PUFFERFISH_MINHERDSIZE = 1;
    @YamlKey("animals.pufferfish.max-herd-size")
    public int ANIMALS_PUFFERFISH_MAXHERDSIZE = 3;
    @YamlKey("animals.pufferfish.chance")
    public int ANIMALS_PUFFERFISH_CHANCE = 1;
    // TROPICALFISH
    @YamlKey("animals.tropical-fish.min-herd-size")
    public int ANIMALS_TROPICALFISH_MINHERDSIZE = 4;
    @YamlKey("animals.tropical-fish.max-herd-size")
    public int ANIMALS_TROPICALFISH_MAXHERDSIZE = 8;
    @YamlKey("animals.tropical-fish.chance")
    public int ANIMALS_TROPICALFISH_CHANCE = 2;

    // -=[ORES]=-
    // AMETHYST
    @YamlKey("ore.amethyst.chance-per-chunk")
    public double ORE_AMETHYST_CHANCE = 0.05d;
    @YamlKey("ore.amethyst.geode-size")
    public int ORE_AMETHYST_GEODE_SIZE = 7;
    @YamlKey("ore.amethyst.min-depth")
    public int ORE_AMETHYST_MIN_DEPTH = 70;
    @YamlKey("ore.amethyst.min-depth-below-surface")
    public int ORE_AMETHYST_MIN_DEPTH_BELOW_SURFACE = 15;

    // COAL
    @YamlKey("ore.coal.chance-per-chunk")
    @YamlComment("Chance for each potential vein from max-vein-count to generate.")
    public int ORE_COAL_CHANCE = 50;
    @YamlKey("ore.coal.max-vein-size")
    @YamlComment("Maximum size of each vein.")
    public int ORE_COAL_VEINSIZE = 25;
    @YamlKey("ore.coal.max-veins")
    @YamlComment("Number of times to try to spawn veins in a chunk.")
    public int ORE_COAL_MAXVEINNUMBER = 38;
    @YamlKey("ore.coal.common-spawn-height")
    @YamlComment("Intensify spawning probabilities at this Y.")
    public int ORE_COAL_COMMONSPAWNHEIGHT = 96;
    @YamlKey("ore.coal.max-spawn-height")
    @YamlComment("No veins above this height.")
    public int ORE_COAL_MAXSPAWNHEIGHT = 256;
    @YamlKey("ore.coal.min-spawn-height")
    @YamlComment("No veins below this height.")
    public int ORE_COAL_MINSPAWNHEIGHT = 5;

    // IRON
    @YamlKey("ore.iron.chance-per-chunk")
    public int ORE_IRON_CHANCE = 50;
    @YamlKey("ore.iron.max-vein-size")
    public int ORE_IRON_VEINSIZE = 10;
    @YamlKey("ore.iron.max-veins")
    public int ORE_IRON_MAXVEINNUMBER = 35;
    @YamlKey("ore.iron.common-spawn-height")
    public int ORE_IRON_COMMONSPAWNHEIGHT = 16;
    @YamlKey("ore.iron.max-spawn-height")
    public int ORE_IRON_MAXSPAWNHEIGHT = 256;
    @YamlKey("ore.iron.min-spawn-height")
    public int ORE_IRON_MINSPAWNHEIGHT = -64;

    // GOLD
    @YamlKey("ore.gold.chance-per-chunk")
    public int ORE_GOLD_CHANCE = 40;
    @YamlKey("ore.gold.max-vein-size")
    public int ORE_GOLD_VEINSIZE = 10;
    @YamlKey("ore.gold.max-veins")
    public int ORE_GOLD_MAXVEINNUMBER = 7;
    @YamlKey("ore.gold.common-spawn-height")
    public int ORE_GOLD_COMMONSPAWNHEIGHT = -16;
    @YamlKey("ore.gold.max-spawn-height")
    public int ORE_GOLD_MAXSPAWNHEIGHT = 32;
    @YamlKey("ore.gold.min-spawn-height")
    public int ORE_GOLD_MINSPAWNHEIGHT = -64;

    // GOLD
    @YamlKey("ore.badlandsgold.chance-per-chunk")
    public int ORE_BADLANDSGOLD_CHANCE = 40;
    @YamlKey("ore.badlandsgold.max-vein-size")
    public int ORE_BADLANDSGOLD_VEINSIZE = 10;
    @YamlKey("ore.badlandsgold.max-veins")
    public int ORE_BADLANDSGOLD_MAXVEINNUMBER = 7;
    @YamlKey("ore.badlandsgold.common-spawn-height")
    public int ORE_BADLANDSGOLD_COMMONSPAWNHEIGHT = 32;
    @YamlKey("ore.badlandsgold.max-spawn-height")
    public int ORE_BADLANDSGOLD_MAXSPAWNHEIGHT = 256;
    @YamlKey("ore.badlandsgold.min-spawn-height")
    public int ORE_BADLANDSGOLD_MINSPAWNHEIGHT = -64;

    // DIAMOND
    @YamlKey("ore.diamond.chance-per-chunk")
    public int ORE_DIAMOND_CHANCE = 30;
    @YamlKey("ore.diamond.max-vein-size")
    public int ORE_DIAMOND_VEINSIZE = 7;
    @YamlKey("ore.diamond.max-veins")
    public int ORE_DIAMOND_MAXVEINNUMBER = 9;
    @YamlKey("ore.diamond.common-spawn-height")
    public int ORE_DIAMOND_COMMONSPAWNHEIGHT = -64;
    @YamlKey("ore.diamond.max-spawn-height")
    public int ORE_DIAMOND_MAXSPAWNHEIGHT = 16;
    @YamlKey("ore.diamond.min-spawn-height")
    public int ORE_DIAMOND_MINSPAWNHEIGHT = -64;

    // EMERALD
    @YamlKey("ore.emerald.chance-per-chunk")
    public int ORE_EMERALD_CHANCE = 30;
    @YamlKey("ore.emerald.max-vein-size")
    public int ORE_EMERALD_VEINSIZE = 7;
    @YamlKey("ore.emerald.max-veins")
    public int ORE_EMERALD_MAXVEINNUMBER = 2;
    @YamlKey("ore.emerald.common-spawn-height")
    public int ORE_EMERALD_COMMONSPAWNHEIGHT = 12;
    @YamlKey("ore.emerald.max-spawn-height")
    public int ORE_EMERALD_MAXSPAWNHEIGHT = 256;
    @YamlKey("ore.emerald.min-spawn-height")
    public int ORE_EMERALD_MINSPAWNHEIGHT = -16;

    // LAPIS
    @YamlKey("ore.lapis.chance-per-chunk")
    public int ORE_LAPIS_CHANCE = 30;
    @YamlKey("ore.lapis.max-vein-size")
    public int ORE_LAPIS_VEINSIZE = 6;
    @YamlKey("ore.lapis.max-veins")
    public int ORE_LAPIS_MAXVEINNUMBER = 23;
    @YamlKey("ore.lapis.common-spawn-height")
    public int ORE_LAPIS_COMMONSPAWNHEIGHT = 0;
    @YamlKey("ore.lapis.max-spawn-height")
    public int ORE_LAPIS_MAXSPAWNHEIGHT = 64;
    @YamlKey("ore.lapis.min-spawn-height")
    public int ORE_LAPIS_MINSPAWNHEIGHT = -64;

    // REDSTONE
    @YamlKey("ore.redstone.chance-per-chunk")
    public int ORE_REDSTONE_CHANCE = 40;
    @YamlKey("ore.redstone.max-vein-size")
    public int ORE_REDSTONE_VEINSIZE = 10;
    @YamlKey("ore.redstone.max-veins")
    public int ORE_REDSTONE_MAXVEINNUMBER = 7;
    @YamlKey("ore.redstone.common-spawn-height")
    public int ORE_REDSTONE_COMMONSPAWNHEIGHT = -32;
    @YamlKey("ore.redstone.max-spawn-height")
    public int ORE_REDSTONE_MAXSPAWNHEIGHT = 16;
    @YamlKey("ore.redstone.min-spawn-height")
    public int ORE_REDSTONE_MINSPAWNHEIGHT = -64;

    // COPPER
    @YamlKey("ore.copper.chance-per-chunk")
    public int ORE_COPPER_CHANCE = 40;
    @YamlKey("ore.copper.max-vein-size")
    public int ORE_COPPER_VEINSIZE = 10;
    @YamlKey("ore.copper.max-veins")
    public int ORE_COPPER_MAXVEINNUMBER = 21;
    @YamlKey("ore.copper.common-spawn-height")
    public int ORE_COPPER_COMMONSPAWNHEIGHT = 48;
    @YamlKey("ore.copper.max-spawn-height")
    public int ORE_COPPER_MAXSPAWNHEIGHT = 104;
    @YamlKey("ore.copper.min-spawn-height")
    public int ORE_COPPER_MINSPAWNHEIGHT = -16;

    // GRAVEL
    @YamlKey("ore.gravel.chance-per-chunk")
    public int ORE_GRAVEL_CHANCE = 75;
    @YamlKey("ore.gravel.max-vein-size")
    public int ORE_GRAVEL_VEINSIZE = 45;
    @YamlKey("ore.gravel.max-veins")
    public int ORE_GRAVEL_MAXVEINNUMBER = 29;
    @YamlKey("ore.gravel.common-spawn-height")
    public int ORE_GRAVEL_COMMONSPAWNHEIGHT = 255;
    @YamlKey("ore.gravel.max-spawn-height")
    public int ORE_GRAVEL_MAXSPAWNHEIGHT = 300;
    @YamlKey("ore.gravel.min-spawn-height")
    public int ORE_GRAVEL_MINSPAWNHEIGHT = -64;

    // ANDESITE
    @YamlKey("ore.andesite.chance-per-chunk")
    public int ORE_ANDESITE_CHANCE = 80;
    @YamlKey("ore.andesite.max-vein-size")
    public int ORE_ANDESITE_VEINSIZE = 45;
    @YamlKey("ore.andesite.max-veins")
    public int ORE_ANDESITE_MAXVEINNUMBER = 31;
    @YamlKey("ore.andesite.common-spawn-height")
    public int ORE_ANDESITE_COMMONSPAWNHEIGHT = 255;
    @YamlKey("ore.andesite.max-spawn-height")
    public int ORE_ANDESITE_MAXSPAWNHEIGHT = 300;
    @YamlKey("ore.andesite.min-spawn-height")
    public int ORE_ANDESITE_MINSPAWNHEIGHT = -64;

    // DIORITE
    @YamlKey("ore.diorite.chance-per-chunk")
    public int ORE_DIORITE_CHANCE = 80;
    @YamlKey("ore.diorite.max-vein-size")
    public int ORE_DIORITE_VEINSIZE = 45;
    @YamlKey("ore.diorite.max-veins")
    public int ORE_DIORITE_MAXVEINNUMBER = 30;
    @YamlKey("ore.diorite.common-spawn-height")
    public int ORE_DIORITE_COMMONSPAWNHEIGHT = 255;
    @YamlKey("ore.diorite.max-spawn-height")
    public int ORE_DIORITE_MAXSPAWNHEIGHT = 300;
    @YamlKey("ore.diorite.min-spawn-height")
    public int ORE_DIORITE_MINSPAWNHEIGHT = -64;

    // GRANITE
    @YamlKey("ore.granite.chance-per-chunk")
    public int ORE_GRANITE_CHANCE = 80;
    @YamlKey("ore.granite.max-vein-size")
    public int ORE_GRANITE_VEINSIZE = 45;
    @YamlKey("ore.granite.max-veins")
    public int ORE_GRANITE_MAXVEINNUMBER = 30;
    @YamlKey("ore.granite.common-spawn-height")
    public int ORE_GRANITE_COMMONSPAWNHEIGHT = 255;
    @YamlKey("ore.granite.max-spawn-height")
    public int ORE_GRANITE_MAXSPAWNHEIGHT = 300;
    @YamlKey("ore.granite.min-spawn-height")
    public int ORE_GRANITE_MINSPAWNHEIGHT = -64;

    // TUFF
    @YamlKey("ore.tuff.chance-per-chunk")
    public int ORE_TUFF_CHANCE = 40;
    @YamlKey("ore.tuff.max-vein-size")
    public int ORE_TUFF_VEINSIZE = 30;
    @YamlKey("ore.tuff.max-veins")
    public int ORE_TUFF_MAXVEINNUMBER = 16;
    @YamlKey("ore.tuff.common-spawn-height")
    public int ORE_TUFF_COMMONSPAWNHEIGHT = -64;
    @YamlKey("ore.tuff.max-spawn-height")
    public int ORE_TUFF_MAXSPAWNHEIGHT = 10;
    @YamlKey("ore.tuff.min-spawn-height")
    public int ORE_TUFF_MINSPAWNHEIGHT = -63;

    // DEEPSLATE
    @YamlKey("ore.deepslate.chance-per-chunk")
    public int ORE_DEEPSLATE_CHANCE = 80;
    @YamlKey("ore.deepslate.max-vein-size")
    public int ORE_DEEPSLATE_VEINSIZE = 45;
    @YamlKey("ore.deepslate.max-veins")
    public int ORE_DEEPSLATE_MAXVEINNUMBER = 15;
    @YamlKey("ore.deepslate.common-spawn-height")
    public int ORE_DEEPSLATE_COMMONSPAWNHEIGHT = 5;
    @YamlKey("ore.deepslate.max-spawn-height")
    public int ORE_DEEPSLATE_MAXSPAWNHEIGHT = 15;
    @YamlKey("ore.deepslate.min-spawn-height")
    public int ORE_DEEPSLATE_MINSPAWNHEIGHT = 0;

    @YamlComment("Turn this off to remove any cave carveouts, including their decorations.")
    @YamlKey("feature_toggle.caves")
    public boolean FEATURE_CAVES_ENABLED = true;
    @YamlComment("Turns off cave decorations like walls and stalactites/stalagmites")
    @YamlKey("feature_toggle.cavedecorators")
    public boolean FEATURE_CAVEDECORATORS_ENABLED = true;
    @YamlComment("Turns off clusters like dripstone and lush clusters. You can individually turn them off with maxsize set to 0.")
    @YamlKey("feature_toggle.caveclusters")
    public boolean FEATURE_CAVECLUSTERS_ENABLED = true;
    @YamlComment("Turns off the custom stalactites/stalagmites built out of regular blocks (cobbled deepslate wall, cobblestone wall, sandstone wall, ice, etc.) in regular/deep/frozen/mossy/large/lush/mushroom caves and ruined portals. Does NOT affect real pointed dripstone or sulfur spikes.")
    @YamlKey("feature_toggle.stalactites")
    public boolean FEATURE_STALACTITES_ENABLED = false;
    @YamlComment("No animals anymore (AS OF v22.0.0, DOES NOT DISABLE SPAWNERS. USE THE OTHER OPTION FOR THAT). Ensure to `.setGameRule(GameRule.DO_MOB_SPAWNING, false)` to make sure none actually spawn afterwards.")
    @YamlKey("feature_toggle.animals")
    public boolean FEATURE_ANIMALS_ENABLED = true;
    @YamlComment("Disables placing spawners")
    @YamlKey("feature_toggle.spawners")
    public boolean FEATURE_SPAWNERS_ENABLED = true;
    @YamlComment("Toggle (precious) ores")
    @YamlKey("feature_toggle.ores")
    public boolean FEATURE_ORES_ENABLED = true;
    @YamlComment("'Trees' means the big trees")
    @YamlKey("feature_toggle.trees")
    public boolean FEATURE_TREES_ENABLED = true;
    @YamlComment("'Tall' means those tree-like mushrooms. The smaller ones are governed by the plants-toggle.")
    @YamlKey("feature_toggle.tall_mushrooms")
    public boolean FEATURE_TALL_MUSHROOMS_ENABLED = true;
    @YamlComment("'Plants' mean everything but the big trees")
    @YamlKey("feature_toggle.plants")
    public boolean FEATURE_PLANTS_ENABLED = true;
    @YamlComment("Toggle this for no more villages, ruined portals, ...")
    @YamlKey("feature_toggle.structures")
    public boolean FEATURE_STRUCTURES_ENABLED = true;
    @YamlComment("Small lanterns, barrels, chests, ...")
    @YamlKey("feature_toggle.decorations")
    public boolean FEATURE_DECORATIONS_ENABLED = true;

    // Extras
    @YamlComment("What language file should be used?")
    @YamlKey("lang")
    public String LANGUAGE_FILE = "eng.yml";

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean areCavesEnabled() {
        return c.FEATURE_CAVES_ENABLED;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean areTreesEnabled() {
        return c.FEATURE_TREES_ENABLED;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean areTallMushroomsEnabled() {
        return c.FEATURE_TALL_MUSHROOMS_ENABLED;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean arePlantsEnabled() {
        return c.FEATURE_PLANTS_ENABLED;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean areStructuresEnabled() {
        return c.FEATURE_STRUCTURES_ENABLED;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean areAnimalsEnabled() {
        return c.FEATURE_ANIMALS_ENABLED;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean areDecorationsEnabled() {
        return c.FEATURE_DECORATIONS_ENABLED;
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    public static boolean areStalactitesEnabled() {
        return c.FEATURE_STALACTITES_ENABLED;
    }
}

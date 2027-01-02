package org.terraform.biome;

import org.terraform.biome.japan.JapanCityHandler;
import org.terraform.structure.japancity.JapanCity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.biome.beach.*;
import org.terraform.biome.cavepopulators.AbstractCavePopulator;
import org.terraform.biome.cavepopulators.ForestedMountainsCavePopulator;
import org.terraform.biome.cavepopulators.FrozenCavePopulator;
import org.terraform.biome.cavepopulators.MossyCavePopulator;
import org.terraform.biome.chinaheaven.ChinaHeaven;
import org.terraform.biome.chinaheaven.ChinaHeavenHandler;
import org.terraform.biome.chinaregions.*;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.structure.chinacity.ChinaCity;
import org.terraform.structure.chinacity.District;
import org.terraform.biome.flat.*;
import org.terraform.biome.karst.*;
import org.terraform.biome.mountainous.*;
import org.terraform.biome.ocean.*;
import org.terraform.biome.river.*;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.YellowRiver;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.data.CoordPair;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.utils.datastructs.ConcurrentLRUCache;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.FastNoise.NoiseType;
import org.terraform.utils.noise.NoiseCacheHandler;
import org.terraform.utils.noise.NoiseCacheHandler.NoiseCacheEntry;
import org.terraform.utils.version.Version;

import java.util.*;

public enum BiomeBank {
    // MOUNTAINOUS
    SNOWY_MOUNTAINS(
            new SnowyMountainsHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.SNOWY,
            TConfig.c.BIOME_SNOWY_MOUNTAINS_WEIGHT,
            new FrozenCavePopulator()
    ),
    BIRCH_MOUNTAINS(new BirchMountainsHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.COLD,
            TConfig.c.BIOME_BIRCH_MOUNTAINS_WEIGHT
    ),
    CHERRY_MOUNTAINS(new CherryMountainsHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.COLD,
            TConfig.c.BIOME_CHERRY_MOUNTAINS_WEIGHT
    ),
    ROCKY_MOUNTAINS(new RockyMountainsHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_ROCKY_MOUNTAINS_WEIGHT
    ),
/*    WINDSWEPT_HILLS(new WindsweptHillsHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_ROCKY_MOUNTAINS_WEIGHT
    ),*/
    FORESTED_MOUNTAINS(new ForestedMountainsHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_FORESTED_MOUNTAINS_WEIGHT,
            new ForestedMountainsCavePopulator()
    ),
    SHATTERED_SAVANNA(new ShatteredSavannaHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.DRY_VEGETATION,
            TConfig.c.BIOME_SHATTERED_SAVANNA_WEIGHT
    ),
    PAINTED_HILLS(new PaintedHillsHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.DRY_VEGETATION,
            TConfig.c.BIOME_PAINTED_HILLS_WEIGHT
    ),
    BADLANDS_CANYON(new BadlandsCanyonHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_BADLANDS_MOUNTAINS_WEIGHT
    ),
    // For now, disabled by default.
    DESERT_MOUNTAINS(
            new DesertHillsHandler(),
            BiomeType.MOUNTAINOUS,
            BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_DESERT_MOUNTAINS_WEIGHT
    ),

    // HIGH MOUNTAINOUS
    JAGGED_PEAKS(
            new JaggedPeaksHandler(),
            BiomeType.HIGH_MOUNTAINOUS,
            BiomeClimate.SNOWY,
            TConfig.c.BIOME_JAGGED_PEAKS_WEIGHT,
            new FrozenCavePopulator()
    ),
    COLD_JAGGED_PEAKS(new JaggedPeaksHandler(),
            BiomeType.HIGH_MOUNTAINOUS,
            BiomeClimate.COLD,
            TConfig.c.BIOME_JAGGED_PEAKS_WEIGHT,
            new FrozenCavePopulator()
    ),
    TRANSITION_JAGGED_PEAKS(new JaggedPeaksHandler(),
            BiomeType.HIGH_MOUNTAINOUS,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_JAGGED_PEAKS_WEIGHT,
            new FrozenCavePopulator()
    ),
    FORESTED_PEAKS(new ForestedMountainsHandler(),
            BiomeType.HIGH_MOUNTAINOUS,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_FORESTED_MOUNTAINS_WEIGHT,
            new ForestedMountainsCavePopulator()
    ),
    SHATTERED_SAVANNA_PEAK(new ShatteredSavannaHandler(),
            BiomeType.HIGH_MOUNTAINOUS,
            BiomeClimate.DRY_VEGETATION,
            TConfig.c.BIOME_SHATTERED_SAVANNA_WEIGHT
    ),
    BADLANDS_CANYON_PEAK(new BadlandsCanyonHandler(),
            BiomeType.HIGH_MOUNTAINOUS,
            BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_BADLANDS_MOUNTAINS_WEIGHT
    ),

    // OCEANIC
    OCEAN(
            new OceansHandler(BiomeType.OCEANIC),
            BiomeType.OCEANIC,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_OCEAN_WEIGHT
    ),
    BLACK_OCEAN(new BlackOceansHandler(BiomeType.OCEANIC),
            BiomeType.OCEANIC,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_BLACK_OCEAN_WEIGHT
    ),
    COLD_OCEAN(new ColdOceansHandler(BiomeType.OCEANIC),
            BiomeType.OCEANIC,
            BiomeClimate.COLD,
            TConfig.c.BIOME_COLD_OCEAN_WEIGHT
    ),
    FROZEN_OCEAN(new FrozenOceansHandler(BiomeType.OCEANIC),
            BiomeType.OCEANIC,
            BiomeClimate.SNOWY,
            TConfig.c.BIOME_FROZEN_OCEAN_WEIGHT,
            new FrozenCavePopulator()
    ),
    WARM_OCEAN(new WarmOceansHandler(BiomeType.OCEANIC),
            BiomeType.OCEANIC,
            BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_WARM_OCEAN_WEIGHT
    ),
    HUMID_OCEAN(new WarmOceansHandler(BiomeType.OCEANIC),
            BiomeType.OCEANIC,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_HUMID_OCEAN_WEIGHT
    ),
    DRY_OCEAN(new WarmOceansHandler(BiomeType.OCEANIC),
            BiomeType.OCEANIC,
            BiomeClimate.DRY_VEGETATION,
            TConfig.c.BIOME_DRY_OCEAN_WEIGHT
    ),
    CORAL_REEF_OCEAN(new CoralReefOceanHandler(BiomeType.OCEANIC),
            BiomeType.OCEANIC,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_CORALREEF_OCEAN_WEIGHT
    ),

    // RIVERS (Don't include in selectBiome)
    // Rivers are handled specially and will not be allocated in selectBiome
    RIVER(new RiverHandler(), BiomeType.RIVER, BiomeClimate.TRANSITION),
    BOG_RIVER(new BogRiverHandler(), BiomeType.RIVER, BiomeClimate.DRY_VEGETATION),
    CHERRY_GROVE_RIVER(new CherryGroveRiverHandler(), BiomeType.RIVER, BiomeClimate.COLD),
    SCARLET_FOREST_RIVER(new ScarletForestRiverHandler(), BiomeType.RIVER, BiomeClimate.COLD),
    JUNGLE_RIVER(new JungleRiverHandler(), BiomeType.RIVER, BiomeClimate.HUMID_VEGETATION),
    FROZEN_RIVER(new FrozenRiverHandler(),
            BiomeType.RIVER,
            BiomeClimate.SNOWY,
            new FrozenCavePopulator()
    ), // Special case, handle later
    DARK_FOREST_RIVER(
            new DarkForestRiverHandler(),
            BiomeType.RIVER,
            BiomeClimate.HUMID_VEGETATION,
            new FrozenCavePopulator()
    ), // Special case, handle later
    DESERT_RIVER(new DesertRiverHandler(), BiomeType.RIVER, BiomeClimate.HOT_BARREN),
    BADLANDS_RIVER(new BadlandsRiverHandler(), BiomeType.RIVER, BiomeClimate.HOT_BARREN),

    // DEEP OCEANIC
    DEEP_OCEAN(
            new OceansHandler(BiomeType.DEEP_OCEANIC),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_DEEP_OCEAN_WEIGHT
    ),
    DEEP_COLD_OCEAN(new ColdOceansHandler(BiomeType.DEEP_OCEANIC),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.COLD,
            TConfig.c.BIOME_DEEP_COLD_OCEAN_WEIGHT
    ),
    DEEP_BLACK_OCEAN(new BlackOceansHandler(BiomeType.DEEP_OCEANIC),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_DEEP_BLACK_OCEAN_WEIGHT
    ),
    DEEP_FROZEN_OCEAN(new FrozenOceansHandler(BiomeType.DEEP_OCEANIC),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.SNOWY,
            TConfig.c.BIOME_DEEP_FROZEN_OCEAN_WEIGHT,
            new FrozenCavePopulator()
    ),
    DEEP_WARM_OCEAN(new WarmOceansHandler(BiomeType.DEEP_OCEANIC),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_DEEP_WARM_OCEAN_WEIGHT
    ),
    DEEP_HUMID_OCEAN(new WarmOceansHandler(BiomeType.DEEP_OCEANIC),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_DEEP_HUMID_OCEAN_WEIGHT
    ),
    DEEP_DRY_OCEAN(new WarmOceansHandler(BiomeType.DEEP_OCEANIC),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.DRY_VEGETATION,
            TConfig.c.BIOME_DEEP_DRY_OCEAN_WEIGHT
    ),
    DEEP_LUKEWARM_OCEAN(new LukewarmOceansHandler(BiomeType.DEEP_OCEANIC),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_DEEP_LUKEWARM_OCEAN_WEIGHT
    ),
    MUSHROOM_ISLANDS(new MushroomIslandHandler(),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_MUSHROOM_ISLAND_WEIGHT
    ),

    // FLAT
    PLAINS(new PlainsHandler(), BiomeType.FLAT, BiomeClimate.TRANSITION, TConfig.c.BIOME_PLAINS_WEIGHT),
    MEADOW(new MeadowHandler(), BiomeType.FLAT, BiomeClimate.TRANSITION, TConfig.c.BIOME_MEADOW_WEIGHT),
    ELEVATED_PLAINS(new ElevatedPlainsHandler(),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_ELEVATED_PLAINS_WEIGHT
    ),
    GORGE(new GorgeHandler(), BiomeType.FLAT, BiomeClimate.TRANSITION, TConfig.c.BIOME_GORGE_WEIGHT),
    PETRIFIED_CLIFFS(new PetrifiedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_PETRIFIEDCLIFFS_WEIGHT
    ),
    ARCHED_CLIFFS(new ArchedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_ARCHED_CLIFFS_WEIGHT
    ),
    CHERRY_ARCHED_CLIFFS(new CherryArchedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_CHERRY_ARCHED_CLIFFS_WEIGHT
    ),
    FLOWER_ARCHED_CLIFFS(new FlowerArchedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_FLOWER_ARCHED_CLIFFS_WEIGHT
    ),
    RED_ROCK_ARCHED_CLIFFS(new RedRockArchedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_RED_ROCK_ARCHED_CLIFFS_WEIGHT
    ),
    LUSH_ARCHED_CLIFFS(new LushArchedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_LUSH_ARCHED_CLIFFS_WEIGHT
    ),
    SNOWY_ARCHED_CLIFFS(new SnowyArchedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.SNOWY,
            TConfig.c.BIOME_SNOWY_ARCHED_CLIFFS_WEIGHT
    ),
    SCARLET_ARCHED_CLIFFS(new ScarletArchedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.COLD,
            TConfig.c.BIOME_SCARLET_ARCHED_CLIFFS_WEIGHT
    ),
    SAVANNA(new SavannaHandler(),
            BiomeType.FLAT,
            BiomeClimate.DRY_VEGETATION,
            TConfig.c.BIOME_SAVANNA_WEIGHT
    ),
    MUDDY_BOG(new MuddyBogHandler(),
            BiomeType.FLAT,
            BiomeClimate.DRY_VEGETATION,
            TConfig.c.BIOME_MUDDYBOG_WEIGHT
    ),
    FOREST(new ForestHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_FOREST_WEIGHT
    ),
    FLOWER_FOREST(new FlowerForestHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_FLOWERFOREST_WEIGHT
    ),
    JUNGLE(new JungleHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_JUNGLE_WEIGHT
    ),
    SPARSE_JUNGLE(new SparseJungleHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_SPARSE_JUNGLE_WEIGHT
    ),
    BAMBOO_FOREST(new BambooForestHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_BAMBOO_FOREST_WEIGHT
    ),
    DESERT(new DesertHandler(), BiomeType.FLAT, BiomeClimate.HOT_BARREN, TConfig.c.BIOME_DESERT_WEIGHT),
    BADLANDS(new BadlandsHandler(),
            BiomeType.FLAT,
            BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_BADLANDS_WEIGHT
    ),
    ERODED_PLAINS(new ErodedPlainsHandler(),
            BiomeType.FLAT,
            BiomeClimate.COLD,
            TConfig.c.BIOME_ERODED_PLAINS_WEIGHT
    ),
    SCARLET_FOREST(new ScarletForestHandler(),
            BiomeType.FLAT,
            BiomeClimate.COLD,
            TConfig.c.BIOME_SCARLETFOREST_WEIGHT
    ),
    CHERRY_GROVE(new CherryGroveHandler(),
            BiomeType.FLAT,
            BiomeClimate.COLD,
            TConfig.c.BIOME_CHERRYGROVE_WEIGHT
    ),
    TAIGA(new TaigaHandler(), BiomeType.FLAT, BiomeClimate.COLD, TConfig.c.BIOME_TAIGA_WEIGHT),
    DAPPLED_FOREST(new DappledForestHandler(),
            BiomeType.FLAT,
            BiomeClimate.COLD,
            TConfig.c.BIOME_DAPPLEDFOREST_WEIGHT
    ),
    SNOWY_TAIGA(new SnowyTaigaHandler(),
            BiomeType.FLAT,
            BiomeClimate.SNOWY,
            TConfig.c.BIOME_SNOWY_TAIGA_WEIGHT,
            new FrozenCavePopulator()
    ),
    SNOWY_WASTELAND(new SnowyWastelandHandler(),
            BiomeType.FLAT,
            BiomeClimate.SNOWY,
            TConfig.c.BIOME_SNOWY_WASTELAND_WEIGHT,
            new FrozenCavePopulator()
    ),
    ICE_SPIKES(new IceSpikesHandler(),
            BiomeType.FLAT,
            BiomeClimate.SNOWY,
            TConfig.c.BIOME_ICE_SPIKES_WEIGHT,
            new FrozenCavePopulator()
    ),
    DARK_FOREST(new DarkForestHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_DARK_FOREST_WEIGHT
    ),
    PALE_FOREST(new PaleForestHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            (Version.VERSION.isAtLeast(Version.v1_21_4)) ? TConfig.c.BIOME_PALE_FOREST_WEIGHT : 0
    ),
    SWAMP(new SwampHandler(), BiomeType.FLAT, BiomeClimate.HUMID_VEGETATION, TConfig.c.BIOME_SWAMP_WEIGHT),
    MANGROVE(new MangroveHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_MANGROVE_WEIGHT
    ),

    // BEACHES (Don't include in selectBiome)
    SANDY_BEACH(new SandyBeachHandler(), BiomeType.BEACH, BiomeClimate.TRANSITION),
    BOG_BEACH(new BogBeachHandler(), BiomeType.BEACH, BiomeClimate.DRY_VEGETATION),
    DARK_FOREST_BEACH(new DarkForestBeachHandler(), BiomeType.BEACH, BiomeClimate.HUMID_VEGETATION),
    BADLANDS_BEACH(new BadlandsBeachHandler(), BiomeType.BEACH, BiomeClimate.HOT_BARREN),
    MUSHROOM_BEACH(new MushroomBeachHandler(), BiomeType.BEACH, BiomeClimate.TRANSITION),
    BLACK_OCEAN_BEACH(new BlackOceanBeachHandler(), BiomeType.BEACH, BiomeClimate.COLD),
    ROCKY_BEACH(new RockBeachHandler(), BiomeType.BEACH, BiomeClimate.COLD),
    ICY_BEACH(new IcyBeachHandler(), BiomeType.BEACH, BiomeClimate.SNOWY, new FrozenCavePopulator()),
    MUDFLATS(new MudflatsHandler(), BiomeType.BEACH, BiomeClimate.HUMID_VEGETATION), // Special case, handle later
    CHERRY_GROVE_BEACH(new CherryGroveBeachHandler(), BiomeType.BEACH, BiomeClimate.COLD),
    SCARLET_FOREST_BEACH(new ScarletForestBeachHandler(), BiomeType.BEACH, BiomeClimate.COLD),
    DAPPLEDFOREST_BEACH(new DappledForestBeachHandler(), BiomeType.BEACH, BiomeClimate.COLD),

    // Replacement-only variants: never contenders in selectBiome, they swap in
    // for a biome that was already picked. New entries go at the end, since
    // large item decoration is seeded by ordinal.
    BLUESHROOM_ISLANDS(new BlueshroomIslandHandler(), BiomeType.DEEP_OCEANIC, BiomeClimate.TRANSITION),
    BLUESHROOM_BEACH(new BlueshroomBeachHandler(), BiomeType.BEACH, BiomeClimate.TRANSITION),
    BLUESHROOM_ARCHED_CLIFFS(new BlueshroomArchedCliffsHandler(), BiomeType.FLAT, BiomeClimate.TRANSITION),
    DRIPSTONE_ARCHED_CLIFFS(new DripstoneArchedCliffsHandler(), BiomeType.FLAT, BiomeClimate.TRANSITION),
    FROZEN_ARCHED_CLIFFS(new FrozenArchedCliffsHandler(), BiomeType.FLAT, BiomeClimate.SNOWY),
    SNOWY_CHERRY_GROVE(new SnowyCherryGroveHandler(), BiomeType.FLAT, BiomeClimate.COLD),
    GLOW_REEF(new GlowReefOceanHandler(BiomeType.OCEANIC), BiomeType.OCEANIC, BiomeClimate.HUMID_VEGETATION),
    FROZEN_SCARLET_ARCHED_CLIFFS(new FrozenScarletArchedCliffsHandler(), BiomeType.FLAT, BiomeClimate.COLD),
    // New biomes, only in the worlds of biome.new-biomes.worlds
    WOKE_GROVE(new WokeGroveHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_WOKE_GROVE_WEIGHT
    ),
    // Swapped in around wide stretches of river, see calculateBiome
    YELLOW_RIVER(new YellowRiverHandler(), BiomeType.RIVER, BiomeClimate.TRANSITION),
    YELLOW_RIVER_BANK(new YellowRiverBankHandler(), BiomeType.BEACH, BiomeClimate.TRANSITION),
    EMPTY_OCEAN(new EmptyOceanHandler(),
            BiomeType.DEEP_OCEANIC,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_EMPTYOCEAN_WEIGHT
    ),
    WOKE_ARCHED_CLIFFS(new WokeArchedCliffsHandler(),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION,
            TConfig.c.BIOME_WOKE_ARCHED_CLIFFS_WEIGHT
    ),
    WOKE_GROVE_RIVER(new WokeGroveRiverHandler(), BiomeType.RIVER, BiomeClimate.TRANSITION),
    WOKE_SKY_ISLANDS(new WokeSkyIslandsHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_WOKE_SKY_ISLANDS_WEIGHT
    ),
    KARST_BAMBOO_VALLEY(new KarstBambooValleyHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            // Needs cherry and mangrove blocks
            (Version.VERSION.isAtLeast(Version.v1_20)) ? TConfig.c.BIOME_KARST_BAMBOO_VALLEY_WEIGHT : 0
    ),
    KARST_BAMBOO_RIVER(new KarstBambooRiverHandler(), BiomeType.RIVER, BiomeClimate.HUMID_VEGETATION),
    KARST_BAMBOO_BEACH(new KarstBambooBeachHandler(), BiomeType.BEACH, BiomeClimate.HUMID_VEGETATION),
    EVIL_WOKE_GROVE(new EvilWokeGroveHandler(),
            BiomeType.FLAT,
            BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_EVIL_WOKE_GROVE_WEIGHT
    ),
    EVIL_WOKE_GROVE_RIVER(new EvilWokeGroveRiverHandler(), BiomeType.RIVER, BiomeClimate.TRANSITION),
    CHINA_PLAINS(new ChinaPlainsHandler(), BiomeType.FLAT, BiomeClimate.TRANSITION,
            TConfig.c.BIOME_CHINA_PLAINS_WEIGHT),
    MONGOLIAN_GRASSLAND(new MongolianGrasslandHandler(), BiomeType.FLAT, BiomeClimate.COLD,
            TConfig.c.BIOME_MONGOLIAN_GRASSLAND_WEIGHT),
    LOESS_PLATEAU(new LoessPlateauHandler(), BiomeType.FLAT, BiomeClimate.DRY_VEGETATION,
            (Version.VERSION.isAtLeast(Version.v1_19_4)) ? TConfig.c.BIOME_LOESS_PLATEAU_WEIGHT : 0),
    TIBETAN_PLATEAU(new TibetanPlateauHandler(), BiomeType.FLAT, BiomeClimate.SNOWY,
            TConfig.c.BIOME_TIBETAN_PLATEAU_WEIGHT),
    SICHUAN_BAMBOO_MOUNTAINS(new SichuanBambooMountainsHandler(), BiomeType.FLAT, BiomeClimate.HUMID_VEGETATION,
            TConfig.c.BIOME_SICHUAN_BAMBOO_MOUNTAINS_WEIGHT),
    ZHANGYE_DANXIA(new ZhangyeDanxiaHandler(), BiomeType.FLAT, BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_ZHANGYE_DANXIA_WEIGHT),
    GOBI_DESERT(new GobiDesertHandler(), BiomeType.FLAT, BiomeClimate.HOT_BARREN,
            TConfig.c.BIOME_GOBI_DESERT_WEIGHT),
    // Districts of the Chinese cities, placed by ChinaCity and never picked by weight
    CHINA_CITY_SLUM(new ChinaCityHandler(CustomBiomeType.CHINA_CITY_SLUM), BiomeType.FLAT, BiomeClimate.TRANSITION),
    CHINA_CITY_MIDDLE(new ChinaCityHandler(CustomBiomeType.CHINA_CITY_MIDDLE),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION),
    CHINA_CITY_RICH(new ChinaCityHandler(CustomBiomeType.CHINA_CITY_RICH), BiomeType.FLAT, BiomeClimate.TRANSITION),
    CHINA_CITY_PALACE(new ChinaCityHandler(CustomBiomeType.CHINA_CITY_PALACE),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION),
    CHINA_CITY_OUTSKIRTS(new ChinaCityHandler(CustomBiomeType.CHINA_CITY_OUTSKIRTS),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION),
    CHINA_CITY_INNER_PALACE(new ChinaCityHandler(CustomBiomeType.CHINA_CITY_INNER_PALACE),
            BiomeType.FLAT,
            BiomeClimate.TRANSITION),
    // Districts of the Japanese castle towns, placed by JapanCity and never picked by weight
    JAPAN_CASTLE(new JapanCityHandler(CustomBiomeType.JAPAN_CASTLE), BiomeType.FLAT, BiomeClimate.TRANSITION),
    JAPAN_SAMURAI(new JapanCityHandler(CustomBiomeType.JAPAN_SAMURAI), BiomeType.FLAT, BiomeClimate.TRANSITION),
    JAPAN_MERCHANT(new JapanCityHandler(CustomBiomeType.JAPAN_MERCHANT), BiomeType.FLAT, BiomeClimate.TRANSITION),
    JAPAN_COMMONER(new JapanCityHandler(CustomBiomeType.JAPAN_COMMONER), BiomeType.FLAT, BiomeClimate.TRANSITION),
    JAPAN_SLUM(new JapanCityHandler(CustomBiomeType.JAPAN_SLUM), BiomeType.FLAT, BiomeClimate.TRANSITION),
    JAPAN_OUTSKIRTS(new JapanCityHandler(CustomBiomeType.JAPAN_OUTSKIRTS), BiomeType.FLAT, BiomeClimate.TRANSITION),
    // Placed by ChinaHeaven, never picked by weight
    CHINA_HEAVEN(new ChinaHeavenHandler(), BiomeType.FLAT, BiomeClimate.HUMID_VEGETATION),
    ;
    // Salt for the Blueshroom Islands roll, see BiomeSection.getReplacementRoll
    private static final long BLUESHROOM_ROLL_SALT = 0x5B1E5A7700F1E1D5L;
    private static final long CHINA_STRAY_ROLL_SALT = 0x7E21B9C4D5A06F38L;
    private static final ConcurrentLRUCache<BiomeSection, BiomeSection> BIOMESECTION_CACHE = new ConcurrentLRUCache<>(
            "BIOMESECTION_CACHE",
            250,
            (key)->{key.doCalculations(); return key; }
    );
    // public static final BiomeBank[] VALUES = values();
    public static boolean debugPrint = false;
    private static @Nullable BiomeBank forcedBiome = null;
    public static @Nullable BiomeBank singleLand = null;
    public static @Nullable BiomeBank singleOcean = null;
    public static @Nullable BiomeBank singleDeepOcean = null;
    public static @Nullable BiomeBank singleMountain = null;
    public static @Nullable BiomeBank singleHighMountain = null;
    private final BiomeHandler handler;
    private final BiomeType type;
    private final AbstractCavePopulator cavePop;
    private final BiomeClimate climate;
    private final int biomeWeight;

    BiomeBank(BiomeHandler handler, BiomeType type, BiomeClimate climate) {
        this.handler = handler;
        this.type = type;

        this.climate = climate;
        // Impossible to pick from selectBiome.
        this.biomeWeight = 0;

        this.cavePop = new MossyCavePopulator();
    }

    BiomeBank(BiomeHandler handler, BiomeType type, BiomeClimate climate, AbstractCavePopulator cavePop) {
        this.handler = handler;
        this.type = type;
        this.climate = climate;

        // Impossible to pick from selectBiome.
        this.biomeWeight = 0;

        this.cavePop = cavePop;
    }

    BiomeBank(BiomeHandler handler, BiomeType type, BiomeClimate climate, int biomeWeight) {
        this.handler = handler;
        this.type = type;
        this.climate = climate;
        this.biomeWeight = biomeWeight;
        this.cavePop = new MossyCavePopulator();
    }

    BiomeBank(BiomeHandler handler,
              BiomeType type,
              BiomeClimate climate,
              int biomeWeight,
              AbstractCavePopulator cavePop)
    {
        this.handler = handler;
        this.type = type;
        this.climate = climate;
        this.cavePop = cavePop;
        this.biomeWeight = biomeWeight;
    }

    /**
     * @param x Block X
     * @param z Block Z
     */
    public static @NotNull BiomeSection getBiomeSectionFromBlockCoords(TerraformWorld tw, int x, int z) {
        BiomeSection sect = new BiomeSection(tw, x, z);
        //		sect.doCalculations();
        sect = BIOMESECTION_CACHE.get(sect);
        return sect;
    }

    /**
     * ChunkX, ChunkZ
     *
     * @return the biome section that this chunk belongs to.
     */
    public static @NotNull BiomeSection getBiomeSectionFromChunk(TerraformWorld tw, int chunkX, int chunkZ) {
        BiomeSection sect = new BiomeSection(tw, chunkX << 4, chunkZ << 4);
        sect = BIOMESECTION_CACHE.get(sect);

        return sect;
    }

    public static @NotNull BiomeSection getBiomeSectionFromSectionCoords(TerraformWorld tw,
                                                                         int x,
                                                                         int z,
                                                                         boolean useSectionCoords)
    {
        BiomeSection sect = new BiomeSection(tw, x, z, useSectionCoords);
        sect = BIOMESECTION_CACHE.get(sect);

        return sect;
    }

    /**
     * WARNING: NOBODY SHOULD BE CALLING THIS METHOD.
     * THIS METHOD WILL RUN ALL CALCULATIONS.
     * <br><br>
     * Use terraformWorld.getCache(...).getBiomeBank(x,y,z) instead.
     *
     * @return exact biome that will appear at these coordinates
     */
    public static @NotNull BiomeBank calculateBiome(@NotNull TerraformWorld tw, int rawX, int height, int rawZ) {
        if (debugPrint) {
            TerraformGeneratorPlugin.logger.info("calculateBiome called with args: "
                                                 + tw.getName()
                                                 + ","
                                                 + rawX
                                                 + ","
                                                 + height
                                                 + ","
                                                 + rawZ);
        }

        if (isHeavenWorld(tw)) {
            return CHINA_HEAVEN;
        }

        // A city keeps its districts over anything else, so no water or land biome cuts into them
        BiomeBank city = ChinaCity.biomeAt(tw, rawX, rawZ);
        if (city == null) {
            city = JapanCity.biomeAt(tw, rawX, rawZ);
        }
        if (city != null) {
            return city;
        }

        BiomeBank bank = calculateHeightIndependentBiome(tw, rawX, rawZ);

        // Bitshift rawX and rawZ. Biome storage is done every 4 blocks,
        // so there's no need to recalculate for every block.

        FastNoise beachNoise = NoiseCacheHandler.getNoise(tw, NoiseCacheEntry.BIOME_BEACH_HEIGHT, (world) -> {
            FastNoise n = new FastNoise((int) world.getSeed());
            n.SetNoiseType(NoiseType.PerlinFractal);
            n.SetFrequency(0.01f);
            n.SetFractalOctaves(4);

            return n;
        });
        // If calculated height is less than sea level, but more than sea level after
        // adding back river height, it means that the river height
        // carved dry land into the sea level.
        // That's a river.
        if (height < TerraformGenerator.seaLevel
            && height + HeightMap.getRawRiverDepth(tw, rawX, rawZ) >= TerraformGenerator.seaLevel)
        {
            bank = bank.getHandler().getRiverType();
            if (debugPrint) {
                TerraformGeneratorPlugin.logger.info("calculateBiome -> River Detected");
            }
            // If the height is at, or slightly higher than, sea level,
            // it is a beach.
        }
        else if (height >= TerraformGenerator.seaLevel && height <= TerraformGenerator.seaLevel + 4 * 2 * Math.abs(
                beachNoise.GetNoise(rawX, rawZ)))
        {
            bank = bank.getHandler().getBeachType();
            if (debugPrint) {
                TerraformGeneratorPlugin.logger.info("calculateBiome -> Beach calculated");
            }
        }

        // Correct submerged biomes. They'll be rivers.
        // Exclude swamps from this check, as swamps are submerged.
        if (bank != BiomeBank.SWAMP
            && bank != BiomeBank.MANGROVE
            && height < TerraformGenerator.seaLevel
            && bank.isDry())
        {
            bank = bank.getHandler().getRiverType();
            if (debugPrint) {
                TerraformGeneratorPlugin.logger.info("calculateBiome -> Biome is submerged, defaulting to river");
            }
        }

        // Oceanic biomes that are above water level
        // should be handled as the closest, most dominant dry biome, or be a beach

        if (!bank.isDry() && height >= TerraformGenerator.seaLevel) {
            if (debugPrint) {
                TerraformGeneratorPlugin.logger.info("calculateBiome -> Submerged biome above ground detected");
            }
            BiomeBank replacement = null;

            // If the ocean handler wants to force a beach default, it will be a beach default.
            if (!bank.getHandler().forceDefaultToBeach() && !BiomeSection.useLegacyLayout()) {
                replacement = BiomeSection.getStrongestDryBiome(tw, rawX, rawZ);
            }
            else if (!bank.getHandler().forceDefaultToBeach()) {
                int highestDom = Integer.MIN_VALUE;
                for (BiomeSection sect : BiomeSection.getSurroundingSections(tw, rawX, rawZ)) {
                    if (debugPrint) {
                        TerraformGeneratorPlugin.logger.info("calculateBiome -> -> Comparison Section: "
                                                             + sect.toString());
                    }
                    if (sect.getBiomeBank().isDry()) {
                        int compDist = (int) sect.getDominanceBasedOnRadius(rawX, rawZ);
                        if (debugPrint) {
                            TerraformGeneratorPlugin.logger.info("calculateBiome -> -> -> Dominance: " + compDist);
                        }
                        if (compDist > highestDom) {
                            replacement = sect.getBiomeBank();
                            highestDom = compDist;
                        }
                    }
                }
            }

            // Fallback to beach if surrounding biomes are not dry
            bank = replacement == null ? bank.getHandler().getBeachType() : replacement;

            if (debugPrint) {
                TerraformGeneratorPlugin.logger.info("calculateBiome -> -> Submerged biome defaulted to: "
                                                     + replacement);
            }

        }
        // The Yellow River and its low banks. Decided by the ground's own
        // height, not the one asked about, so a whole column gets the same biome
        double yellowEdge = YellowRiver.getDistanceToEdge(tw, rawX, rawZ);
        if (yellowEdge < 18 && canBeYellowRiver(bank)) {
            int ground = HeightMap.getBlockHeight(tw, rawX, rawZ);
            if (ground < TerraformGenerator.seaLevel) {
                // Rivers that flow into it keep their own colour
                bank = yellowEdge < 4 ? YELLOW_RIVER : bank;
            }
            else if (ground <= TerraformGenerator.seaLevel + 3) {
                bank = YELLOW_RIVER_BANK;
            }
        }

        if (debugPrint) {
            TerraformGeneratorPlugin.logger.info("calculateBiome -> Evaluated: " + bank);
        }

        return bank;
    }

    /**
     * Oceans, swamps and frozen places keep their own biome
     */
    private static boolean canBeYellowRiver(@NotNull BiomeBank bank) {
        return bank.getType() != BiomeType.OCEANIC
               && bank.getType() != BiomeType.DEEP_OCEANIC
               && bank.getClimate() != BiomeClimate.SNOWY
               && bank != SWAMP
               && bank != MANGROVE;
    }

    /**
     * NOBODY SHOULD BE CALLING THIS METHOD. THIS IS AN INTERNAL CALCULATION,
     * AND IT WILL NOT RETURN THE FINAL BIOME.
     * Use terraformWorld.getCache(...).getBiomeBank(x,y,z) instead.
     * <br><br>
     * Supply y with getHighestGround.
     * <br><br>
     * If for whatever reason, the biome must be calculated intead of
     * fetched from the cache, use calculateBiome(tw,x,y,z);
     *
     * @return a biome type
     */
    public static @NotNull BiomeBank calculateHeightIndependentBiome(TerraformWorld tw, int x, int z)
    {
        // This optimisation doesn't work here. Many aesthetic options rely on
        // the fact that this is block-accurate. Calculating once per 4x4 blocks
        // creates obvious ugly 4x4 artifacts
        // x = (x >> 2) << 2; z = (z >> 2) << 2;

        //There used to be a cache here, but it had an abysmal hitrate of near 0
        // when caching 32 chunks
        BiomeSection mostDominant = BiomeSection.getMostDominantSection(tw,x,z);
        return mostDominant.getBiomeBank();
    }

    public static void initSinglesConfig() {
        try {
            forcedBiome = BiomeBank.valueOf(TConfig.c.BIOME_FORCED_BIOME.toUpperCase(Locale.ENGLISH));
        }
        catch (IllegalArgumentException e) {
            if (TConfig.c.BIOME_FORCE_RADIUS > 0)
                TerraformGeneratorPlugin.logger.error("Unknown forced biome, ignoring it: "
                                                      + TConfig.c.BIOME_FORCED_BIOME);
            forcedBiome = null;
        }
        try {
            singleLand = BiomeBank.valueOf(TConfig.c.BIOME_SINGLE_TERRESTRIAL_TYPE
                                                                                .toUpperCase(Locale.ENGLISH));
        }
        catch (IllegalArgumentException e) {
            singleLand = null;
        }
        try {
            singleOcean = BiomeBank.valueOf(TConfig.c.BIOME_SINGLE_OCEAN_TYPE
                                                                           .toUpperCase(Locale.ENGLISH));
        }
        catch (IllegalArgumentException e) {
            singleOcean = null;
        }
        try {
            singleDeepOcean = BiomeBank.valueOf(TConfig.c.BIOME_SINGLE_DEEPOCEAN_TYPE
                                                                                   .toUpperCase(Locale.ENGLISH));
        }
        catch (IllegalArgumentException e) {
            singleDeepOcean = null;
        }
        try {
            singleMountain = BiomeBank.valueOf(TConfig.c.BIOME_SINGLE_MOUNTAIN_TYPE
                                                                                 .toUpperCase(Locale.ENGLISH));
        }
        catch (IllegalArgumentException e) {
            singleMountain = null;
        }
        try {
            singleHighMountain = BiomeBank.valueOf(TConfig.c.BIOME_SINGLE_HIGHMOUNTAIN_TYPE
                                                                                         .toUpperCase(Locale.ENGLISH));
        }
        catch (IllegalArgumentException e) {
            singleHighMountain = null;
        }
    }

    /**
     * @return true if the world is listed in biome.new-biomes.worlds
     */
    public static boolean hasNewBiomes(@NotNull TerraformWorld tw) {
        List<String> worlds = TConfig.c.BIOME_NEW_BIOMES_WORLDS;
        return worlds != null && worlds.contains(tw.getName());
    }

    /**
     * @return true for the Woke Grove and its variants
     */
    public static boolean isWoke(@NotNull BiomeBank bank) {
        return bank == WOKE_GROVE || bank == WOKE_ARCHED_CLIFFS || bank == WOKE_SKY_ISLANDS;
    }

    /**
     * @return true if the world is listed in biome.china-worlds
     */
    public static boolean hasChinaBiomes(@NotNull TerraformWorld tw) {
        List<String> worlds = TConfig.c.BIOME_CHINA_WORLDS;
        return worlds != null && worlds.contains(tw.getName());
    }

    /**
     * @return true if the world is listed in biome.china-heaven.worlds
     */
    public static boolean isHeavenWorld(@NotNull TerraformWorld tw) {
        List<String> worlds = TConfig.c.BIOME_CHINA_HEAVEN_WORLDS;
        return worlds != null && worlds.contains(tw.getName());
    }

    /**
     * @return true if the world is listed in biome.japan-worlds
     */
    public static boolean hasJapanBiomes(@NotNull TerraformWorld tw) {
        List<String> worlds = TConfig.c.BIOME_JAPAN_WORLDS;
        return worlds != null && worlds.contains(tw.getName());
    }

    private static boolean noChinaWorlds() {
        return TConfig.c.BIOME_CHINA_WORLDS == null || TConfig.c.BIOME_CHINA_WORLDS.isEmpty();
    }

    /**
     * @return true for the biomes that only generate in the China worlds, apart
     * from the city districts
     */
    public static boolean isChinese(@NotNull BiomeBank bank) {
        return isChineseBiome(bank) || bank == KARST_BAMBOO_RIVER || bank == KARST_BAMBOO_BEACH
               || bank == YELLOW_RIVER || bank == YELLOW_RIVER_BANK
               || ChinaCity.districtOf(bank) != null;
    }

    // Biomes that gather in China regions, see selectBiome
    private static boolean isChineseBiome(@NotNull BiomeBank bank) {
        return switch (bank) {
            case KARST_BAMBOO_VALLEY, CHINA_PLAINS, MONGOLIAN_GRASSLAND, LOESS_PLATEAU, TIBETAN_PLATEAU,
                 SICHUAN_BAMBOO_MOUNTAINS, ZHANGYE_DANXIA, GOBI_DESERT -> true;
            default -> false;
        };
    }

    // Weighted biomes that only generate in the listed worlds
    private static boolean isNewBiome(@NotNull BiomeBank bank) {
        return isWoke(bank)
               || bank == EMPTY_OCEAN
               || bank == EVIL_WOKE_GROVE;
    }

    /**
     * Does not currently work for beach and river.
     */
    public static boolean isBiomeEnabled(@NotNull BiomeBank bank) {

        // Replacement-only, so it has no weight: it is around wherever mushroom
        // islands are (or everywhere, when it is the forced deep ocean biome)
        if (bank == BLUESHROOM_ISLANDS) {
            return singleDeepOcean == BLUESHROOM_ISLANDS
                   || (getBlueshroomIslandChance() > 0 && isPickable(MUSHROOM_ISLANDS));
        }

        if (bank == CHINA_HEAVEN) {
            return ChinaHeaven.isEnabled();
        }

        org.terraform.structure.japancity.District japanese = JapanCity.districtOf(bank);
        if (japanese != null) {
            return TConfig.c.BIOME_JAPAN_WORLDS != null && !TConfig.c.BIOME_JAPAN_WORLDS.isEmpty()
                   && JapanCity.isEnabled(japanese);
        }

        District district = ChinaCity.districtOf(bank);
        if (district != null) {
            return !noChinaWorlds() && ChinaCity.isEnabled(district);
        }

        // Only in the worlds listed for them, but one has to be listed at all
        if (bank == YELLOW_RIVER || bank == YELLOW_RIVER_BANK) {
            return !noChinaWorlds()
                   && TConfig.c.HEIGHT_MAP_RIVERS_ENABLED
                   && TConfig.c.BIOME_CHINA_YELLOWRIVER_CHANCE > 0;
        }
        // At chance 1 every mushroom island pick becomes a Blueshroom Island,
        // so plain ones never generate (and locatebiome would search forever)
        if (bank == MUSHROOM_ISLANDS && getBlueshroomIslandChance() >= 1) {
            return false;
        }

        // The other replacement variants work the same way
        for (Variant v : Variants.ALL) {
            if (v.variant() == bank) {
                return v.chance() > 0 && isPickable(v.parent());
            }
        }
        double replaced = 0;
        for (Variant v : Variants.ALL) {
            if (v.parent() == bank) {
                replaced += v.chance();
            }
        }
        if (replaced >= 1) {
            return false;
        }

        return isPickable(bank);
    }

    private static boolean isPickable(@NotNull BiomeBank bank) {
        if (isNewBiome(bank) && TConfig.c.BIOME_NEW_BIOMES_WORLDS.isEmpty()
            && !(bank == EMPTY_OCEAN && ChinaHeaven.isEnabled())
            || isChineseBiome(bank) && noChinaWorlds())
        {
            return false;
        }
        // No China regions and no strays leaves nowhere for them
        if (isChineseBiome(bank)
            && TConfig.c.BIOME_CHINA_REGION_SIZE > 0
            && TConfig.c.BIOME_CHINA_REGION_FREQUENCY <= 0
            && TConfig.c.BIOME_CHINA_REGION_STRAY_CHANCE <= 0)
        {
            return false;
        }
        if (bank.getBiomeWeight() <= 0) {
            return false;
        }

        return switch (bank.getType()) {
            case BEACH, RIVER -> true; // L
            case DEEP_OCEANIC -> singleDeepOcean == null || singleDeepOcean == bank;
            case FLAT -> singleLand == null || singleLand == bank;
            case HIGH_MOUNTAINOUS -> singleHighMountain == null || singleHighMountain == bank;
            case MOUNTAINOUS -> singleMountain == null || singleMountain == bank;
            case OCEANIC -> singleOcean == null || singleOcean == bank;
            // L
        };
    }

    /**
     * Used to get a biomebank from temperature and moisture values.
     */
    public static @NotNull BiomeBank selectBiome(@NotNull BiomeSection section, double temperature, double moisture) {
        if (isHeavenWorld(section.getTw())) {
            return CHINA_HEAVEN;
        }
        if (forcedBiome != null && TConfig.c.BIOME_FORCE_RADIUS > 0) {
            CoordPair lowerZoneBound = new CoordPair(
                    (-TConfig.c.BIOME_FORCE_RADIUS)>>BiomeSection.bitshifts,
                    (-TConfig.c.BIOME_FORCE_RADIUS)>>BiomeSection.bitshifts);
            CoordPair upperZoneBound = new CoordPair(
                    (TConfig.c.BIOME_FORCE_RADIUS)>>BiomeSection.bitshifts,
                    (TConfig.c.BIOME_FORCE_RADIUS)>>BiomeSection.bitshifts);
            if(lowerZoneBound.x() <= section.getX()
                && section.getX() <= upperZoneBound.x()
                && lowerZoneBound.z() <= section.getZ()
               && section.getZ() <= upperZoneBound.z())
            {
                return forcedBiome;
            }
        }

        BiomeBank bank = selectWeightedBiome(section, temperature, moisture);

        // Swapped after the pick, so the contenders (and with them every other
        // section's pick) are exactly the same with or without the variant.
        if (bank == MUSHROOM_ISLANDS) {
            double chance = getBlueshroomIslandChance();
            if (chance > 0 && section.getReplacementRoll(BLUESHROOM_ROLL_SALT) < chance) {
                return BLUESHROOM_ISLANDS;
            }
        }
        // Each variant rolls with its own salt, in list order, so turning one
        // off never changes which regions the others land on
        for (Variant v : Variants.ALL) {
            if (v.parent() == bank) {
                double chance = v.chance();
                if (chance > 0 && section.getReplacementRoll(v.salt()) < chance) {
                    return v.variant();
                }
            }
        }
        return bank;
    }

    /**
     * A rare biome that swaps in for a region of its parent after the normal
     * pick, like Blueshroom Islands
     */
    private record Variant(BiomeBank parent, BiomeBank variant, long salt, java.util.function.DoubleSupplier rawChance) {
        double chance() {
            double c = rawChance.getAsDouble();
            if (Double.isNaN(c) || c <= 0) {
                return 0;
            }
            return Math.min(1, c);
        }
    }

    // In a holder, as the constants aren't all set up while the enum loads
    private static final class Variants {
        static final List<Variant> ALL = List.of(
                new Variant(ARCHED_CLIFFS, BLUESHROOM_ARCHED_CLIFFS, 0x3C1A5E7B9D2F4861L,
                        () -> TConfig.c.BIOME_BLUESHROOM_ARCHED_CLIFFS_CHANCE),
                new Variant(ARCHED_CLIFFS, DRIPSTONE_ARCHED_CLIFFS, 0x71D4E2A98B36C50FL,
                        () -> TConfig.c.BIOME_DRIPSTONE_ARCHED_CLIFFS_CHANCE),
                new Variant(SNOWY_ARCHED_CLIFFS, FROZEN_ARCHED_CLIFFS, 0x5E8F01C3A7B2D946L,
                        () -> TConfig.c.BIOME_FROZEN_ARCHED_CLIFFS_CHANCE),
                new Variant(CHERRY_GROVE, SNOWY_CHERRY_GROVE, 0x2B97F4D60E1C83A5L,
                        () -> TConfig.c.BIOME_SNOWY_CHERRY_GROVE_CHANCE),
                new Variant(CORAL_REEF_OCEAN, GLOW_REEF, 0x6A03C8E5F19B472DL,
                        () -> TConfig.c.BIOME_GLOW_REEF_CHANCE),
                new Variant(SCARLET_ARCHED_CLIFFS, FROZEN_SCARLET_ARCHED_CLIFFS, 0x4D82B6F17C0E935AL,
                        () -> TConfig.c.BIOME_FROZEN_SCARLET_ARCHED_CLIFFS_CHANCE)
        );
    }

    /**
     * @return biome.blueshroomisland.chance, clamped to [0,1]
     */
    public static double getBlueshroomIslandChance() {
        double chance = TConfig.c.BIOME_BLUESHROOM_ISLAND_CHANCE;
        if (Double.isNaN(chance) || chance <= 0) {
            return 0;
        }
        return Math.min(1, chance);
    }

    private static @NotNull BiomeBank selectWeightedBiome(@NotNull BiomeSection section,
                                                          double temperature,
                                                          double moisture)
    {
        Random sectionRand = section.getSectionRandom();

        BiomeType targetType = BiomeType.FLAT;
        BiomeClimate climate = BiomeClimate.selectClimate(temperature, moisture);

        double oceanicNoise = section.getOceanLevel();
        if (oceanicNoise < 0 || TConfig.c.BIOME_OCEANIC_THRESHOLD < 0) {
            oceanicNoise = Math.abs(oceanicNoise);
            if (oceanicNoise >= TConfig.c.BIOME_DEEP_OCEANIC_THRESHOLD) {
                targetType = BiomeType.DEEP_OCEANIC;
            }
            else if (oceanicNoise >= TConfig.c.BIOME_OCEANIC_THRESHOLD) {
                targetType = BiomeType.OCEANIC;
            }
        }
        else {
            // If it isn't an ocean, mountains may be plausible.
            double mountainousNoise = section.getMountainLevel();
            double mountainousThreshold = TConfig.c.BIOME_MOUNTAINOUS_THRESHOLD;
            double highMountainousThreshold = TConfig.c.BIOME_HIGH_MOUNTAINOUS_THRESHOLD;
            if (climate == BiomeClimate.HOT_BARREN) {
                // Hot barren climates only get the strongest peaks. Both
                // thresholds move part of the way towards the noise ceiling,
                // so mountains there stay possible but very rare. Capped at
                // 0.95 because the noise never quite reaches the full scale.
                double rarity = TConfig.c.BIOME_HOTBARREN_MOUNTAIN_RARITY;
                rarity = Double.isNaN(rarity) ? 0 : Math.max(0, Math.min(0.95, rarity));
                mountainousThreshold = Math.max(mountainousThreshold,
                        mountainousThreshold + (BiomeSection.NOISE_LEVEL_SCALE - mountainousThreshold) * rarity);
                highMountainousThreshold = Math.max(highMountainousThreshold,
                        highMountainousThreshold + (BiomeSection.NOISE_LEVEL_SCALE - highMountainousThreshold) * rarity);
            }
            if (mountainousNoise > 0) {
                if (mountainousNoise >= highMountainousThreshold) {
                    targetType = BiomeType.HIGH_MOUNTAINOUS;
                }
                else if (mountainousNoise >= mountainousThreshold) {
                    targetType = BiomeType.MOUNTAINOUS;
                }
            }
        }


        // Force types if they're set.
        switch(targetType){
            case FLAT -> { if(singleLand != null && (!isChineseBiome(singleLand) || hasChinaBiomes(section.getTw()))) return singleLand; }
            case OCEANIC -> { if(singleOcean != null) return singleOcean; }
            case DEEP_OCEANIC -> { if(singleDeepOcean != null) return singleDeepOcean; }
            case MOUNTAINOUS -> { if(singleMountain != null) return singleMountain; }
            case HIGH_MOUNTAINOUS -> { if(singleHighMountain != null) return singleHighMountain; }
        }

        // The Chinese biomes are all flat ones. In worlds that have them they
        // gather in China regions, and are only rarely found outside one.
        boolean newBiomes = hasNewBiomes(section.getTw());
        boolean chineseBiomes = hasChinaBiomes(section.getTw());
        boolean chinaRegion = false;
        if (chineseBiomes && targetType == BiomeType.FLAT && TConfig.c.BIOME_CHINA_REGION_SIZE > 0) {
            chinaRegion = section.isInChinaRegion();
            if (!chinaRegion) {
                chineseBiomes = section.getReplacementRoll(CHINA_STRAY_ROLL_SALT)
                            < TConfig.c.BIOME_CHINA_REGION_STRAY_CHANCE;
            }
        }

        ArrayList<BiomeBank> contenders = new ArrayList<>();
        ArrayList<BiomeBank> chinaContenders = new ArrayList<>();
        for (BiomeBank biome : BiomeBank.values()) {
            //Excludes beaches and rivers
            if (biome.biomeWeight <= 0)
                continue;
            if (biome.getType() != targetType)
                continue;
            if (isNewBiome(biome) && !newBiomes)
                continue;
            if (isChineseBiome(biome) && !chineseBiomes)
                continue;
            if (biome.climate == climate) {
                ArrayList<BiomeBank> list = chinaRegion && isChineseBiome(biome) ? chinaContenders : contenders;
                for (int i = 0; i < biome.biomeWeight; i++) {
                    list.add(biome);
                }
            }
        }
        // A climate with every Chinese biome turned off keeps the usual ones
        if (!chinaContenders.isEmpty()) {
            contenders = chinaContenders;
        }

        if (contenders.isEmpty()) {
            TerraformGeneratorPlugin.logger.info("Defaulted for: "
                                                 + temperature
                                                 + " : "
                                                 + moisture
                                                 + ","
                                                 + climate
                                                 + ":"
                                                 + targetType);
            return switch (targetType) {
                case BEACH -> BiomeBank.valueOf(TConfig.c.BIOME_DEFAULT_BEACH);
                case DEEP_OCEANIC -> BiomeBank.valueOf(TConfig.c.BIOME_DEFAULT_DEEPOCEANIC);
                case FLAT -> BiomeBank.valueOf(TConfig.c.BIOME_DEFAULT_FLAT);
                case MOUNTAINOUS -> BiomeBank.valueOf(TConfig.c.BIOME_DEFAULT_MOUNTAINOUS);
                case OCEANIC -> BiomeBank.valueOf(TConfig.c.BIOME_DEFAULT_OCEANIC);
                case RIVER -> BiomeBank.valueOf(TConfig.c.BIOME_DEFAULT_RIVER);
                case HIGH_MOUNTAINOUS -> BiomeBank.valueOf(TConfig.c.BIOME_DEFAULT_HIGHMOUNTAINOUS);
            };
        }
        else if (TConfig.c.BIOME_REGION_SIZE <= 1) {
            // Old behaviour: every section picks independently
            Collections.shuffle(contenders, sectionRand);
            return contenders.get(0);
        }
        else {
            // Contenders are in a fixed (enum) order, so the same region value
            // picks the same biome for every section in that region.
            return contenders.get((int) (section.getBiomeRegionValue(targetType) * contenders.size()));
        }
    }

    /**
     * @return the cavePop
     */
    public AbstractCavePopulator getCavePop() {
        return cavePop;
    }

    public BiomeType getType() {
        return type;
    }

    /**
     * @return the handler
     */
    public BiomeHandler getHandler() {
        return handler;
    }

    public BiomeClimate getClimate() {
        return climate;
    }

    public int getBiomeWeight() {
        return biomeWeight;
    }

    public boolean isDry() {
        return getType().isDry();
    }
}

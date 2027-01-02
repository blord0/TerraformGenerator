package org.terraform.structure;

import org.terraform.structure.japancity.JapanCity;
import org.terraform.structure.chinacity.ChinaCity;
import org.terraform.biome.BiomeBank;
import org.terraform.utils.GenUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.terraform.data.CoordPair;
import org.terraform.data.MegaChunk;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.structure.ancientcity.AncientCityPopulator;
import org.terraform.structure.catacombs.CatacombsPopulator;
import org.terraform.structure.caves.LargeCavePopulator;
import org.terraform.structure.mineshaft.BadlandsMinePopulator;
import org.terraform.structure.mineshaft.MineshaftPopulator;
import org.terraform.structure.monument.MonumentPopulator;
import org.terraform.structure.pillager.mansion.MansionPopulator;
import org.terraform.structure.pillager.outpost.OutpostPopulator;
import org.terraform.structure.pyramid.PyramidPopulator;
import org.terraform.structure.small.DesertWellPopulator;
import org.terraform.structure.small.WitchHutPopulator;
import org.terraform.structure.small.buriedtreasure.BuriedTreasurePopulator;
import org.terraform.structure.small.camp.AbandonedCampPopulator;
import org.terraform.structure.small.dungeon.SmallDungeonPopulator;
import org.terraform.structure.small.igloo.IglooPopulator;
import org.terraform.structure.small.ruinedportal.RuinedPortalPopulator;
import org.terraform.structure.small.shipwreck.ShipwreckPopulator;
import org.terraform.structure.stronghold.StrongholdPopulator;
import org.terraform.structure.trailruins.TrailRuinsPopulator;
import org.terraform.structure.trialchamber.TrialChamberPopulator;
import org.terraform.structure.village.VillagePopulator;
import org.terraform.structure.village.chinese.ChineseVillagePopulator;
import org.terraform.structure.villagehouse.VillageHousePopulator;
import org.terraform.structure.warmoceanruins.WarmOceanRuinsPopulator;
import org.terraform.utils.datastructs.ConcurrentLRUCache;
import org.terraform.utils.version.Version;

import java.util.*;
import java.util.Map.Entry;

public class StructureRegistry {

    /**
     * The difference small and large is that Large structure populators only run when
     * getLargeStructureForMegaChunk contains the populator. Small structure populators
     * will always attempt to spawn.
     */
    public static final Map<StructureType, SingleMegaChunkStructurePopulator[]> largeStructureRegistry = new EnumMap<>(
            StructureType.class);
    public static final Collection<MultiMegaChunkStructurePopulator> smallStructureRegistry = new ArrayList<>();
    private static final ConcurrentLRUCache<MegaChunkKey, SingleMegaChunkStructurePopulator[]> queryCache
            = new ConcurrentLRUCache<>("structureQueryCache",50, (MegaChunkKey key)->{
        TerraformWorld tw = key.tw;
        MegaChunk mc = key.mc;
        Random structRand = tw.getHashedRand(9, mc.getX(), mc.getZ());
        // There can't be more than a mega dungeon and one of each other type
        int maxStructures = Math.max(0, Math.min(4, TConfig.c.STRUCTURES_MEGACHUNK_MAXSTRUCTURES));
        SingleMegaChunkStructurePopulator[] pops = new SingleMegaChunkStructurePopulator[maxStructures];
        int size = 0;

        // The Empty Ocean and the celestial realm stay free of other structures
        if (mc.getCenterBiome(tw) == BiomeBank.EMPTY_OCEAN || BiomeBank.isHeavenWorld(tw)) {
            return new SingleMegaChunkStructurePopulator[0];
        }

        // Nor does anything large go up in or beside a Chinese city
        CoordPair middle = mc.getCenterBiomeSectionBlockCoords();
        if (middle != null && ChinaCity.siteNear(tw, middle.x(), middle.z(), ChinaCity.MARGIN + 128) != null
                           || middle != null
                              && JapanCity.siteNear(tw, middle.x(), middle.z(), JapanCity.MARGIN + 128) != null) {
            return new SingleMegaChunkStructurePopulator[0];
        }

        // Check if there are any mega dungeons enabled
        if (maxStructures > 0
            && largeStructureRegistry.containsKey(StructureType.MEGA_DUNGEON)
            && largeStructureRegistry.get(StructureType.MEGA_DUNGEON).length > 0)
        {
            // First check if the megadungeons can spawn. Shuffle the array first.
            SingleMegaChunkStructurePopulator[] available = (SingleMegaChunkStructurePopulator[]) shuffleArray(
                    structRand,
                    largeStructureRegistry.get(StructureType.MEGA_DUNGEON)
            );
            for (SingleMegaChunkStructurePopulator pop : available) {
                CoordPair coords = mc.getCenterBiomeSectionBlockCoords(); // pop.getCoordsFromMegaChunk(tw, mc);
                if (coords == null) {
                    continue;
                }

                if (TConfig.areStructuresEnabled() && !isBanned(tw, pop.getClass()) && pop.canSpawn(
                        tw,
                        coords.x() >> 4,
                        coords.z() >> 4,
                        mc.getCenterBiome(tw)
                ))
                {
                    pops[size] = pop;
                    size++;
                    break; // ONLY ONE MEGA DUNGEON.
                }
            }
        }
        // Mega Dungeon will be in slot 0 (highest priority). The others are backups.
        // if (size == 0) {
        // TerraformGeneratorPlugin.logger.info(ChatColor.YELLOW + "MC: " + mc.getX() + "," + mc.getZ() + " - No Mega Dungeon");
        StructureType[] types = {StructureType.LARGE_CAVE, StructureType.VILLAGE, StructureType.LARGE_MISC};
        types = (StructureType[]) shuffleArray(structRand, types);
        for (StructureType type : types) {
            // Stop trying if max structures is hit
            if (size >= maxStructures) {
                break;
            }

            if (largeStructureRegistry.containsKey(type)) {
                for (SingleMegaChunkStructurePopulator pop : largeStructureRegistry.get(type)) {
                    CoordPair coords = mc.getCenterBiomeSectionBlockCoords();
                    if (TConfig.areStructuresEnabled() && !isBanned(tw, pop.getClass()) && pop.canSpawn(tw,
                            coords.x() >> 4,
                            coords.z() >> 4,
                            mc.getCenterBiome(tw)
                    ))
                    {
                        pops[size] = pop;
                        size++;
                        break; // ONLY ONE OF EACH TYPE. Do not try to spawn multiple.
                    }
                }
            }
        }
        // }

        SingleMegaChunkStructurePopulator[] returnVal = new SingleMegaChunkStructurePopulator[size];
        System.arraycopy(pops, 0, returnVal, 0, size);

        return returnVal;
    });


    /**
     * @return true if this one never generates, and can't be located, in this
     * world. The China and Japan worlds only have what is marked for them.
     */
    public static boolean isBanned(@NotNull TerraformWorld tw, @NotNull Class<? extends StructurePopulator> pop) {
        if (BiomeBank.isHeavenWorld(tw)) {
            return true;
        }
        // A Japanese world keeps the same natural features, but no Chinese village
        if (BiomeBank.hasJapanBiomes(tw) && !BiomeBank.hasChinaBiomes(tw)) {
            return !ChinaWorldFeature.class.isAssignableFrom(pop) || ChineseVillagePopulator.class.isAssignableFrom(pop);
        }
        return BiomeBank.hasChinaBiomes(tw) && !ChinaWorldFeature.class.isAssignableFrom(pop);
    }

    /**
     * @return true if small structures must keep out of this chunk
     */
    public static boolean isBarren(@NotNull TerraformWorld tw, int chunkX, int chunkZ) {
        if (BiomeBank.isHeavenWorld(tw)) {
            return true;
        }
        // Also kept clear of the slopes around a city
        if (ChinaCity.siteNear(tw, (chunkX << 4) + 8, (chunkZ << 4) + 8, ChinaCity.MARGIN + 16) != null
            || JapanCity.siteNear(tw, (chunkX << 4) + 8, (chunkZ << 4) + 8, JapanCity.MARGIN + 16) != null) {
            return true;
        }
        return BiomeBank.hasNewBiomes(tw)
               && GenUtils.getBiomesInChunk(tw, chunkX, chunkZ).contains(BiomeBank.EMPTY_OCEAN);
    }

    public static void init() {
        registerStructure(StructureType.VILLAGE, new VillagePopulator());
        registerStructure(StructureType.VILLAGE, new VillageHousePopulator());
        registerStructure(StructureType.VILLAGE, new OutpostPopulator());
        registerStructure(StructureType.VILLAGE, new ChineseVillagePopulator());

        registerStructure(StructureType.MEGA_DUNGEON, new PyramidPopulator());
        registerStructure(StructureType.MEGA_DUNGEON, new MonumentPopulator());
        registerStructure(StructureType.MEGA_DUNGEON, new StrongholdPopulator());
        registerStructure(StructureType.MEGA_DUNGEON, new MansionPopulator());
        registerStructure(StructureType.MEGA_DUNGEON, new AncientCityPopulator());
        if (Version.VERSION.isAtLeast(Version.v1_21)) {
            registerStructure(StructureType.MEGA_DUNGEON, new TrialChamberPopulator());
        }

        registerStructure(StructureType.LARGE_CAVE, new LargeCavePopulator());

        registerStructure(StructureType.LARGE_MISC, new MineshaftPopulator());
        registerStructure(StructureType.LARGE_MISC, new CatacombsPopulator());
        registerStructure(StructureType.LARGE_MISC, new BadlandsMinePopulator());
        registerStructure(StructureType.LARGE_MISC, new WarmOceanRuinsPopulator());
        registerStructure(StructureType.LARGE_MISC, new TrailRuinsPopulator());

        registerStructure(StructureType.SMALL, new SmallDungeonPopulator());
        registerStructure(StructureType.SMALL, new ShipwreckPopulator());
        registerStructure(StructureType.SMALL, new BuriedTreasurePopulator());
        registerStructure(StructureType.SMALL, new RuinedPortalPopulator());
        registerStructure(StructureType.SMALL, new IglooPopulator());
        registerStructure(StructureType.SMALL, new DesertWellPopulator());
        registerStructure(StructureType.SMALL, new WitchHutPopulator());
        registerStructure(StructureType.SMALL, new AbandonedCampPopulator());
    }

    /**
     * Assumes that the supplied type is a singlemegachunkstructurepopulator.
     */
    public static @Nullable StructureType getStructureType(@NotNull Class<? extends SingleMegaChunkStructurePopulator> populatorType) {
        for (Entry<StructureType, SingleMegaChunkStructurePopulator[]> entry : largeStructureRegistry.entrySet()) {
            for (SingleMegaChunkStructurePopulator pops : entry.getValue()) {
                if (populatorType.isInstance(pops)) {
                    return entry.getKey();
                }
            }
        }
        return null; // Invalid populator Type.
    }

    /**
     * @return the structure types that can spawn in this mega chunk
     * Only one is meant to be picked.
     */
    @NotNull
    public static SingleMegaChunkStructurePopulator[] getLargeStructureForMegaChunk(@NotNull TerraformWorld tw,
                                                                                    @NotNull MegaChunk mc)
    {
        return queryCache.get(new MegaChunkKey(tw,mc));
    }

    // Implementing FisherYates shuffle
    private static Object @NotNull [] shuffleArray(@NotNull Random rand, Object[] ar) {
        ar = ar.clone();
        if (ar.length == 0) {
            return ar;
        }
        for (int i = ar.length - 1; i > 0; i--) {
            int index = rand.nextInt(i + 1);
            // Simple swap
            Object a = ar[index];
            ar[index] = ar[i];
            ar[i] = a;
        }
        return ar;
    }

    /**
     * Registers small or large structures. Must implement either SingleMegaChunkStructurePopulator or MultiMegaChunkStructurePopulator.
     */
    public static void registerStructure(StructureType type, @NotNull StructurePopulator pop) {
        if (!pop.isEnabled()) {
            return;// Don't register disabled features
        }

        if (pop instanceof SingleMegaChunkStructurePopulator) {
            SingleMegaChunkStructurePopulator[] pops = {(SingleMegaChunkStructurePopulator) pop};
            if (largeStructureRegistry.containsKey(type)) {
                SingleMegaChunkStructurePopulator[] existing = largeStructureRegistry.get(type);
                SingleMegaChunkStructurePopulator[] old = pops;
                pops = new SingleMegaChunkStructurePopulator[existing.length + 1];
                System.arraycopy(existing, 0, pops, 0, existing.length);
                System.arraycopy(old, 0, pops, existing.length, 1);
            }
            TerraformGeneratorPlugin.logger.info("[Structure Registry] Registered Large Structure: " + pop.getClass()
                                                                                                          .getSimpleName());
            largeStructureRegistry.put(type, pops);
        }
        else if (pop instanceof MultiMegaChunkStructurePopulator) {
            TerraformGeneratorPlugin.logger.info("[Structure Registry] Registered Small Structure: " + pop.getClass()
                                                                                                          .getSimpleName());
            smallStructureRegistry.add((MultiMegaChunkStructurePopulator) pop);
        }

    }

    public static StructurePopulator @NotNull [] getAllPopulators() {
        int size = smallStructureRegistry.size();
        for (StructurePopulator[] types : largeStructureRegistry.values()) {
            size += types.length;
        }
        StructurePopulator[] pops = new StructurePopulator[size];
        int index = 0;

        // Account for all small structures
        for (StructurePopulator pop : smallStructureRegistry) {
            pops[index] = pop;
            index++;
        }

        // Account for all large structures
        for (StructurePopulator[] types : largeStructureRegistry.values()) {
            for (StructurePopulator pop : types) {
                pops[index] = pop;
                index++;
            }
        }
        return pops;
    }

    private static class MegaChunkKey {
        private final TerraformWorld tw;
        private final MegaChunk mc;

        public MegaChunkKey(TerraformWorld tw, MegaChunk mc) {
            super();
            this.tw = tw;
            this.mc = mc;
        }

        @Override
        public int hashCode() {
            return Objects.hash(tw.hashCode(), mc.getX(), mc.getZ());
        }

        @Override
        public boolean equals(Object obj) {
            if (!(obj instanceof MegaChunkKey other)) {
                return false;
            }
            return this.tw.equals(other.tw) && mc.getX() == other.mc.getX() && mc.getZ() == other.mc.getZ();
        }
    }
}

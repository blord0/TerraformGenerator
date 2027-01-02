package org.terraform.structure.village.chinese;

import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.CoordPair;
import org.terraform.data.MegaChunk;
import org.terraform.data.TerraformWorld;
import org.terraform.main.TerraformGeneratorPlugin;
import org.terraform.main.config.TConfig;
import org.terraform.structure.ChinaWorldFeature;
import org.terraform.structure.SingleMegaChunkStructurePopulator;
import org.terraform.utils.GenUtils;
import org.terraform.utils.version.Version;

import java.util.EnumSet;
import java.util.Random;

/**
 * A village of courtyard houses, paddies, a teahouse, market stalls, a paifang
 * gate and a pagoda, for the Chinese biomes
 */
public class ChineseVillagePopulator extends SingleMegaChunkStructurePopulator implements ChinaWorldFeature {

    // The flatter, farming Chinese biomes. The high, dry and barren ones have other ways of building.
    public static final EnumSet<BiomeBank> CHINESE_VILLAGE_BIOMES = EnumSet.of(
            BiomeBank.KARST_BAMBOO_VALLEY,
            BiomeBank.CHINA_PLAINS,
            BiomeBank.SICHUAN_BAMBOO_MOUNTAINS
    );

    @Override
    public @NotNull Random getHashedRandom(@NotNull TerraformWorld tw, int chunkX, int chunkZ) {
        return tw.getHashedRand(30571, chunkX, chunkZ);
    }

    @Override
    public boolean canSpawn(@NotNull TerraformWorld tw, int chunkX, int chunkZ, BiomeBank biome) {
        if (!isEnabled() || !BiomeBank.hasChinaBiomes(tw) || !CHINESE_VILLAGE_BIOMES.contains(biome)) {
            return false;
        }
        CoordPair coords = new MegaChunk(chunkX, chunkZ).getCenterBiomeSectionBlockCoords();
        return HeightMap.getBlockHeight(tw, coords.x(), coords.z()) > TerraformGenerator.seaLevel
               && GenUtils.chance(tw.getHashedRand(chunkX, chunkZ, 58213),
                (int) (TConfig.c.STRUCTURES_VILLAGE_SPAWNRATIO * 10000),
                10000
        );
    }

    @Override
    public void populate(@NotNull TerraformWorld tw, @NotNull PopulatorDataAbstract data) {
        if (!isEnabled()) {
            return;
        }
        CoordPair coords = new MegaChunk(data.getChunkX(), data.getChunkZ()).getCenterBiomeSectionBlockCoords();
        TerraformGeneratorPlugin.logger.info("Spawning Chinese village near " + coords.x() + "," + coords.z());
        new ChineseVillageLayout(data, getHashedRandom(tw, data.getChunkX(), data.getChunkZ()))
                .build(coords.x(), coords.z());
    }

    @Override
    public int getChunkBufferDistance() {
        // The village may shift a little to find flat ground
        return 5;
    }

    @Override
    public boolean isEnabled() {
        return Version.VERSION.isAtLeast(Version.v1_19_4)
               && TConfig.areStructuresEnabled()
               && TConfig.c.STRUCTURES_CHINESEVILLAGE_ENABLED
               && CHINESE_VILLAGE_BIOMES.stream().anyMatch(BiomeBank::isBiomeEnabled);
    }
}

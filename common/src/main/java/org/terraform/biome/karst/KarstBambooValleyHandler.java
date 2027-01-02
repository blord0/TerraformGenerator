package org.terraform.biome.karst;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.chunkdata.ITfgChunkData;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.main.config.TConfig;
import org.terraform.small_items.PlantBuilder;
import org.terraform.tree.FractalTreeBuilder;
import org.terraform.tree.FractalTypes;
import org.terraform.utils.GenUtils;
import org.terraform.utils.blockdata.MultipleFacingBuilder;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.version.V_1_20;

import java.util.Random;

/**
 * A classical Chinese landscape: karst pillars over bamboo groves, plum and
 * cherry blossom, moon bridges and pandas
 */
public class KarstBambooValleyHandler extends BiomeHandler {

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.BAMBOO_JUNGLE;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.KARST_BAMBOO_VALLEY;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                Material.DIRT,
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE),
                GenUtils.randChoice(rand, Material.DIRT, Material.STONE)
        };
    }

    @Override
    public BiomeHandler getTransformHandler() {
        return this;
    }

    @Override
    public void transformTerrain(@NotNull ChunkCache cache,
                                 @NotNull TerraformWorld tw,
                                 Random random,
                                 @NotNull ITfgChunkData chunk,
                                 int x,
                                 int z,
                                 int chunkX,
                                 int chunkZ)
    {
        KarstPillars.build(cache, tw, chunk, x, z, chunkX * 16 + x, chunkZ * 16 + z);
    }

    @Override
    public void populateSmallItems(TerraformWorld world,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) != Material.GRASS_BLOCK
            || !data.getType(rawX, surfaceY + 1, rawZ).isAir()
            || !GenUtils.chance(random, 3, 10))
        {
            return;
        }
        int roll = random.nextInt(20);
        if (roll < 11) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 15) {
            PlantBuilder.FERN.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if (roll < 18 && V_1_20.CHERRY_LOG != null && TConfig.arePlantsEnabled()) {
            data.setBlockData(rawX, surfaceY + 1, rawZ, V_1_20.getPinkPetalData(GenUtils.randInt(random, 1, 4)));
        }
        else if (roll == 18) {
            PlantBuilder.AZURE_BLUET.build(data, rawX, surfaceY + 1, rawZ);
        }
        else {
            PlantBuilder.LARGE_FERN.build(data, rawX, surfaceY + 1, rawZ);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        int startX = data.getChunkX() * 16;
        int startZ = data.getChunkZ() * 16;
        // Blossom trees and summit pines, on a loose grid
        for (int gx = 0; gx < 16; gx += 8) {
            for (int gz = 0; gz < 16; gz += 8) {
                int x = startX + gx + random.nextInt(8);
                int z = startZ + gz + random.nextInt(8);
                int y = GenUtils.getHighestGround(data, x, z);
                int kind = random.nextInt(10);
                if (!isValleyGrass(tw, data, x, y, z)) {
                    continue;
                }
                if (isSummit(tw, x, y, z)) {
                    if (kind < 7) {
                        KarstPlants.pine(random, data, x, y + 1, z);
                    }
                }
                else if (KarstPillars.pathDistance(tw, x, z) < KarstPillars.PATH_HALF_WIDTH + 3) {
                    // Trunks and low boughs would close the path
                    continue;
                }
                // Open floor is scarce, so most of it that has room gets a tree
                else if (kind < 4) {
                    KarstPlants.plum(random, data, x, y + 1, z);
                }
                else if (kind < 8) {
                    new FractalTreeBuilder(FractalTypes.Tree.CHERRY_SMALL).build(tw, data, x, y, z);
                }
            }
        }

        FastNoise grove = new FastNoise((int) tw.getSeed() + 811);
        grove.SetNoiseType(FastNoise.NoiseType.SimplexFractal);
        grove.SetFrequency(0.025f);
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int y = GenUtils.getHighestGround(data, x, z);
                hangVines(random, data, x, y, z);
                if (TConfig.arePlantsEnabled()
                    && grove.GetNoise(x, z) > 0.18
                    && random.nextInt(10) < 3
                    && isValleyGrass(tw, data, x, y, z)
                    && KarstPillars.pathDistance(tw, x, z) > KarstPillars.PATH_HALF_WIDTH - 0.5)
                {
                    KarstPlants.bamboo(random, data, x, y + 1, z);
                }
            }
        }

        spawnPandas(tw, random, data, grove, startX, startZ);
    }

    private static boolean isValleyGrass(TerraformWorld tw, PopulatorDataAbstract data, int x, int y, int z) {
        return data.getType(x, y, z) == Material.GRASS_BLOCK
               && data.getType(x, y + 1, z) != Material.WATER
               && tw.getBiomeBank(x, y, z) == BiomeBank.KARST_BAMBOO_VALLEY;
    }

    // Well above the valley floor means it is on top of a pillar
    private static boolean isSummit(TerraformWorld tw, int x, int y, int z) {
        return y > HeightMap.getBlockHeight(tw, x, z) + 10;
    }

    private static void hangVines(Random random, PopulatorDataAbstract data, int x, int y, int z) {
        if (random.nextInt(5) != 0) {
            return;
        }
        for (BlockFace face : new BlockFace[] {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST}) {
            int nx = x + face.getModX();
            int nz = z + face.getModZ();
            int top = GenUtils.getHighestGround(data, nx, nz);
            if (top < y + 10) {
                continue;
            }
            int from = top - random.nextInt(8);
            for (int vy = from; vy > Math.max(y + 2, from - 10); vy--) {
                Material wall = data.getType(nx, vy, nz);
                if (!wall.isOccluding() || !data.getType(x, vy, z).isAir()) {
                    break;
                }
                new MultipleFacingBuilder(Material.VINE).setFace(face, true)
                                                       .apply(new SimpleBlock(data, x, vy, z));
            }
            return;
        }
    }

    private void spawnPandas(TerraformWorld tw,
                             Random random,
                             PopulatorDataAbstract data,
                             FastNoise grove,
                             int startX,
                             int startZ)
    {
        if (random.nextInt(100) >= 10) {
            return;
        }
        int count = GenUtils.randInt(random, 1, 2);
        for (int tries = 0; tries < 12 && count > 0; tries++) {
            int x = startX + random.nextInt(16);
            int z = startZ + random.nextInt(16);
            int y = GenUtils.getHighestGround(data, x, z);
            // Pandas are wide, so they need clear ground around them
            if (grove.GetNoise(x, z) > 0
                && isValleyGrass(tw, data, x, y, z)
                && !isSummit(tw, x, y, z)
                && !data.getType(x, y + 1, z).isSolid()
                && data.getType(x, y + 1, z) != Material.BAMBOO
                && !data.getType(x, y + 2, z).isSolid())
            {
                data.addEntity(x + 0.5f, y + 1, z + 0.5f, EntityType.PANDA);
                count--;
            }
        }
    }

    @Override
    public @NotNull BiomeBank getBeachType() {
        return BiomeBank.KARST_BAMBOO_BEACH;
    }

    @Override
    public @NotNull BiomeBank getRiverType() {
        return BiomeBank.KARST_BAMBOO_RIVER;
    }
}

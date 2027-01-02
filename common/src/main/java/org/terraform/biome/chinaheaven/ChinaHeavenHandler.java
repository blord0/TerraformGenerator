package org.terraform.biome.chinaheaven;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.chunkdata.ITfgChunkData;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.biome.BiomeBlender;
import org.terraform.utils.GenUtils;
import org.terraform.utils.version.Version;

import java.util.Random;

/**
 * A celestial realm: halls and pagodas on sheer peaks, bridges between them and
 * a sea of cloud hiding the valleys
 */
public class ChinaHeavenHandler extends BiomeHandler {
    private static final Material FIREFLY_BUSH = Material.getMaterial("FIREFLY_BUSH");

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Version.VERSION.isAtLeast(Version.v1_20) ? Biome.CHERRY_GROVE : Biome.FOREST;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.CHINA_HEAVEN;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.GRASS_BLOCK,
                Material.DIRT,
                Material.DIRT,
                Material.STONE,
                Material.STONE
        };
    }

    // 0 on the border and in rivers, 1 well inside
    private static double edge(TerraformWorld tw, int x, int z) {
        double land = new BiomeBlender(tw, true, false).setGridBlendingFactor(0.6)
                                                       .getGridEdgeFactor(BiomeBank.CHINA_HEAVEN, tw, x, z);
        if (ChinaHeaven.isHeavenWorld(tw)) {
            return Math.max(0, land);
        }
        double river = Math.max(0, Math.min(1, -HeightMap.RIVER.getHeight(tw, x, z) / 8.0));
        return Math.max(0, Math.min(land, river));
    }

    // Only a level valley floor, the peaks are added in transformTerrain
    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        double base = HeightMap.CORE.getHeight(tw, x, z);
        return base + (68 - base) * 0.8 * edge(tw, x, z);
    }

    // Without this transformTerrain is never called, and there are no mountains
    @Override
    public @NotNull BiomeHandler getTransformHandler() {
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
        int rawX = chunkX * 16 + x;
        int rawZ = chunkZ * 16 + z;
        HeavenTerrain.build(cache, tw, chunk, x, z, rawX, rawZ, edge(tw, rawX, rawZ));
    }

    @Override
    public void populateSmallItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        if (data.getType(rawX, surfaceY, rawZ) == Material.GRASS_BLOCK
            && data.getType(rawX, surfaceY + 1, rawZ).isAir())
        {
            if (GenUtils.chance(random, 1, 8)) {
                if (random.nextBoolean()) {
                    PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
                }
                else {
                    data.setType(rawX, surfaceY + 1, rawZ, Material.AZURE_BLUET);
                }
            }
            else if (FIREFLY_BUSH != null && GenUtils.chance(random, 1, 30)) {
                data.setType(rawX, surfaceY + 1, rawZ, FIREFLY_BUSH);
            }
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        // Every piece is built by the chunk holding its middle, so none reaches too far
        int cellX = Math.floorDiv(data.getChunkX() * 16, HeavenSites.CELL);
        int cellZ = Math.floorDiv(data.getChunkZ() * 16, HeavenSites.CELL);
        for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
            for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
                HeavenSites.Peak peak = HeavenSites.peak(tw, cx, cz);
                if (!peak.exists()) {
                    continue;
                }
                Random own = tw.getHashedRand(cx, 31859, cz);
                int x = peak.x();
                int y = peak.top();
                int z = peak.z();
                if (holds(data, x, z)) {
                    HeavenArchitecture.palace(data, x, y, z);
                    if (own.nextInt(3) > 0) {
                        HeavenArchitecture.dragon(data, x, y, z);
                    }
                    for (int i = 0; i < 3; i++) {
                        data.addEntity(x + 1 + i, y + 3, z, EntityType.VILLAGER);
                    }
                }
                for (int sx = -10; sx <= 10; sx += 20) {
                    for (int sz = -10; sz <= 10; sz += 20) {
                        if (holds(data, x + sx, z + sz)) {
                            HeavenArchitecture.pavilion(data, x + sx, y, z + sz);
                        }
                    }
                }
                for (int side = -1; side <= 1; side += 2) {
                    if (holds(data, x, z + side * 12)) {
                        HeavenArchitecture.pool(data, x, y, z + side * 12);
                        HeavenArchitecture.crane(data, x, y, z + side * 12, side);
                    }
                    if (holds(data, x + side * 12, z)) {
                        HeavenArchitecture.pool(data, x + side * 12, y, z);
                    }
                }
                // Peach blossom along the level part of the terrace
                for (double arc = 1.7; arc < 6; arc += 0.62) {
                    int tx = x + (int) Math.round(Math.cos(arc - Math.PI) * (peak.radius() + 3));
                    int tz = z + (int) Math.round(Math.sin(arc - Math.PI) * (peak.radius() + 3));
                    if (holds(data, tx, tz)) {
                        HeavenArchitecture.blossom(data, tx, y - 9, tz);
                    }
                }
                int ix = HeavenTerrain.islandX(cx);
                int iz = HeavenTerrain.islandZ(cz);
                if (holds(data, ix, iz) && HeavenSites.islandExists(tw, cx, cz)) {
                    int iy = HeavenTerrain.islandY(tw, cx, cz);
                    if (data.getType(ix, iy, iz) == Material.GRASS_BLOCK) {
                        HeavenArchitecture.pavilion(data, ix, iy, iz);
                        HeavenArchitecture.blossom(data, ix - 5, iy, iz - 4);
                        HeavenArchitecture.blossom(data, ix + 4, iy, iz + 5);
                    }
                }
            }
        }
    }

    private static boolean holds(PopulatorDataAbstract data, int x, int z) {
        return x >> 4 == data.getChunkX() && z >> 4 == data.getChunkZ();
    }
}

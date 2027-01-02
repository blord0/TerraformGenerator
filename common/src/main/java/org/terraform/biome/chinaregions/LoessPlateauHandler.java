package org.terraform.biome.chinaregions;

import java.util.Random;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.BiomeBank;
import org.terraform.biome.BiomeHandler;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.ChunkCache;
import org.terraform.coregen.HeightMap;
import org.terraform.coregen.bukkit.TerraformGenerator;
import org.terraform.coregen.chunkdata.ITfgChunkData;
import org.terraform.coregen.populatordata.PopulatorDataAbstract;
import org.terraform.data.SimpleLocation;
import org.terraform.data.TerraformWorld;
import org.terraform.small_items.PlantBuilder;
import org.terraform.utils.GenUtils;
import org.terraform.utils.noise.FastNoise;

/**
 * A raised plateau of yellow earth, stepped into terraces and cut by steep
 * sided gullies
 */
public class LoessPlateauHandler extends BiomeHandler {

    @Override
    public boolean isOcean() {
        return false;
    }

    @Override
    public @NotNull Biome getBiome() {
        return Biome.PLAINS;
    }

    @Override
    public @NotNull CustomBiomeType getCustomBiome() {
        return CustomBiomeType.LOESS_PLATEAU;
    }

    @Override
    public Material @NotNull [] getSurfaceCrust(@NotNull Random rand) {
        return new Material[] {
                Material.COARSE_DIRT,
                Material.PACKED_MUD,
                Material.PACKED_MUD,
                Material.PACKED_MUD
        };
    }

    @Override
    public double calculateHeight(@NotNull TerraformWorld tw, int x, int z) {
        double rise = 20 + 5 * ChinaTerrain.noise(tw, 4401, 0.008f).GetNoise(x, z);
        return HeightMap.CORE.getHeight(tw, x, z)
               + rise * ChinaTerrain.edge(tw, BiomeBank.LOESS_PLATEAU, x, z, 0.6);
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
        int rawX = chunkX * 16 + x;
        int rawZ = chunkZ * 16 + z;
        int ground = cache.getTransformedHeight(x, z);
        double edge = ChinaTerrain.edge(tw, BiomeBank.LOESS_PLATEAU, rawX, rawZ, 0.7);
        if (edge <= 0 || ground <= TerraformGenerator.seaLevel + 3) {
            return;
        }

        // Rolling ground rounded down into steps three blocks high
        double rolling = ground + 7 * edge * ChinaTerrain.noise(tw, 4402, 0.018f).GetNoise(rawX, rawZ);
        int top = (int) Math.round(ground + edge * (Math.floor(rolling / 3) * 3 - ground));

        // Gullies follow the zero lines of the noise, and branch
        double line = Math.abs(ChinaTerrain.noise(tw, 4403, 0.014f).GetNoise(rawX, rawZ));
        double gully = Math.max(0, 1 - line / 0.13);
        top -= (int) Math.round(Math.min(1, gully * 2.2) * 15 * edge);
        top = Math.max(TerraformGenerator.seaLevel + 2, top);

        // Deep enough that the gully walls beside this column are loess too
        for (int y = top - 20; y < top; y++) {
            chunk.setBlock(x, y, z, loess(y));
        }
        boolean turf = gully == 0 && ChinaTerrain.noise(tw, 4404, 0.05f).GetNoise(rawX, rawZ) > -0.1;
        chunk.setBlock(x, top, z, turf ? Material.GRASS_BLOCK : gully > 0 ? Material.PACKED_MUD : Material.COARSE_DIRT);
        for (int y = top + 1; y <= ground; y++) {
            chunk.setBlock(x, y, z, Material.AIR);
        }
        cache.writeTransformedHeight(x, z, (short) top);
    }

    // Mostly pale earth with the darker layers of old soils
    private static Material loess(int y) {
        return switch (Math.floorMod(y, 11)) {
            case 0 -> Material.TERRACOTTA;
            case 5 -> Material.COARSE_DIRT;
            default -> Material.PACKED_MUD;
        };
    }

    @Override
    public void populateSmallItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   int rawX,
                                   int surfaceY,
                                   int rawZ,
                                   @NotNull PopulatorDataAbstract data)
    {
        Material ground = data.getType(rawX, surfaceY, rawZ);
        if (!data.getType(rawX, surfaceY + 1, rawZ).isAir()) {
            return;
        }
        if (ground == Material.GRASS_BLOCK && GenUtils.chance(random, 1, 5)) {
            PlantBuilder.GRASS.build(data, rawX, surfaceY + 1, rawZ);
        }
        else if ((ground == Material.GRASS_BLOCK || ground == Material.COARSE_DIRT)
                 && GenUtils.chance(random, 1, 25))
        {
            PlantBuilder.build(random, data, rawX, surfaceY + 1, rawZ,
                    PlantBuilder.SHORT_DRY_GRASS, PlantBuilder.DEAD_BUSH);
        }
    }

    @Override
    public void populateLargeItems(@NotNull TerraformWorld tw,
                                   @NotNull Random random,
                                   @NotNull PopulatorDataAbstract data)
    {
        for (SimpleLocation spot : GenUtils.randomObjectPositions(tw, data.getChunkX(), data.getChunkZ(), 20)) {
            int y = GenUtils.getHighestGround(data, spot.getX(), spot.getZ());
            if (data.getType(spot.getX(), y, spot.getZ()) == Material.GRASS_BLOCK
                && ChinaDecor.inBiome(tw, BiomeBank.LOESS_PLATEAU, spot.getX(), y, spot.getZ()))
            {
                ChinaDecor.jujube(random, data, spot.getX(), y + 1, spot.getZ());
            }
        }
        ChinaDecor.herd(tw, random, data, BiomeBank.LOESS_PLATEAU, EntityType.SHEEP, 3, 5, 5);
        ChinaDecor.herd(tw, random, data, BiomeBank.LOESS_PLATEAU, EntityType.GOAT, 2, 3, 3);
    }
}

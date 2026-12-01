package org.terraform.structure.caves;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.jetbrains.annotations.NotNull;
import org.terraform.biome.cavepopulators.noisecluster.BlueshroomNoiseClusterPopulator;
import org.terraform.biome.custombiomes.CustomBiomeType;
import org.terraform.coregen.populatordata.PopulatorDataICABiomeWriterAbstract;
import org.terraform.data.SimpleBlock;
import org.terraform.data.TerraformWorld;
import org.terraform.utils.noise.FastNoise;
import org.terraform.utils.noise.FastNoise.NoiseType;
import org.terraform.utils.noise.NoiseCacheHandler;
import org.terraform.utils.noise.NoiseCacheHandler.NoiseCacheEntry;

import java.util.Random;

/**
 * The large cave version of a blueshroom cave, used in place of some
 * large lush caves.
 */
public class LargeBlueshroomCavePopulator extends GenericLargeCavePopulator {

    public LargeBlueshroomCavePopulator(Random rand, boolean forceSpawn, boolean unique) {
        super(rand, forceSpawn, unique);
    }

    /**
     * Raise some islands of ground out of the water, like large lush caves
     */
    @Override
    protected void populateFloor(@NotNull SimpleBlock floor, int waterLevel) {
        TerraformWorld tw = floor.getPopData().getTerraformWorld();
        if (floor.getY() > waterLevel) {
            BlueshroomNoiseClusterPopulator.decorateLargeCaveFloor(tw, rand, floor);
            return;
        }
        int waterDepth = waterLevel - floor.getY();

        FastNoise raisedGroundNoise = NoiseCacheHandler.getNoise(tw,
                NoiseCacheEntry.STRUCTURE_LARGECAVE_RAISEDGROUNDNOISE,
                world -> {
                    FastNoise n = new FastNoise((int) (world.getSeed() * 5));
                    n.SetNoiseType(NoiseType.SimplexFractal);
                    n.SetFractalOctaves(3);
                    n.SetFrequency(0.06f);
                    return n;
                }
        );

        double noise = raisedGroundNoise.GetNoise(floor.getX(), floor.getZ());
        if (noise > 0) {
            int h = (int) Math.round(4.3f * waterDepth * noise);
            if (h > waterDepth) {
                h = (int) Math.round(waterDepth + Math.sqrt(h - waterDepth));
            }
            floor.getUp().RPillar(h, rand, Material.DIRT);
            // Islands that reach out of the water get grass
            BlueshroomNoiseClusterPopulator.decorateLargeCaveFloor(tw, rand, floor.getUp(h));
        }
    }

    @Override
    protected void populateCeilFloorPair(@NotNull SimpleBlock ceil, @NotNull SimpleBlock floor, int height) {
        TerraformWorld tw = ceil.getPopData().getTerraformWorld();

        // Correct for the raised ground. Only climbs through the ground
        // itself, not mushrooms or lamps that populateFloor grew on top
        int cutoff = height;
        while (cutoff > 0 && (floor.getUp().getType() == Material.DIRT
                              || floor.getUp().getType() == Material.GRASS_BLOCK)) {
            floor = floor.getUp();
            cutoff--;
        }
        if (cutoff <= 0) {
            return;
        }

        BlueshroomNoiseClusterPopulator.oneUnit(tw, rand, ceil, floor, true);
    }

    @Override
    protected void setBiome(@NotNull PopulatorDataICABiomeWriterAbstract data, int x, int y, int z) {
        data.setBiome(x, y, z, CustomBiomeType.BLUESHROOM_CAVES, Biome.MUSHROOM_FIELDS);
    }
}
